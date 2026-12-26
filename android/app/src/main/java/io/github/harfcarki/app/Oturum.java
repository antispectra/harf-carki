package io.github.harfcarki.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Bildirimden cevap yazabilmek için oyunun giriş bilgisi. Yalnız uygulamanın kendi alanında durur, yedeğe girmez,
 * çıkış yapınca silinir. Kayda (log) hiçbir şey yazılmaz.
 */
final class Oturum {
    private static final String[] ALANLAR = {"uid", "yenile", "anahtar", "proje", "sunucu", "dil"};
    private Oturum() { }

    private static SharedPreferences sp(Context c) { return c.getSharedPreferences("oturum", Context.MODE_PRIVATE); }
    static String oku(Context c, String k) { return sp(c).getString(k, ""); }

    static void kaydet(Context c, JSONObject v) {
        SharedPreferences.Editor e = sp(c).edit().clear();
        for (String k : ALANLAR) e.putString(k, v.optString(k, ""));
        e.apply();
    }

    private static String iste(String yontem, String adres, String jeton, String tur, String govde) throws Exception {
        HttpURLConnection b = (HttpURLConnection) new URL(adres).openConnection();
        try {
            b.setConnectTimeout(8000); b.setReadTimeout(8000);
            // HttpURLConnection PATCH bilmez; Google sunucuları bu başlığı kabul eder
            if (yontem.equals("PATCH")) { b.setRequestMethod("POST"); b.setRequestProperty("X-HTTP-Method-Override", "PATCH"); } else b.setRequestMethod(yontem);
            if (jeton != null) b.setRequestProperty("Authorization", "Bearer " + jeton);
            if (govde != null) { b.setDoOutput(true); b.setRequestProperty("Content-Type", tur); try (OutputStream o = b.getOutputStream()) { o.write(govde.getBytes(StandardCharsets.UTF_8)); } }
            if (b.getResponseCode() / 100 != 2) throw new Exception("HTTP " + b.getResponseCode());
            try (InputStream g = b.getInputStream()) { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] t = new byte[8192]; for (int n; (n = g.read(t)) > 0; ) o.write(t, 0, n); return o.toString("UTF-8"); }
        } finally { b.disconnect(); }
    }

    private static String jeton(Context c) throws Exception {
        String y = oku(c, "yenile"); if (y.isEmpty()) throw new Exception("giriş yok");
        return new JSONObject(iste("POST", "https://securetoken.googleapis.com/v1/token?key=" + Uri.encode(oku(c, "anahtar")), null, "application/x-www-form-urlencoded",
                "grant_type=refresh_token&refresh_token=" + Uri.encode(y))).getString("id_token");
    }

    private static String cift(String a, String b) { return a.compareTo(b) < 0 ? a + "_" + b : b + "_" + a; }
    private static String sohbet(Context c, String kisi) { return "https://firestore.googleapis.com/v1/projects/" + Uri.encode(oku(c, "proje")) + "/databases/(default)/documents/dms/" + cift(oku(c, "uid"), kisi); }
    private static boolean kimlik(String k) { return k != null && k.matches("[A-Za-z0-9]{6,64}"); }
    private static JSONObject o(String k, Object v) throws Exception { return new JSONObject().put(k, v); }
    private static JSONObject harita(JSONObject f) throws Exception { return o("mapValue", o("fields", f)); }

    static boolean mesaj(Context c, String kisi, String yazi) {
        try {
            if (!kimlik(kisi)) return false;
            String ben = oku(c, "uid"), j = jeton(c), t = String.valueOf(System.currentTimeMillis()); if (yazi.length() > 500) yazi = yazi.substring(0, 500);
            JSONObject f = o("from", o("stringValue", ben)).put("text", o("stringValue", yazi)).put("at", o("integerValue", t));
            String ad = new JSONObject(iste("POST", sohbet(c, kisi) + "/msgs", j, "application/json", o("fields", f).toString())).getString("name");
            JSONObject son = o("t", o("stringValue", yazi.substring(0, Math.min(80, yazi.length())))).put("from", o("stringValue", ben)).put("at", o("integerValue", t));
            yama(c, kisi, j, new JSONObject().put("last", harita(son)).put("read", harita(o(ben, o("integerValue", t)))), "last", "read.`" + ben + "`");
            String s = oku(c, "sunucu");
            if (s.startsWith("https://")) try { iste("POST", s, j, "application/json", o("kind", "dm").put("path", "dms/" + cift(ben, kisi) + "/msgs/" + ad.substring(ad.lastIndexOf('/') + 1)).toString()); } catch (Exception e) { /* mesaj gitti, bildirimi gitmedi */ }
            return true;
        } catch (Exception e) { return false; }
    }

    static boolean damga(Context c, String kisi, String... alanlar) {
        try {
            if (!kimlik(kisi)) return false;
            String ben = oku(c, "uid"), j = jeton(c); long t = System.currentTimeMillis();
            JSONObject s = new JSONObject(iste("GET", sohbet(c, kisi), j, null, null)).getJSONObject("fields").optJSONObject("last");
            if (s != null) t = Math.max(t, s.getJSONObject("mapValue").getJSONObject("fields").getJSONObject("at").optLong("integerValue", 0));
            JSONObject f = new JSONObject(); String[] yol = new String[alanlar.length];
            for (int i = 0; i < alanlar.length; i++) { f.put(alanlar[i], harita(o(ben, o("integerValue", String.valueOf(t))))); yol[i] = alanlar[i] + ".`" + ben + "`"; }
            yama(c, kisi, j, f, yol); return true;
        } catch (Exception e) { return false; }
    }

    private static void yama(Context c, String kisi, String j, JSONObject f, String... yollar) throws Exception {
        StringBuilder q = new StringBuilder("?currentDocument.exists=true"); for (String y : yollar) q.append("&updateMask.fieldPaths=").append(Uri.encode(y));
        iste("PATCH", sohbet(c, kisi) + q, j, "application/json", o("fields", f).toString());
    }
}
