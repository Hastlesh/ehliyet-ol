package com.celikgames.ehliyetol

import android.Manifest
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import java.lang.ref.WeakReference

class MainActivity : ComponentActivity() {
    private lateinit var durum: UygulamaDurum
    private var izinSonuc: ((Boolean) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        AndroidBaglam.ctx = applicationContext
        AndroidBaglam.etkinlik = WeakReference(this)
        appCheckKur()
        Ses.kur()
        AdMob.baslat(this)
        // Android 13+ bildirim izni (hatırlatma açılırken istenir)
        val izin = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> izinSonuc?.invoke(ok); izinSonuc = null }
        Bildirim.izinIsteyici = { s -> izinSonuc = s; izin.launch(Manifest.permission.POST_NOTIFICATIONS) }
        durum = UygulamaDurum(lifecycleScope)
        durum.bildirimKur()
        // Geri tuşu: uygulama içi ekran yığını; en baştaysa uygulamadan çık
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!durum.geri()) { isEnabled = false; onBackPressedDispatcher.onBackPressed(); isEnabled = true }
            }
        })
        setContent { App(durum) }
    }

    /**
     * Firebase App Check: hesap ve bulut yedeği isteklerine "gerçek uygulama" kanıtı ekler.
     * Yayın: Play Integrity. Deneme (.deneme): debug sağlayıcı — ilk açılışta logcat'e yazdığı
     * belirteç Firebase Console > App Check > Debug tokens'a eklenmeli. Firebase yoksa (ayar dosyası yok) sessizce geçer.
     */
    private fun appCheckKur() {
        runCatching {
            val ac = FirebaseAppCheck.getInstance()
            val fabrika: AppCheckProviderFactory = if (BuildConfig.DEBUG)
                Class.forName("com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory")
                    .getMethod("getInstance").invoke(null) as AppCheckProviderFactory
            else PlayIntegrityAppCheckProviderFactory.getInstance()
            ac.installAppCheckProviderFactory(fabrika)
        }
    }

    override fun onResume() { super.onResume(); AndroidBaglam.etkinlik = WeakReference(this) }
    override fun onPause() { super.onPause(); durum.sus() }   // uygulamadan çıkınca okuma durur
    override fun onDestroy() { if (isFinishing) Ses.kapat(); super.onDestroy() }
}
