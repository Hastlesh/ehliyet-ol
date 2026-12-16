package com.celikgames.ehliyetol

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Google Play "Yanıltıcı İddialar" politikası (2026-12-14 reddi): resmî bilgi içeren uygulama, bilgilerin
 * resmî kaynaklarına açık ve çalışan bağlantı vermeli ve devlet kurumunu temsil etmediğini belirtmeli.
 * Adresler 2026-12-16'da elle doğrulandı (HTTP 200).
 */
data class ResmiKaynak(val ad: String, val aciklama: String, val adres: String)

val RESMI_KAYNAKLAR = listOf(
    ResmiKaynak("MEB Ölçme, Değerlendirme ve Sınav Hizmetleri", "Sürücü sınavı soruları ve sınav duyuruları", "https://odsgm.meb.gov.tr"),
    ResmiKaynak("MEB e-Sınav", "Motorlu taşıt sürücü adayları e-sınav bilgi sistemi", "https://esinav.meb.gov.tr"),
    ResmiKaynak("2918 sayılı Karayolları Trafik Kanunu", "Trafik kuralları, cezalar, sürücü belgeleri (Mevzuat Bilgi Sistemi)", "https://www.mevzuat.gov.tr/mevzuat?MevzuatNo=2918&MevzuatTur=1&MevzuatTertip=5"),
    ResmiKaynak("Emniyet Genel Müdürlüğü Trafik Başkanlığı", "Trafik güvenliği ve kurallar", "https://www.trafik.gov.tr"),
    ResmiKaynak("Karayolları Genel Müdürlüğü", "Trafik işaretleri ve karayolu bilgileri", "https://www.kgm.gov.tr"),
    ResmiKaynak("T.C. Sağlık Bakanlığı", "İlk yardım uygulamaları", "https://www.saglik.gov.tr"),
    ResmiKaynak("e-Devlet Kapısı", "Sürücü belgesi başvurusu ve sorgulamaları", "https://www.turkiye.gov.tr"),
)

/** Ders sırası DERSLER ile aynı: İlk Yardım, Trafik ve Çevre, Motor ve Araç Tekniği, Trafik Adabı */
private val DERS_KAYNAK = listOf(5, 2, 0, 3)

const val RESMI_DEGIL_YAZI = "Ehliyet Ol resmî bir uygulama değildir; Millî Eğitim Bakanlığını veya herhangi bir devlet kurumunu temsil etmez, " +
    "hiçbir kamu kurumuyla bağlantısı yoktur. Güncel ve kesin bilgi için aşağıdaki resmî kaynaklara bakın."

@Composable
fun KaynaklarListesi() {
    val uri = LocalUriHandler.current
    Liste {
        RESMI_KAYNAKLAR.forEachIndexed { i, k ->
            if (i > 0) Ayrac()
            Satir(k.ad, k.aciklama + "\n" + k.adres.removePrefix("https://").substringBefore('?'), Icons.Rounded.Link,
                sag = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, "Aç", Modifier.size(20.dp)) }) {
                runCatching { uri.openUri(k.adres) }
            }
        }
    }
}

/** Konu anlatımının altında: bu dersin resmî kaynağı */
@Composable
fun DersKaynagi(ders: Int) {
    val k = RESMI_KAYNAKLAR[DERS_KAYNAK.getOrElse(ders) { 0 }]
    val uri = LocalUriHandler.current
    TextButton({ runCatching { uri.openUri(k.adres) } }) {
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
        Text("Resmî kaynak: ${k.ad}", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
    }
}
