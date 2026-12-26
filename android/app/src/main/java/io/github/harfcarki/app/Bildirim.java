package io.github.harfcarki.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.RemoteInput;

import java.util.Map;

/** Telefon bildirimleri: davet, arkadaşlık, mesaj. Mesaja bildirimin içinden cevap yazılabilir. */
final class Bildirim {
    static final String CEVAP = "cevap";
    private static final long[] TITRE = {0, 200, 100, 200};
    private Bildirim() { }

    static boolean az(Context c) { return "az".equals(Oturum.oku(c, "dil")); }

    private static String kanal(Context c, String tur) {
        boolean az = az(c);
        String id = "dm".equals(tur) ? "mesaj" : "invite".equals(tur) ? "davet" : "genel";
        if (Build.VERSION.SDK_INT >= 26) {
            String ad = id.equals("mesaj") ? (az ? "Mesajlar" : "Mesajlar") : id.equals("davet") ? (az ? "Oyun dəvətləri" : "Oyun davetleri") : (az ? "Digər bildirişlər" : "Diğer bildirimler");
            NotificationChannel k = new NotificationChannel(id, ad, NotificationManager.IMPORTANCE_HIGH);
            k.enableVibration(true); k.setVibrationPattern(TITRE);
            c.getSystemService(NotificationManager.class).createNotificationChannel(k);
        }
        return id;
    }

    /** Adres her zaman oyunun kendi adresidir; dışarıdan gelen başka adres kabul edilmez. */
    private static Uri adres(String u) {
        int s = u == null ? -1 : u.indexOf('?');
        return Uri.parse(MainActivity.KOK + (s < 0 ? "" : u.substring(s)));
    }

    private static PendingIntent ac(Context c, Uri u, int no) {
        Intent i = new Intent(c, MainActivity.class).setAction(Intent.ACTION_VIEW).setData(u).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c, no, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent is(Context c, String is, String etiket, String kisi, int no, boolean yazili) {
        Intent i = new Intent(c, BildirimIsi.class).setAction(is).putExtra("etiket", etiket).putExtra("kisi", kisi);
        return PendingIntent.getBroadcast(c, no, i, PendingIntent.FLAG_UPDATE_CURRENT | (yazili && Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : PendingIntent.FLAG_IMMUTABLE));
    }

    static void goster(Context c, Map<String, String> d) {
        String baslik = d.get("title"), tur = d.get("type") == null ? "" : d.get("type"), etiket = d.get("tag") == null || d.get("tag").isEmpty() ? "genel" : d.get("tag");
        if (baslik == null || baslik.isEmpty()) return;
        boolean az = az(c); Uri u = adres(d.get("url")); int no = etiket.hashCode() & 0x0ffffff0;
        String metin = d.get("body") == null ? "" : d.get("body");
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, kanal(c, tur)).setSmallIcon(R.drawable.ic_notif).setColor(0xFF2F6F5E).setContentTitle(baslik).setContentText(metin)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(metin)).setPriority(NotificationCompat.PRIORITY_HIGH).setVibrate(TITRE).setAutoCancel(true).setContentIntent(ac(c, u, no));
        String kisi = u.getQueryParameter("dm");
        if ("dm".equals(tur) && kisi != null) {
            b.setCategory(NotificationCompat.CATEGORY_MESSAGE);
            RemoteInput yazi = new RemoteInput.Builder(CEVAP).setLabel(az ? "Mesaj yaz…" : "Mesaj yaz…").build();
            b.addAction(new NotificationCompat.Action.Builder(0, az ? "Cavab ver" : "Cevapla", is(c, "cevapla", etiket, kisi, no + 1, true)).addRemoteInput(yazi).setAllowGeneratedReplies(false).build());
            b.addAction(0, az ? "Oxundu kimi qeyd et" : "Okundu olarak işaretle", is(c, "okundu", etiket, kisi, no + 2, false));
        } else if (d.get("a1") != null && !d.get("a1").isEmpty()) {
            b.addAction(0, d.get("a1"), ac(c, u, no + 3));
            b.addAction(0, d.get("a2") == null || d.get("a2").isEmpty() ? "✕" : d.get("a2"), is(c, "kapat", etiket, "", no + 4, false));
        }
        try { NotificationManagerCompat.from(c).notify(etiket, 1, b.build()); } catch (SecurityException e) { /* izin yok */ }
    }

    /** Cevap gönderildikten sonra bildirim sessizce güncellenir. */
    static void sonuc(Context c, String etiket, String kisi, String baslik, String metin) {
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, kanal(c, "dm")).setSmallIcon(R.drawable.ic_notif).setColor(0xFF2F6F5E).setContentTitle(baslik).setContentText(metin)
                .setSilent(true).setAutoCancel(true).setTimeoutAfter(8000).setContentIntent(ac(c, adres("?dm=" + Uri.encode(kisi)), etiket.hashCode() & 0x0ffffff0));
        try { NotificationManagerCompat.from(c).notify(etiket, 1, b.build()); } catch (SecurityException e) { /* izin yok */ }
    }

    static void kapat(Context c, String etiket) { NotificationManagerCompat.from(c).cancel(etiket, 1); }
}
