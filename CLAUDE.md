# Harf Çarkı — proje notları

Son harften isim zinciri oyunu. PWA (tek dosya `index.html`) + yerel Android uygulaması (`android/`).

## Kişi ve çalışma şekli
- Sahibi Kamil. Kod bilmiyor, tasarım gözü iyi. Her zaman **Türkçe, sade ve kısa** anlat.
- Büyük değişiklikten önce danış; işten sonra ne yapıldığını, ne yapılamadığını kısaca yaz.
- Ekranla ilgili her işte önizleme görseli göster.

## Yayın
- Canlı site: https://harfcarki.github.io (ayrı GitHub hesabı **harfcarki**, depo `harfcarki/harfcarki.github.io`). Bu depodan otomatik yayın yok; canlıya çıkarmak için `index.html`, `sw.js` vb. o depoya yüklenir.
- Her teslimde `index.html` içindeki `APP_V` ile `sw.js` içindeki `isim-zinciri-vNNN` birlikte 1 artırılır. Ayarlar'ın en altında sürüm görünür.
- Veri: Firebase projesi `isim-zinciri-aeb8d`. Güvenlik kuralları `firebase-kurallar.txt` içindedir; Firebase konsoluna elle yapıştırılır. Yeni bir yazma yolu eklenirse kural da güncellenir ve emülatörde denenir.
- Bildirim sunucusu: Cloudflare Worker `harfcarki-bildirim`. Gizli anahtarlar (SA_JSON) asla koda yazılmaz.

## Android (APK)
- `android/` yerel uygulamadır (2.x): oyun dosyaları derlemede APK'nın içine kopyalanır, `MainActivity` içindeki WebView açar. Chrome/TWA kullanılmaz. Adres yine `https://harfcarki.github.io/` görünür ama dosyalar paketten gelir (Firebase izinli alan adı ve CORS bu yüzden değişmez).
- Köprü: `android/firebase/yerel.js` (paylaşma, bildirim, ekranı açık tutma). Oyunda `window.YEREL` varsa uygulamadayız. `firebase-auth.js` ve `firebase-messaging.js` ince sarmalayıcılardır; Google girişi ve bildirim kaydı Android'den gelir.
- `android/app/google-services.json` Firebase konsolundan iner (gizli değil). Yoksa derlenir ama Google girişi ve bildirim çalışmaz.
- Geri tuşu: `uygulamaGeri()` (index.html). Bildirimden cevap: `Oturum.java`. Güncelleme: `Guncelle.java`, sürüm sayfasındaki `surum.json`; Play sürümünde yoktur.
- Oyundaki değişiklik uygulamaya ancak yeni APK ile gider; site ve APK aynı sürümde tutulur.
- `.github/workflows/apk.yml` yalnız elle çalışır (Kamil "başlat" deyince); `android` etiketli sürüme `HarfCarki.apk` ve `surum.json` koyar.
- İmza anahtarı depoda **yok**; GitHub Secrets → `HC_KEYSTORE` (base64 jks). Şifresi `HC_KS_PASS`; koda yazılmaz. Paket adı `io.github.harfcarki.app`, SHA256 parmak izi `.well-known/assetlinks.json` içinde.
- `indir.html`: davet linki buraya gelir. Android → APK indir düğmesi; iPhone/bilgisayar → doğrudan oyun.
- Google Play'e Antispectra geliştirici hesabıyla çıkılacak (`play.yml` AAB üretir).

## Son sürüm: v226
- Ayarlar → Güncellemeler: otomatik güncelleme anahtarı, Yalnız Wi-Fi / Wi-Fi + mobil veri, "Güncellemeleri denetle" → "İndir ve kur" (sw.js `iz-app` önbelleği, `iz-meta/__upd` ayarı).
