package com.voxelnova.heicconverter

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ItemStatus { WAITING, CONVERTING, DONE, ERROR }

data class ConvertItem(
    val id: Long,
    val source: Uri,
    val name: String,
    val status: ItemStatus = ItemStatus.WAITING,
    val output: Uri? = null,
    val error: String? = null,
)

data class UiState(
    val items: List<ConvertItem> = emptyList(),
    val running: Boolean = false,
) {
    val doneCount get() = items.count { it.status == ItemStatus.DONE }
    val errorCount get() = items.count { it.status == ItemStatus.ERROR }
    val pendingCount get() = items.count { it.status == ItemStatus.WAITING }
    val finishedCount get() = doneCount + errorCount
    val outputs get() = items.mapNotNull { it.output }
}

class ConverterViewModel(app: Application) : AndroidViewModel(app) {

    private val converter = HeicConverter(app)
    private val repo = SettingsRepository(app)
    private var nextId = 0L

    val settings: StateFlow<ConvertSettings> =
        repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, ConvertSettings())

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun setQuality(value: Int) = viewModelScope.launch { repo.setQuality(value) }
    fun setKeepExif(value: Boolean) = viewModelScope.launch { repo.setKeepExif(value) }

    /** Adds photos; already-added uris are skipped. */
    fun addUris(uris: List<Uri>, autoStart: Boolean = false) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val known = _state.value.items.map { it.source }.toSet()
            val fresh = withContext(Dispatchers.IO) {
                uris.distinct().filterNot { it in known }.map { uri ->
                    ConvertItem(id = nextId++, source = uri, name = converter.displayName(uri) ?: "image")
                }
            }
            _state.update { s ->
                // Drop finished items from an earlier batch when a new batch arrives.
                val keep = if (s.running) s.items else s.items.filter { it.status == ItemStatus.WAITING }
                s.copy(items = keep + fresh)
            }
            if (autoStart || startRequested) start()
        }
    }

    fun clear() {
        if (_state.value.running) return
        startRequested = false
        _state.value = UiState()
    }

    // Set when start() is called while shared photos are still being added.
    private var startRequested = false

    fun start() {
        if (_state.value.running) return
        if (_state.value.pendingCount == 0) {
            startRequested = true
            return
        }
        startRequested = false
        _state.update { it.copy(running = true) }
        viewModelScope.launch {
            val current = repo.settings.first()
            val app = getApplication<Application>()
            val canReadLocation = ContextCompat.checkSelfPermission(
                app, Manifest.permission.ACCESS_MEDIA_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            var index = 0
            while (true) {
                val item = _state.value.items.firstOrNull { it.status == ItemStatus.WAITING } ?: break
                index++
                setStatus(item.id) { it.copy(status = ItemStatus.CONVERTING) }
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val readUri = if (current.keepExif && canReadLocation) originalUri(item.source) else item.source
                        converter.convert(
                            source = item.source,
                            outputName = FileNames.toJpgName(item.name, index),
                            quality = current.quality,
                            keepExif = current.keepExif,
                            readUri = readUri,
                        )
                    }
                }
                setStatus(item.id) {
                    result.fold(
                        onSuccess = { uri -> it.copy(status = ItemStatus.DONE, output = uri) },
                        onFailure = { e ->
                            it.copy(status = ItemStatus.ERROR, error = e.message ?: e.javaClass.simpleName)
                        },
                    )
                }
            }
            _state.update { it.copy(running = false) }
        }
    }

    /** Gallery uris hide GPS unless we ask for the original (needs ACCESS_MEDIA_LOCATION). */
    private fun originalUri(uri: Uri): Uri = runCatching {
        if (uri.authority == MediaStore.AUTHORITY) MediaStore.setRequireOriginal(uri) else uri
    }.getOrDefault(uri)

    private fun setStatus(id: Long, change: (ConvertItem) -> ConvertItem) {
        _state.update { s -> s.copy(items = s.items.map { if (it.id == id) change(it) else it }) }
    }
}
