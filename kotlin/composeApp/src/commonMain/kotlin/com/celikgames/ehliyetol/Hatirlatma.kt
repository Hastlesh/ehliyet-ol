package com.celikgames.ehliyetol

import kotlinx.serialization.Serializable

/** Telefona kurulacak tek bir hatırlatma bildirimi (yerel saat) */
@Serializable
data class Planli(val no: Int, val yil: Int, val ay: Int, val gun: Int, val dakika: Int, val baslik: String, val metin: String)

/** Yerel bildirimler (sunucu yok): Android AlarmManager · iPhone UNUserNotificationCenter */
expect object Bildirim {
    /** İzin iste (Android 13+ / iPhone); sonuç ana iş parçacığında */
    fun izinIste(sonuc: (Boolean) -> Unit)
    /** Eskileri silip bu listeyi kurar */
    fun kur(liste: List<Planli>)
}

/** Seçilebilen hatırlatma saatleri (gün içi dakika); 0 = kapalı */
val HATIRLATMA_SAATLERI = listOf(9 * 60, 13 * 60, 18 * 60, 20 * 60, 21 * 60 + 30)

fun saatYazi(dk: Int): String = "${(dk / 60).toString().padStart(2, '0')}.${(dk % 60).toString().padStart(2, '0')}"

/** Saatin bulunma eki: 20.00'de, 21.30'da, 13.00'te */
fun saatEki(dk: Int): String {
    val n = if (dk % 60 != 0) dk % 60 else dk / 60
    val ek = if (n % 10 != 0) listOf("", "de", "de", "te", "te", "te", "da", "de", "de", "da")[n % 10]
    else mapOf(10 to "da", 20 to "de", 30 to "da", 40 to "ta", 50 to "de", 0 to "da")[n % 100 / 10 * 10] ?: "de"
    return saatYazi(dk) + "'" + ek
}

/** Gün numarası (1970'ten beri) → [yıl, ay, gün] */
private fun tarih(g: Int): IntArray {
    val z = g + 719468
    val era = (if (z >= 0) z else z - 146096) / 146097
    val doe = z - era * 146097
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1
    val m = if (mp < 10) mp + 3 else mp - 9
    return intArrayOf(yoe + era * 400 + if (m <= 2) 1 else 0, m, d)
}

private fun gunNo(y0: Int, m: Int, d: Int): Int {
    val y = if (m <= 2) y0 - 1 else y0
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val doy = (153 * (if (m > 2) m - 3 else m + 9) + 2) / 5 + d - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097 + doe - 719468
}

/**
 * Önümüzdeki 14 günün çalışma hatırlatmaları. Bugün soru çözüldüyse ya da saat geçtiyse bugüne kurulmaz.
 * Her ilerleme kaydında yeniden kurulur.
 */
fun hatirlatmaPlani(st: Ilerleme, simdi: Long): List<Planli> {
    if (st.hatirlatmaDakika <= 0) return emptyList()
    val t = yerelTarih(simdi)
    val bugun = gunNo(t[0], t[1], t[2])
    val simdiDk = t[3] * 60 + t[4]
    val gunBasi = simdi - simdiDk * 60_000L - 60_000L
    val bugunCozdu = st.c.values.any { it.size > 3 && it[3] >= gunBasi }
    val sonPuan = st.sim.lastOrNull()?.p
    val metinler = buildList {
        add("Bugün 20 soruluk kısa bir test çözmeye ne dersin? 🚗")
        add("Yanlışlarını tekrar etmek, sınavı geçmenin en hızlı yolu. 🔁")
        add(if (sonPuan != null && sonPuan < 70) "Son denemende $sonPuan aldın; geçmek için 70 gerekiyor. Bugün bir deneme daha? 💪"
            else "50 soruluk deneme sınavıyla kendini dene. 📝")
        add("En çok çıkan sorulara 10 dakika ayır. ⭐")
    }
    val liste = mutableListOf<Planli>()
    for (k in 0 until 14) {
        if (k == 0 && (bugunCozdu || simdiDk >= st.hatirlatmaDakika - 1)) continue
        val g = bugun + k
        val tt = tarih(g)
        liste += Planli(liste.size, tt[0], tt[1], tt[2], st.hatirlatmaDakika, "Ehliyet Ol", metinler[g % metinler.size])
    }
    return liste
}
