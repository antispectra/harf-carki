# Harf Çarkı'yı Google Play'e koyma

**Yapıldı (play-hazirlik dalı, v227):** hedef Android 16 (API 36), Play dosyası derlemesi, kısıtlı pil izninin Play sürümünden çıkarılması, koşullar sayfası ve girişte onay, gizlilik metninin gerçeğe uydurulması, hesap silmede özel mesajların silinmesi, açılışta Antispectra yazısı, mağaza metni, form cevapları, görseller.

**Sırayla kalanlar**
1. Görünen değişiklikleri Kamil onayladı (26 Aralık 2026). "Başlat" deyince dal `main`'e birleştirilir. `android/` değiştiği için elden kurulan APK kendiliğinden yeniden derlenir ve indirme sayfasına gider; önce telefonda denenmesi iyi olur.
2. v227 canlı siteye (`harfcarki/harfcarki.github.io`) yüklenir. **`.well-known/assetlinks.json`, `kosullar.html` ve `indir.html` da gitmeli.** 4 Aralık'taki canlı kopyada `.well-known` yoktu; o dosya olmadan uygulama üstte tarayıcı çubuğuyla açılır.
3. Canlıda denenecek: hesap silince özel mesajlar karşı tarafta da siliniyor mu. Firebase kuralı izin vermezse hesap yine silinir ama mesajlar kalır; o zaman kural düzeltilir.
4. İmza anahtarı 26 Aralık 2026'da yenilendi: eskisinin yedeği yoktu ve şifresi depo geçmişinde görünüyordu; APK'yı indiren olmamıştı. Yeni anahtar GitHub Secrets'a (`HC_KEYSTORE`, `HC_KS_PASS`) konmadan yeni APK/AAB derlenmez. Yedeği Kamil'dedir. Play App Signing'de "mevcut anahtarı kullan" seçilir. Google yeni anahtar üretirse onun SHA-256'sı da `assetlinks.json` dosyasına eklenir; yoksa tarayıcı çubuğu görünür. Eski APK kurulu cihazda önce uygulama silinir.
5. Kamil "başlat" deyince GitHub > Actions > "Google Play dosyası (AAB)" çalıştırılır.
6. Play'de yayımlanınca `indir.html` ve davet bağlantısı Play sayfasına çevrilir.
7. Deneme hesabı açılır, bilgileri yalnız Play Console'a yazılır.

Paket adı `io.github.harfcarki.app` yayından sonra değiştirilemez.
