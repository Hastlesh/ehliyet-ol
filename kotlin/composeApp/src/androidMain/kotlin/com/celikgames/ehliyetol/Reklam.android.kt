package com.celikgames.ehliyetol

import android.app.Activity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import java.lang.ref.WeakReference

/** AdMob birimleri (Celik Games, uygulama "Ehliyet Ol" ~9649126747). REKLAM_TEST=true iken Google'ın test birimleri. */
object AdMob {
    val SERIT = if (BuildConfig.REKLAM_TEST) "ca-app-pub-3940256099942544/9214589741" else "ca-app-pub-6396011409934303/4086769338"
    val GECIS = if (BuildConfig.REKLAM_TEST) "ca-app-pub-3940256099942544/1033173712" else "ca-app-pub-6396011409934303/2310653236"
    val ODULLU = if (BuildConfig.REKLAM_TEST) "ca-app-pub-3940256099942544/5224354917" else "ca-app-pub-6396011409934303/7177106141"
    private const val GECIS_ARALIK = 2 * 60 * 1000L

    private var etkinlik = WeakReference<Activity>(null)
    private var gecis: InterstitialAd? = null
    private var odullu: RewardedAd? = null
    private var hazir = false
    private var sonGecis = 0L

    fun baslat(a: Activity) {
        etkinlik = WeakReference(a)
        if (hazir) return
        runCatching { MobileAds.initialize(a) { hazir = true; gecisYukle(); odulluYukle() } }
    }

    fun odulluYukle() {
        val a = etkinlik.get() ?: return
        runCatching {
            RewardedAd.load(a, ODULLU, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) { odullu = ad }
                override fun onAdFailedToLoad(e: LoadAdError) { odullu = null }
            })
        }
    }

    /** sonuc: odul | vazgecti | yok */
    fun odulluGoster(sonuc: (String) -> Unit) {
        val a = etkinlik.get()
        val ad = odullu
        if (a == null || ad == null) { odulluYukle(); sonuc("yok"); return }
        odullu = null
        var kazandi = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { odulluYukle(); sonuc(if (kazandi) "odul" else "vazgecti") }
            override fun onAdFailedToShowFullScreenContent(e: AdError) { odulluYukle(); sonuc("yok") }
        }
        runCatching { ad.show(a) { kazandi = true } }.onFailure { sonuc("yok") }
    }

    fun gecisYukle() {
        val a = etkinlik.get() ?: return
        runCatching {
            InterstitialAd.load(a, GECIS, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { gecis = ad }
                override fun onAdFailedToLoad(e: LoadAdError) { gecis = null }
            })
        }
    }

    /** Doğal molalarda: en fazla 2 dakikada bir */
    fun gecisGoster(): Boolean {
        val a = etkinlik.get() ?: return false
        if (System.currentTimeMillis() - sonGecis < GECIS_ARALIK) return false
        val ad = gecis ?: run { gecisYukle(); return false }
        gecis = null; sonGecis = System.currentTimeMillis()
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { gecisYukle() }
            override fun onAdFailedToShowFullScreenContent(e: AdError) { gecisYukle() }
        }
        ad.show(a); return true
    }
}

actual object GecisReklami { actual fun goster(): Boolean = AdMob.gecisGoster() }

actual object OdulluReklam { actual fun goster(sonuc: (String) -> Unit) = AdMob.odulluGoster(sonuc) }

@Composable
actual fun ReklamSeridi() {
    val genislik = LocalConfiguration.current.screenWidthDp
    AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { c ->
            AdView(c).apply {
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(c, genislik))
                adUnitId = AdMob.SERIT
                runCatching { loadAd(AdRequest.Builder().build()) }
            }
        },
        onRelease = { it.destroy() },
    )
}
