package io.github.harfcarki.app;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/** Sunucudan gelen bildirimi alır. Uygulama ekrandaysa göstermez; oyun kendi uyarısını verir. */
public class BildirimServisi extends FirebaseMessagingService {
    @Override
    public void onMessageReceived(RemoteMessage m) {
        Map<String, String> d = m.getData();
        if (Oturum.oku(this, "uid").isEmpty()) return;   // çıkış yapılmış telefonda eski hesabın mesajı gösterilmez
        if (!MainActivity.ekranda || "test".equals(d.get("type"))) Bildirim.goster(this, d);
        String kisi = d.get("url") == null ? null : android.net.Uri.parse("https://x/" + d.get("url").replaceFirst("^\\./", "")).getQueryParameter("dm");
        if ("dm".equals(d.get("type")) && kisi != null) Oturum.damga(this, kisi, "dlv");   // gönderen ✓✓ görür
    }
}
