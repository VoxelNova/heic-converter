package com.voxelnova.heicconverter

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voxelnova.heicconverter.ads.AdsManager
import com.voxelnova.heicconverter.ui.HeicTheme
import com.voxelnova.heicconverter.ui.MainScreen

class MainActivity : ComponentActivity() {

    private val viewModel: ConverterViewModel by viewModels()
    private var asked = false

    private val pickPhotos = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> viewModel.addUris(uris) }

    // Without this permission Android hides GPS from other apps' photos.
    private val locationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.start() }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleIntent(intent)

        setContent {
            HeicTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val privacyRequired by AdsManager.privacyOptionsRequired.collectAsStateWithLifecycle()
                val adStatus by AdsManager.debugStatus.collectAsStateWithLifecycle()

                // Ad only in a natural pause: right after a batch has finished.
                var wasRunning by remember { mutableStateOf(false) }
                LaunchedEffect(state.running) {
                    if (wasRunning && !state.running && state.doneCount > 0) {
                        AdsManager.onNaturalPause(this@MainActivity)
                    }
                    wasRunning = state.running
                }

                MainScreen(
                    state = state,
                    settings = settings,
                    onPick = { pickPhotos.launch(PICK_TYPES) },
                    onConvert = ::startConversion,
                    onClear = viewModel::clear,
                    onShare = { share(state.outputs) },
                    onQuality = viewModel::setQuality,
                    onKeepExif = viewModel::setKeepExif,
                    privacyRequired = privacyRequired,
                    onPrivacy = { AdsManager.showPrivacyOptions(this@MainActivity) },
                    adDebugStatus = if (BuildConfig.DEBUG) adStatus else null,
                )
            }
        }
        AdsManager.start(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun startConversion() {
        val needLocation = viewModel.settings.value.keepExif &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_MEDIA_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        if (needLocation && !asked) {
            asked = true
            locationPermission.launch(Manifest.permission.ACCESS_MEDIA_LOCATION)
        } else {
            viewModel.start()
        }
    }

    /** "Share" / "Open with" from a gallery or file manager. */
    private fun handleIntent(intent: Intent?) {
        val uris: List<Uri> = when (intent?.action) {
            Intent.ACTION_SEND ->
                listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE ->
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            Intent.ACTION_VIEW -> listOfNotNull(intent.data)
            else -> emptyList()
        }
        if (uris.isNotEmpty()) {
            viewModel.addUris(uris)
            startConversion()
        }
    }

    private fun share(outputs: List<Uri>) {
        if (outputs.isEmpty()) return
        val send = if (outputs.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, outputs.first())
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(outputs))
        }.apply {
            type = "image/jpeg"
            clipData = ClipData.newRawUri(null, outputs.first()).also { clip ->
                outputs.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(send, getString(R.string.share_chooser)))
    }

    companion object {
        val PICK_TYPES = arrayOf("image/heic", "image/heif", "image/heic-sequence", "image/heif-sequence")
    }
}
