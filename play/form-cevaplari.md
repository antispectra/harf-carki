# Play Console form cevapları

Cevaplar koda ve gizlilik politikasına göre yazıldı (v227). Davranış değişirse güncellenir.

| Soru | Cevap |
|---|---|
| Uygulama mı, oyun mu | Oyun; kategori **Kelime** (Word) |
| Ücretsiz mi / reklam / reklam kimliği | Evet / Hayır / Hayır |
| E-posta | antispectra.apps@gmail.com |
| Hedef yaş | 13-15, 16-17, 18+; çocuklara yönelik değil |
| Kullanıcılar etkileşir ve içerik paylaşır | **Evet** (sohbet, profil fotoğrafı, sesli mesaj) |
| Konum başkalarıyla paylaşılır | **Evet** (yalnız kullanıcı gönderirse, özel mesajda) |
| Satın alma, kumar, şiddet, cinsellik | Hayır |
| Haber, devlet, finans, sağlık | Hayır |
| Şikâyet ve engelleme | Var; yönetici inceler |
| Gizlilik politikası | https://harfcarki.github.io/gizlilik.html |
| Kullanım koşulları | https://harfcarki.github.io/kosullar.html |
| Hesap silme | https://harfcarki.github.io/gizlilik.html#hesap-silme |

## Uygulama erişimi
"Bazı bölümler kısıtlı" seçilir. Deneme hesabının bilgileri yalnız Play Console'a yazılır, bu açık depoya ve sohbete yazılmaz.
```
The single-phone game works without an account: tap "Aynı telefonda oyna" (Play on the same phone). Online play and chat need an account: tap "Giriş yap" (Sign in), tick the box to accept the terms, then use the e-mail and password provided. No verification code is needed. To report or block a player, open their profile or a message in chat.
```

## Veri güvenliği
Topluyor mu: Evet. Aktarım şifreli: Evet. Silme istenebilir: Evet (uygulamadan ve sayfadan). Paylaşım: Hayır; Firebase ve Cloudflare bizim adımıza çalışır.

| Veri | Zorunlu mu | Amaç |
|---|---|---|
| Ad (kullanıcı adı), e-posta, kullanıcı kimliği | İsteğe bağlı (yalnız online) | Uygulama işlevi, hesap yönetimi |
| Mesajlar | İsteğe bağlı | Uygulama işlevi |
| Fotoğraflar (profil, mesaj, geri bildirim) | İsteğe bağlı | Uygulama işlevi |
| Ses kayıtları (sesli mesaj) | İsteğe bağlı | Uygulama işlevi |
| Kesin konum (kullanıcı gönderirse) | İsteğe bağlı | Uygulama işlevi |
| Uygulama etkileşimleri (puan, son görülme, oyun sayısı) | İsteğe bağlı | Uygulama işlevi, analiz |
| Diğer kullanıcı içeriği (oda adı, geri bildirim) | İsteğe bağlı | Uygulama işlevi, destek |
| Cihaz kimliği (bildirim kodu) | İsteğe bağlı | Bildirim |

Rehber, ödeme, sağlık, tarama geçmişi: Hayır.

## İzinler (Play sürümü)
INTERNET ve POST_NOTIFICATIONS. REQUEST_IGNORE_BATTERY_OPTIMIZATIONS yalnız elden kurulan sürümdedir; Play sürümünde telefonun kendi pil listesi açılır.
