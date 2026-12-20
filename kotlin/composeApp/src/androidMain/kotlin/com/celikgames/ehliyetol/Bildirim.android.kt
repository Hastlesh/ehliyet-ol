package com.celikgames.ehliyetol

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.serialization.builtins.ListSerializer
import java.util.Calendar

/**
 * Hatırlatma bildirimleri: AlarmManager ile (kesin alarm izni gerekmez, birkaç dakika gecikebilir — gün bazlı hatırlatmaya yeter).
 * Plan Depo'da saklanır; telefon yeniden açılınca AcilisAlicisi yeniden kurar.
 */
actual object Bildirim {
    /** MainActivity bağlar: Android 13+ bildirim izni penceresi */
    internal var izinIsteyici: (((Boolean) -> Unit) -> Unit)? = null

    actual fun izinIste(sonuc: (Boolean) -> Unit) {
        val c = AndroidBaglam.ctx
        if (Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) { sonuc(true); return }
        izinIsteyici?.invoke(sonuc) ?: sonuc(false)
    }

    actual fun kur(liste: List<Planli>) {
        val c = AndroidBaglam.ctx
        Depo.yaz("planlar", JSON.encodeToString(ListSerializer(Planli.serializer()), liste))
        Alarmlar.kur(c, liste)
    }
}

internal object Alarmlar {
    const val KANAL = "hatirlatma"

    private fun niyet(c: Context, no: Int, p: Planli?): Intent =
        Intent(c, BildirimAlicisi::class.java).apply { action = "com.celikgames.ehliyetol.HATIRLAT.$no"; p?.let { putExtra("baslik", it.baslik); putExtra("metin", it.metin); putExtra("no", it.no) } }

    fun kur(c: Context, liste: List<Planli>) {
        val am = c.getSystemService(AlarmManager::class.java) ?: return
        val sp = c.getSharedPreferences("ehliyetol_alarm", Context.MODE_PRIVATE)
        val eski = sp.getInt("sayi", 64)
        for (i in 0 until maxOf(eski, liste.size)) {
            PendingIntent.getBroadcast(c, i, niyet(c, i, null), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it); it.cancel() }
        }
        val simdi = System.currentTimeMillis()
        for (p in liste) {
            val ms = Calendar.getInstance().apply {
                set(p.yil, p.ay - 1, p.gun, p.dakika / 60, p.dakika % 60, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            if (ms <= simdi) continue
            val pi = PendingIntent.getBroadcast(c, p.no, niyet(c, p.no, p), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi) }
        }
        sp.edit().putInt("sayi", liste.size).apply()
    }

    fun kanalKur(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(KANAL) == null)
            nm.createNotificationChannel(NotificationChannel(KANAL, "Çalışma hatırlatması", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Günlük çalışma hatırlatması"
            })
    }
}

/** Zamanı gelen hatırlatmayı gösterir */
class BildirimAlicisi : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Alarmlar.kanalKur(c)
        val ac = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(c, Alarmlar.KANAL)
            .setSmallIcon(R.drawable.bildirim)
            .setContentTitle(i.getStringExtra("baslik") ?: "Ehliyet Ol")
            .setContentText(i.getStringExtra("metin") ?: "")
            .setStyle(Notification.BigTextStyle().bigText(i.getStringExtra("metin") ?: ""))
            .setContentIntent(ac).setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .build()
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        c.getSystemService(NotificationManager::class.java)?.notify(1000 + i.getIntExtra("no", 0), n)
    }
}

/** Telefon açılınca / uygulama güncellenince planı yeniden kurar */
class AcilisAlicisi : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        AndroidBaglam.ctx = c.applicationContext
        val liste = Depo.oku("planlar")?.let { runCatching { JSON.decodeFromString(ListSerializer(Planli.serializer()), it) }.getOrNull() } ?: return
        Alarmlar.kur(c, liste)
    }
}
