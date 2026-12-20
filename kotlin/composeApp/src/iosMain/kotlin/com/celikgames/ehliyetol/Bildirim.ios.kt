package com.celikgames.ehliyetol

import platform.Foundation.NSDateComponents
import platform.Foundation.NSOperationQueue
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter

/** Yerel bildirimler: UNCalendarNotificationTrigger (iOS en fazla 64 bekleyen tutar; plan 60 ile sınırlı) */
actual object Bildirim {
    actual fun izinIste(sonuc: (Boolean) -> Unit) {
        UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge,
        ) { ok, _ -> NSOperationQueue.mainQueue.addOperationWithBlock { sonuc(ok) } }
    }

    actual fun kur(liste: List<Planli>) {
        val m = UNUserNotificationCenter.currentNotificationCenter()
        m.removeAllPendingNotificationRequests()
        for (p in liste) {
            val icerik = UNMutableNotificationContent().apply {
                setTitle(p.baslik); setBody(p.metin); setSound(UNNotificationSound.defaultSound)
            }
            val t = NSDateComponents().apply {
                setYear(p.yil.toLong()); setMonth(p.ay.toLong()); setDay(p.gun.toLong())
                setHour((p.dakika / 60).toLong()); setMinute((p.dakika % 60).toLong())
            }
            val tetik = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(t, false)
            m.addNotificationRequest(UNNotificationRequest.requestWithIdentifier("h${p.no}", icerik, tetik), null)
        }
    }
}
