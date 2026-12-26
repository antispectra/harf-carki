# Harf Çarkı — proje notları

Son harften isim zinciri oyunu. PWA (tek dosya `index.html`) + Android kabuğu (TWA, `android/`).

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
- `android/` → androidbrowserhelper ile TWA. Açılışta `PermActivity` izin ekranı (bildirim, pil kısıtlaması, otomatik başlatma, Xiaomi arka planda açılma) → sonra oyunu açar.
- `.github/workflows/apk.yml` APK'yı derler ve `android` etiketli sürüme `HarfCarki.apk` olarak koyar.
- İmza anahtarı depoda **yok**; GitHub Secrets → `HC_KEYSTORE` (base64 jks). Şifresi GitHub Secrets → `HC_KS_PASS`; koda yazılmaz. Paket adı `io.github.harfcarki.app`, SHA256 parmak izi `.well-known/assetlinks.json` içinde.
- `indir.html`: davet linki buraya gelir. Android → APK indir düğmesi; iPhone/bilgisayar → doğrudan oyun.
- Google Play'e Antispectra geliştirici hesabıyla çıkılacak (Play için AAB gerekir; ileride eklenecek).

## Son sürüm: v226
- Ayarlar → Güncellemeler: otomatik güncelleme anahtarı, Yalnız Wi-Fi / Wi-Fi + mobil veri, "Güncellemeleri denetle" → "İndir ve kur" (sw.js `iz-app` önbelleği, `iz-meta/__upd` ayarı).
