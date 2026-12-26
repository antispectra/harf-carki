package io.github.harfcarki.app;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import androidx.core.content.FileProvider;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Elden kurulan sürümün güncellemesi: indirir, özetini ve imzasını doğrular, Android'in kurulum ekranını açar. Son onayı kullanıcı verir. */
final class Guncelle {
    private static final String KOK = "https://github.com/antispectra/harf-carki/releases/download/android/";
    private final MainActivity a;
    private volatile boolean mesgul = false;
    private JSONObject surum;

    Guncelle(MainActivity a) { this.a = a; }

    private HttpURLConnection ac(String u) throws IOException {
        HttpURLConnection b = (HttpURLConnection) new URL(u).openConnection();
        b.setConnectTimeout(15000); b.setReadTimeout(30000); b.setUseCaches(false);
        if (b.getResponseCode() != 200) { b.disconnect(); throw new IOException("sunucu " + b.getResponseCode()); }
        return b;
    }

    private String ag() {
        ConnectivityManager m = a.getSystemService(ConnectivityManager.class); NetworkCapabilities y = m.getNetworkCapabilities(m.getActiveNetwork());
        return y == null ? "yok" : y.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || y.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ? "wifi" : "mobil";
    }

    void bak(MainActivity.Cevap c) {
        new Thread(() -> {
            try {
                HttpURLConnection b = ac(KOK + "surum.json?t=" + System.currentTimeMillis());
                try (InputStream g = b.getInputStream()) {
                    ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] t = new byte[4096]; for (int n; (n = g.read(t)) > 0 && o.size() < 20000; ) o.write(t, 0, n);
                    surum = new JSONObject(o.toString("UTF-8"));
                } finally { b.disconnect(); }
                c.tamam(new JSONObject().put("yeni", surum.getInt("kod") > BuildConfig.VERSION_CODE).put("oyun", surum.optString("oyun")).put("ad", surum.optString("ad")).put("ag", ag()));
            } catch (Exception e) { c.hata(String.valueOf(e.getMessage()), null); }
        }).start();
    }

    void kur(MainActivity.Cevap c) {
        if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
            try { a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName()))); } catch (Exception e) { /* ayar ekranı yok */ }
            c.hata("izin", "izin"); return;
        }
        if (mesgul || surum == null) { c.hata("meşgul", null); return; }
        mesgul = true;
        new Thread(() -> {
            try { File f = indir(); a.runOnUiThread(() -> {
                    a.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(FileProvider.getUriForFile(a, a.getPackageName() + ".dosya", f), "application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                    c.tamam(true); });
            } catch (Exception e) { c.hata(String.valueOf(e.getMessage()), null); } finally { mesgul = false; }
        }).start();
    }

    private File indir() throws Exception {
        File k = new File(a.getCacheDir(), "guncelle"); k.mkdirs(); File[] eski = k.listFiles(); if (eski != null) for (File f : eski) f.delete();
        File f = new File(k, "HarfCarki.apk"); long boyut = surum.getLong("boyut"), inen = 0, haber = 0; MessageDigest md = MessageDigest.getInstance("SHA-256");
        HttpURLConnection b = ac(KOK + "HarfCarki.apk");
        try (InputStream g = b.getInputStream(); FileOutputStream o = new FileOutputStream(f)) {
            byte[] t = new byte[65536];
            for (int n; (n = g.read(t)) > 0; ) {
                o.write(t, 0, n); md.update(t, 0, n); inen += n; if (inen > boyut) throw new IOException("dosya beklenenden büyük");
                if (System.currentTimeMillis() - haber > 250) { haber = System.currentTimeMillis(); a.olay("inen", Math.round(inen * 100f / boyut)); }
            }
        } finally { b.disconnect(); }
        StringBuilder h = new StringBuilder(); for (byte x : md.digest()) h.append(String.format("%02x", x));
        if (!h.toString().equalsIgnoreCase(surum.getString("ozet")) || !bizimMi(f)) { f.delete(); throw new IOException("dosya doğrulanamadı"); }
        return f;
    }

    @SuppressWarnings("deprecation")
    private boolean bizimMi(File f) throws Exception {
        PackageManager p = a.getPackageManager(); int k = Build.VERSION.SDK_INT >= 28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        PackageInfo y = p.getPackageArchiveInfo(f.getPath(), k), e = p.getPackageInfo(a.getPackageName(), k);
        return y != null && a.getPackageName().equals(y.packageName) && y.versionCode > e.versionCode && !imza(e).isEmpty() && imza(e).equals(imza(y));
    }

    @SuppressWarnings("deprecation")
    private static Set<Signature> imza(PackageInfo i) {
        Signature[] s = Build.VERSION.SDK_INT >= 28 ? (i.signingInfo == null ? null : i.signingInfo.getApkContentsSigners()) : i.signatures;
        return s == null ? new HashSet<>() : new HashSet<>(Arrays.asList(s));
    }
}
