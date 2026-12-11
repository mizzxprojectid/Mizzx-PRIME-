package com.example.gamespace

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/**
 * Satu-satunya pengelola iklan rewarded di aplikasi (singleton, dipakai ConnectScreen dan
 * GameSpaceMainActivity).
 *
 *  - Tidak menyimpan referensi Activity (tidak ada memory leak). Activity hanya dipakai untuk
 *    form consent dan untuk menampilkan iklan, dan dioper per pemanggilan.
 *  - Consent (UMP) diminta dulu sebelum SDK iklan dijalankan.
 *  - Konten iklan dibatasi rating T (Teen) karena banyak pemain game masih remaja.
 *  - Iklan berikutnya dimuat setelah iklan ditutup, bukan saat masih tampil.
 *  - Iklan yang sudah terlalu lama dimuat dibuang, karena rewarded ad kedaluwarsa.
 *  - Hanya satu permintaan iklan pada satu waktu. Dipanggil dari main thread.
 */
class AdsManager private constructor(private val appCtx: Context) {

    private var ad: RewardedAd? = null
    private var adLoadedAtRt = 0L
    private var isLoading = false
    private var configured = false

    /** Pesan error terakhir, hanya untuk debugging. Tidak ditampilkan ke pengguna. */
    var lastError: String? = null
        private set

    val isReady: Boolean get() = freshAd() != null

    fun load(activity: Activity) {
        if (isLoading || freshAd() != null) return
        isLoading = true
        gatherConsent(activity) { startSdkAndRequest() }
    }

    fun show(activity: Activity, onReward: () -> Unit, onNone: () -> Unit) {
        val r = freshAd()
        if (r == null) {
            ad = null
            load(activity)
            onNone()
            return
        }
        ad = null
        var finished = false
        r.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                load(activity)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                lastError = "Show(${error.code}): ${error.message}"
                Log.w(TAG, lastError.orEmpty())
                load(activity)
                if (!finished) {
                    finished = true
                    onNone()
                }
            }
        }
        r.show(activity) {
            if (!finished) {
                finished = true
                onReward()
            }
        }
    }

    // ------------------------------------------------------------------ internal

    private fun freshAd(): RewardedAd? {
        val a = ad ?: return null
        if (SystemClock.elapsedRealtime() - adLoadedAtRt > AD_TTL_MS) {
            ad = null
            return null
        }
        return a
    }

    private fun gatherConsent(activity: Activity, onReady: () -> Unit) {
        val info = UserMessagingPlatform.getConsentInformation(appCtx)
        info.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) {
                        lastError = "Consent(${formError.errorCode}): ${formError.message}"
                        Log.w(TAG, lastError.orEmpty())
                    }
                    if (info.canRequestAds()) onReady() else isLoading = false
                }
            },
            { error ->
                lastError = "ConsentInfo(${error.errorCode}): ${error.message}"
                Log.w(TAG, lastError.orEmpty())
                // Pakai status consent tersimpan dari sesi sebelumnya bila ada.
                if (info.canRequestAds()) onReady() else isLoading = false
            }
        )
    }

    private fun startSdkAndRequest() {
        if (!configured) {
            configured = true
            MobileAds.setRequestConfiguration(
                RequestConfiguration.Builder()
                    .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_T)
                    .build()
            )
        }
        MobileAds.initialize(appCtx) { requestAd() }
    }

    private fun requestAd() {
        RewardedAd.load(
            appCtx,
            com.example.BuildConfig.ADMOB_REWARDED_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(r: RewardedAd) {
                    ad = r
                    adLoadedAtRt = SystemClock.elapsedRealtime()
                    isLoading = false
                    lastError = null
                }

                override fun onAdFailedToLoad(e: LoadAdError) {
                    ad = null
                    isLoading = false
                    lastError = "Load(${e.code}): ${e.message}"
                    Log.w(TAG, lastError.orEmpty())
                }
            }
        )
    }

    companion object {
        private const val TAG = "AdsManager"
        private const val AD_TTL_MS = 55 * 60 * 1000L // iklan kedaluwarsa sekitar 1 jam

        @Volatile
        private var instance: AdsManager? = null

        fun get(context: Context): AdsManager =
            instance ?: synchronized(this) {
                instance ?: AdsManager(context.applicationContext).also { instance = it }
            }
    }
}
