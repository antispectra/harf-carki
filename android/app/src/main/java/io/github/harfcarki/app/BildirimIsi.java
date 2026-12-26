package io.github.harfcarki.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.core.app.RemoteInput;

/** Bildirimdeki düğmeler: cevapla, okundu, kapat. Uygulama açılmadan çalışır. */
public class BildirimIsi extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String is = i.getAction(), etiket = i.getStringExtra("etiket"), kisi = i.getStringExtra("kisi");
        if (is == null || etiket == null) return;
        if (is.equals("kapat")) { Bildirim.kapat(c, etiket); return; }
        Bundle g = RemoteInput.getResultsFromIntent(i);
        String yazi = g == null || g.getCharSequence(Bildirim.CEVAP) == null ? "" : g.getCharSequence(Bildirim.CEVAP).toString().trim();
        if (is.equals("cevapla") && yazi.isEmpty()) return;
        PendingResult p = goAsync();
        new Thread(() -> {
            try {
                if (is.equals("okundu")) { if (Oturum.damga(c, kisi, "read", "dlv")) Bildirim.kapat(c, etiket); }
                else {
                    boolean ok = Oturum.mesaj(c, kisi, yazi), az = Bildirim.az(c);
                    Bildirim.sonuc(c, etiket, kisi, ok ? (az ? "✓ Göndərildi" : "✓ Gönderildi") : (az ? "Göndərilmədi, tətbiqdə yoxla" : "Gönderilemedi, uygulamada dene"), yazi);
                }
            } finally { p.finish(); }
        }).start();
    }
}
