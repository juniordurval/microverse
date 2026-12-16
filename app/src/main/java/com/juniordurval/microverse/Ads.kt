package com.juniordurval.microverse

import android.app.Activity
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/**
 * Publicidad. Tres reglas de diseño que no se negocian:
 *  - Nunca se interrumpe una partida en curso.
 *  - El intersticial sale como mucho una de cada tres muertes, y nunca en las
 *    tres primeras partidas de alguien que acaba de instalar.
 *  - El recompensado siempre lo elige el jugador, nunca se le impone.
 */
class Ads(private val activity: Activity, private val prefs: Prefs) {

    private var ready = false
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var loadingInterstitial = false
    private var loadingRewarded = false

    /** Muertes desde el ultimo intersticial. */
    private var deathsSinceAd = 0

    val rewardedReady: Boolean get() = rewarded != null

    fun init() {
        if (ready) return
        try {
            MobileAds.initialize(activity) { }
            ready = true
            loadInterstitial()
            loadRewarded()
        } catch (t: Throwable) {
            ready = false
        }
    }

    private fun request(): AdRequest = AdRequest.Builder().build()

    // ------------------------------------------------------------------
    // Intersticial
    // ------------------------------------------------------------------

    private fun loadInterstitial() {
        if (!ready || loadingInterstitial || interstitial != null) return
        loadingInterstitial = true
        try {
            InterstitialAd.load(activity, AdIds.interstitial, request(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        loadingInterstitial = false
                        interstitial = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loadingInterstitial = false
                        interstitial = null
                    }
                })
        } catch (t: Throwable) {
            loadingInterstitial = false
        }
    }

    /** Se llama al terminar una partida. Decide sola si toca o no. */
    fun maybeShowInterstitial(onDone: () -> Unit) {
        if (!ready || prefs.runs < 3) { onDone(); return }
        deathsSinceAd++
        val ad = interstitial
        if (deathsSinceAd < 3 || ad == null) {
            loadInterstitial()
            onDone()
            return
        }
        deathsSinceAd = 0
        interstitial = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loadInterstitial()
                onDone()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                loadInterstitial()
                onDone()
            }
        }
        try {
            ad.show(activity)
        } catch (t: Throwable) {
            loadInterstitial()
            onDone()
        }
    }

    // ------------------------------------------------------------------
    // Recompensado: el que de verdad paga
    // ------------------------------------------------------------------

    private fun loadRewarded() {
        if (!ready || loadingRewarded || rewarded != null) return
        loadingRewarded = true
        try {
            RewardedAd.load(activity, AdIds.rewarded, request(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        loadingRewarded = false
                        rewarded = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loadingRewarded = false
                        rewarded = null
                    }
                })
        } catch (t: Throwable) {
            loadingRewarded = false
        }
    }

    /**
     * @param onReward se invoca solo si el jugador vio el anuncio entero.
     * @param onClosed se invoca siempre al cerrarse, con o sin recompensa.
     */
    fun showRewarded(onReward: () -> Unit, onClosed: () -> Unit) {
        val ad = rewarded
        if (!ready || ad == null) {
            loadRewarded()
            onClosed()
            return
        }
        rewarded = null
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loadRewarded()
                if (earned) onReward()
                onClosed()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                loadRewarded()
                onClosed()
            }
        }
        try {
            ad.show(activity) { earned = true }
        } catch (t: Throwable) {
            loadRewarded()
            onClosed()
        }
    }

    fun preload() {
        loadInterstitial()
        loadRewarded()
    }
}
