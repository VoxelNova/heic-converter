package com.voxelnova.heicconverter.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.voxelnova.heicconverter.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Interstitial ad shown only in a natural pause: after a batch of photos is converted.
 * Release: not in the first minute of use and not more often than every 3 minutes.
 * GDPR consent (UMP) is asked first; ads still start if the consent check fails.
 */
object AdsManager {

    private const val TAG = "Ads"

    private val firstShowDelayMs = if (BuildConfig.DEBUG) 0L else 60_000L
    private val minIntervalMs = if (BuildConfig.DEBUG) 30_000L else 180_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val consentStarted = AtomicBoolean(false)
    private val sdkStarted = AtomicBoolean(false)
    private val loading = AtomicBoolean(false)

    @Volatile private var ad: InterstitialAd? = null
    @Volatile private var lastShownAt = 0L
    private val appStartedAt = SystemClock.elapsedRealtime()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    /** True when the user must be able to reopen the consent form (EEA/UK). */
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    private val _debugStatus = MutableStateFlow("Ads: starting…")
    /** Shown only in the test APK, to see why there is no ad. */
    val debugStatus: StateFlow<String> = _debugStatus.asStateFlow()

    /** Call from Activity.onCreate. Safe to call many times. */
    fun start(activity: Activity) {
        if (!consentStarted.compareAndSet(false, true)) return
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder().build()

        consent.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) report("Consent form error: ${formError.message}")
                    updatePrivacyStatus(consent)
                    startSdk(activity.applicationContext)
                }
            },
            { requestError ->
                report("Consent check error: ${requestError.message}")
                startSdk(activity.applicationContext)
            },
        )
        // Consent from a previous launch: no need to wait for the update.
        if (consent.canRequestAds()) startSdk(activity.applicationContext)
    }

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) report("Privacy options error: ${error.message}")
        }
    }

    /** Call when a batch of conversions is finished. Shows an ad only if the rules allow it. */
    fun onNaturalPause(activity: Activity) {
        val now = SystemClock.elapsedRealtime()
        if (now - appStartedAt < firstShowDelayMs) {
            report("Ads: skipped (first minute)")
            return
        }
        if (lastShownAt != 0L && now - lastShownAt < minIntervalMs) {
            report("Ads: skipped (shown ${(now - lastShownAt) / 1000}s ago)")
            return
        }
        val current = ad
        if (current == null) {
            report("Ads: no ad ready yet")
            load()
            return
        }
        ad = null
        current.adEventCallback = object : InterstitialAdEventCallback {
            override fun onAdShowedFullScreenContent() {
                lastShownAt = SystemClock.elapsedRealtime()
            }

            override fun onAdDismissedFullScreenContent() {
                report("Ads: closed, loading next")
                load()
            }

            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                report("Ads: failed to show: ${fullScreenContentError.message}")
                load()
            }
        }
        current.show(activity)
    }

    private fun updatePrivacyStatus(consent: ConsentInformation) {
        _privacyOptionsRequired.value = consent.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun startSdk(context: Context) {
        if (!sdkStarted.compareAndSet(false, true)) return
        report("Ads: initializing")
        // Initialize on a background thread (Google's recommendation, avoids ANR).
        scope.launch {
            MobileAds.initialize(context, InitializationConfig.Builder(BuildConfig.ADMOB_APP_ID).build()) {
                report("Ads: SDK ready")
                load()
            }
        }
    }

    private fun load() {
        if (!sdkStarted.get() || ad != null || !loading.compareAndSet(false, true)) return
        report("Ads: loading…")
        val request = AdRequest.Builder(BuildConfig.ADMOB_INTERSTITIAL_ID).build()
        // Callbacks arrive on a background thread: no UI work here.
        InterstitialAd.load(request, object : AdLoadCallback<InterstitialAd> {
            override fun onAdLoaded(ad: InterstitialAd) {
                this@AdsManager.ad = ad
                loading.set(false)
                report("Ads: ad ready")
            }

            override fun onAdFailedToLoad(adError: LoadAdError) {
                loading.set(false)
                report("Ads: load error ${adError.code}: ${adError.message}")
            }
        })
    }

    private fun report(message: String) {
        Log.d(TAG, message)
        _debugStatus.value = message
    }
}
