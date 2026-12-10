import UIKit
import AppTrackingTransparency
import GoogleMobileAds
import ComposeApp

/// Kotlin'in IosKopru arayüzünün iPhone karşılığı: Google Mobile Ads.
final class Kopru: NSObject, IosKopru, GADFullScreenContentDelegate {
    static let paylasilan = Kopru()

    // Reklam birimleri (AdMob "Ehliyet Ol iOS" ~9127568365). Deneme (Debug) derlemesinde Google'ın test birimleri.
    #if DEBUG
    private let seritBirimi = "ca-app-pub-3940256099942544/2435281174"
    private let gecisBirimi = "ca-app-pub-3940256099942544/4411468910"
    private let odulluBirimi = "ca-app-pub-3940256099942544/1712485313"
    #else
    private let seritBirimi = "ca-app-pub-6396011409934303/4122266653"
    private let gecisBirimi = "ca-app-pub-6396011409934303/2682734462"
    private let odulluBirimi = "ca-app-pub-6396011409934303/5815923017"
    #endif
    private var gecis: GADInterstitialAd?
    private var odullu: GADRewardedAd?
    private var odulSonuc: ((String) -> Void)?
    private var odulKazandi = false
    private var reklamBasladi = false
    private var izinSoruluyor = false
    private var bekleyenSeritler: [GADBannerView] = []

    /// Gösterim modu (yalnız simülatör testi, CI ortam değişkeni): reklam ve takip izni penceresi yok — mağaza ekran görüntüleri için
    static let gosterim = ProcessInfo.processInfo.environment["EHLIYETOL_GOSTERIM"] == "1"

    /// Önce Apple'ın takip izni sorulur (iOS 14.5+ zorunlu). Pencere yalnız uygulama etkinken ve 1 sn sonra istenir;
    /// sistem cevapsız dönerse (notDetermined) bir sonraki öne gelişte tekrar sorulur. Hiçbir reklam cevaptan önce yüklenmez.
    func reklamlariBaslat() {
        guard !reklamBasladi, !izinSoruluyor, !Kopru.gosterim else { return }
        izinSoruluyor = true
        DispatchQueue.main.asyncAfter(deadline: .now() + 1.0) {
            guard UIApplication.shared.applicationState == .active else { self.izinSoruluyor = false; return }
            ATTrackingManager.requestTrackingAuthorization { durum in
                DispatchQueue.main.async {
                    self.izinSoruluyor = false
                    if durum == .notDetermined { return }
                    guard !self.reklamBasladi else { return }
                    self.reklamBasladi = true
                    GADMobileAds.sharedInstance().start { _ in
                        self.gecisYukle(); self.odulluYukle()
                        self.bekleyenSeritler.forEach { $0.load(GADRequest()) }
                        self.bekleyenSeritler.removeAll()
                    }
                }
            }
        }
    }

    // MARK: ödüllü reklam (kullanıcı kendisi seçer: sesli dinleme için 30 dk sınırsız)
    private func odulluYukle() {
        GADRewardedAd.load(withAdUnitID: odulluBirimi, request: GADRequest()) { ad, _ in
            self.odullu = ad
            self.odullu?.fullScreenContentDelegate = self
        }
    }
    func odulluGoster(sonuc: @escaping (String) -> Void) {
        guard let ad = odullu, let kok = Kopru.ustDenetleyici() else { odulluYukle(); sonuc("yok"); return }
        odullu = nil
        odulKazandi = false
        odulSonuc = sonuc
        ad.present(fromRootViewController: kok) { self.odulKazandi = true }
    }
    func adDidDismissFullScreenContent(_ ad: GADFullScreenPresentingAd) {
        guard ad is GADRewardedAd else { return }
        let s = odulSonuc; odulSonuc = nil
        s?(odulKazandi ? "odul" : "vazgecti")
        odulluYukle()
    }
    func ad(_ ad: GADFullScreenPresentingAd, didFailToPresentFullScreenContentWithError error: Error) {
        guard ad is GADRewardedAd else { return }
        let s = odulSonuc; odulSonuc = nil
        s?("yok")
        odulluYukle()
    }
    private func gecisYukle() {
        GADInterstitialAd.load(withAdUnitID: gecisBirimi, request: GADRequest()) { ad, _ in self.gecis = ad }
    }
    func seritGorunum() -> UIView {
        if Kopru.gosterim { return UIView() }
        let b = GADBannerView(adSize: GADCurrentOrientationAnchoredAdaptiveBannerAdSizeWithWidth(UIScreen.main.bounds.width))
        b.adUnitID = seritBirimi
        b.rootViewController = Kopru.ustDenetleyici()
        if reklamBasladi { b.load(GADRequest()) } else { bekleyenSeritler.append(b) }
        return b
    }
    func gecisGoster() -> Bool {
        guard let ad = gecis, let kok = Kopru.ustDenetleyici() else { gecisYukle(); return false }
        gecis = nil
        ad.present(fromRootViewController: kok)
        DispatchQueue.main.asyncAfter(deadline: .now() + 2) { self.gecisYukle() }
        return true
    }
    static func ustDenetleyici() -> UIViewController? {
        let sahne = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
        var v = sahne?.windows.first(where: { $0.isKeyWindow })?.rootViewController
        while let p = v?.presentedViewController { v = p }
        return v
    }
}
