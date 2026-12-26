package io.github.harfcarki.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.util.Base64;
import android.view.View;
import android.view.WindowManager;
import android.webkit.GeolocationPermissions;
import android.webkit.PermissionRequest;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.SystemBarStyle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.webkit.JavaScriptReplyProxy;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.messaging.FirebaseMessaging;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Oyunun kendisi: dosyaları uygulamanın içinden açılır, tarayıcı kullanılmaz. */
public class MainActivity extends ComponentActivity {
    static final String ALAN = "harfcarki.github.io", KOK = "https://" + ALAN + "/";
    private static final int ZEMIN = Color.parseColor("#111614");
    /** Uygulama ekranda mı? Ekrandayken bildirim gösterilmez, oyun kendi uyarısını verir. */
    static volatile boolean ekranda = false;

    private WebView web;
    private JavaScriptReplyProxy kopru;
    private Consumer<Boolean> izinSonu;
    private ValueCallback<Uri[]> dosyaSonu;
    private Guncelle guncelle;
    private long sonKapanma = -60000;

    private final ActivityResultLauncher<String[]> izinIste = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), r -> {
        Consumer<Boolean> s = izinSonu; izinSonu = null; if (s != null) s.accept(r.containsValue(true)); });
    private final ActivityResultLauncher<Intent> dosyaSec = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> {
        ValueCallback<Uri[]> s = dosyaSonu; dosyaSonu = null;
        if (s != null) s.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(r.getResultCode(), r.getData())); });

    @Override
    protected void onCreate(Bundle b) {
        EdgeToEdge.enable(this, SystemBarStyle.dark(ZEMIN), SystemBarStyle.dark(ZEMIN));
        super.onCreate(b);
        guncelle = new Guncelle(this);
        kur(oyunAdresi(getIntent()));
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { geri(); }
        });
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void kur(String adres) {
        FrameLayout kutu = new FrameLayout(this);
        kutu.setBackgroundColor(ZEMIN);
        web = new WebView(this);
        web.setBackgroundColor(ZEMIN);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        kutu.addView(web, new FrameLayout.LayoutParams(-1, -1));
        setContentView(kutu);
        // Oyun durum çubuğunun ve klavyenin altında kalmasın
        ViewCompat.setOnApplyWindowInsetsListener(kutu, (v, w) -> {
            Insets i = w.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        if (BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(true);   // yalnız geliştirici derlemesinde
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setGeolocationEnabled(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setTextZoom(100);
        web.setWebViewClient(new Istemci());
        web.setWebChromeClient(new Krom());
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER))
            WebViewCompat.addWebMessageListener(web, "HCApp", Collections.singleton("https://" + ALAN), (v, m, kaynak, anaCerceve, cevap) -> {
                if (!anaCerceve || m.getData() == null) return;
                kopru = cevap;
                try { JSONObject j = new JSONObject(m.getData()); is(j.getString("is"), j.optJSONObject("veri"), new Cevap(cevap, j.getInt("id"))); } catch (Exception e) { /* bozuk ileti */ }
            });
        web.loadUrl(adres);
    }

    // ---------- adresler ----------
    /** Bildirimden, davet linkinden ya da simgeden gelen adres; yalnız oyunun kendi adresleri kabul edilir. */
    private static String oyunAdresi(Intent i) {
        Uri u = i == null ? null : i.getData();
        if (u == null || !"https".equals(u.getScheme()) || !ALAN.equals(u.getHost())) return KOK;
        String q = u.getEncodedQuery();
        return KOK + (q == null ? "" : "?" + q);
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        String a = oyunAdresi(i);
        if (!a.equals(KOK)) { if (kopru != null) olay("git", a); else if (web != null) web.loadUrl(a); else kur(a); }
    }

    @Override protected void onStart() { super.onStart(); ekranda = true; }
    @Override protected void onStop() { super.onStop(); ekranda = false; }
    @Override protected void onResume() {
        super.onResume(); if (web != null) web.onResume();
        if (kopru != null) olay("izin", bildirimDurumu());
    }
    @Override protected void onPause() { super.onPause(); if (web != null) web.onPause(); }
    @Override protected void onDestroy() { if (web != null) { web.destroy(); web = null; } super.onDestroy(); }

    private void geri() {
        if (web == null) { finish(); return; }
        String u = web.getUrl();
        if (u != null && !oyunMu(Uri.parse(u))) { if (web.canGoBack()) web.goBack(); else web.loadUrl(KOK); return; }
        web.evaluateJavascript("(function(){try{return !!uygulamaGeri()}catch(e){return false}})()", r -> { if (!"true".equals(r)) moveTaskToBack(true); });
    }

    private static boolean oyunMu(Uri u) { String p = u.getPath(); return ALAN.equals(u.getHost()) && (p == null || p.isEmpty() || p.equals("/") || p.equals("/index.html")); }

    // ---------- sayfa ----------
    private class Istemci extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
            Uri u = r.getUrl();
            if (!"https".equals(u.getScheme()) || u.getPath() == null) return null;
            String p = u.getPath();
            if (ALAN.equals(u.getHost())) {
                if (p.equals("/yerel-durum.js")) return yanit("text/javascript", new java.io.ByteArrayInputStream(("window.HC_DURUM=" + durum() + ";").getBytes()));
                if (p.equals("/yerel.js")) return dosya("firebase/yerel.js");
                return dosya("site" + (p.equals("/") ? "/index.html" : p));
            }
            if ("www.gstatic.com".equals(u.getHost()) && p.startsWith("/firebasejs/")) return dosya("firebase/" + u.getLastPathSegment());
            // Yazı tipi paketten: ilk açılışta internet beklenmez, yazılar sonradan değişip ekranı oynatmaz
            if ("fonts.googleapis.com".equals(u.getHost())) return dosya("firebase/yazi/inter.css");
            if ("fonts.gstatic.com".equals(u.getHost()) && p.startsWith("/harf/")) return dosya("firebase/yazi/" + u.getLastPathSegment());
            return null;
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
            Uri u = r.getUrl();
            if ("https".equals(u.getScheme()) && ALAN.equals(u.getHost())) return false;
            if (r.isForMainFrame()) try { startActivity(new Intent(Intent.ACTION_VIEW, u).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception e) { /* açacak uygulama yok */ }
            return r.isForMainFrame();
        }

        @Override public void onPageStarted(WebView v, String u, android.graphics.Bitmap f) { kopru = null; }

        /** Bellek yetmeyip ekran motoru kapanırsa uygulama çökmesin, oyun yeniden açılsın. */
        @Override
        public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
            kopru = null; ((FrameLayout) v.getParent()).removeView(v); v.destroy(); web = null;
            long t = android.os.SystemClock.elapsedRealtime(); boolean ustUste = t - sonKapanma < 60000; sonKapanma = t;
            if (ustUste) yenidenDene(); else kur(KOK);
            return true;
        }
    }

    /** Ekran motoru üst üste kapanıyorsa sonsuz döngüye girme, kullanıcıya bırak. */
    private void yenidenDene() {
        boolean az = Bildirim.az(this); float d = getResources().getDisplayMetrics().density;
        android.widget.LinearLayout k = new android.widget.LinearLayout(this); k.setOrientation(android.widget.LinearLayout.VERTICAL); k.setGravity(android.view.Gravity.CENTER); k.setBackgroundColor(ZEMIN); k.setPadding((int) (28 * d), 0, (int) (28 * d), 0);
        android.widget.TextView t = new android.widget.TextView(this); t.setTextColor(Color.WHITE); t.setTextSize(16); t.setGravity(android.view.Gravity.CENTER);
        t.setText(az ? "Oyun açılmadı. Play Store-da “Android System WebView” tətbiqini yeniləyib yenə yoxla." : "Oyun açılamadı. Play Store’da “Android System WebView” uygulamasını güncelleyip yeniden dene.");
        android.widget.Button b = new android.widget.Button(this); b.setAllCaps(false); b.setText(az ? "Yenidən yoxla" : "Yeniden dene"); b.setOnClickListener(x -> kur(KOK));
        k.addView(t); k.addView(b, new android.widget.LinearLayout.LayoutParams(-2, -2)); setContentView(k);
    }

    private WebResourceResponse dosya(String yol) {
        if (yol.contains("..")) return null;
        try { return yanit(tur(yol), getAssets().open(yol)); } catch (Exception e) { return null; }   // pakette yoksa internetten
    }

    private static WebResourceResponse yanit(String tur, InputStream g) {
        Map<String, String> b = new HashMap<>();
        b.put("Access-Control-Allow-Origin", "*"); b.put("Cache-Control", "no-cache");
        return new WebResourceResponse(tur, tur.startsWith("image/") || tur.startsWith("font/") ? null : "utf-8", 200, "OK", b, g);
    }

    private static String tur(String y) {
        if (y.endsWith(".html")) return "text/html";
        if (y.endsWith(".js")) return "text/javascript";
        if (y.endsWith(".json")) return "application/json";
        if (y.endsWith(".png")) return "image/png";
        if (y.endsWith(".css")) return "text/css";
        if (y.endsWith(".woff2")) return "font/woff2";
        return "text/plain";
    }

    private class Krom extends WebChromeClient {
        @Override
        public void onPermissionRequest(PermissionRequest r) {
            boolean ses = ALAN.equals(r.getOrigin().getHost()) && r.getResources().length == 1 && PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(r.getResources()[0]);
            if (!ses) { r.deny(); return; }
            izin(ok -> { if (ok) r.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE}); else r.deny(); }, Manifest.permission.RECORD_AUDIO);
        }

        @Override
        public void onGeolocationPermissionsShowPrompt(String kaynak, GeolocationPermissions.Callback c) {
            if (!ALAN.equals(Uri.parse(kaynak).getHost())) { c.invoke(kaynak, false, false); return; }
            izin(ok -> c.invoke(kaynak, ok, false), Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION);
        }

        @Override
        public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> s, FileChooserParams p) {
            if (dosyaSonu != null) dosyaSonu.onReceiveValue(null);
            dosyaSonu = s;
            try { dosyaSec.launch(p.createIntent()); return true; } catch (Exception e) { dosyaSonu = null; return false; }
        }
    }

    /** İzinlerden biri varsa hemen, yoksa kullanıcıya sorup sonucu bildirir. */
    private void izin(Consumer<Boolean> s, String... izinler) {
        for (String i : izinler) if (checkSelfPermission(i) == PackageManager.PERMISSION_GRANTED) { s.accept(true); return; }
        if (izinSonu != null) { s.accept(false); return; }
        izinSonu = s; izinIste.launch(izinler);
    }

    // ---------- köprü ----------
    private String bildirimDurumu() {
        if (androidx.core.app.NotificationManagerCompat.from(this).areNotificationsEnabled()) return "granted";
        return getSharedPreferences("uygulama", MODE_PRIVATE).getBoolean("bildirimSoruldu", false) || Build.VERSION.SDK_INT < 33 ? "denied" : "default";
    }

    private JSONObject durum() {
        JSONObject j = new JSONObject();
        try { j.put("surum", BuildConfig.VERSION_NAME); j.put("kod", BuildConfig.VERSION_CODE); j.put("play", BuildConfig.PLAY); j.put("push", BuildConfig.PUSH); j.put("bildirim", bildirimDurumu()); } catch (Exception e) { /* olmaz */ }
        return j;
    }

    void olay(String ad, Object veri) {
        runOnUiThread(() -> { if (kopru != null) try { kopru.postMessage(new JSONObject().put("olay", ad).put("veri", veri).toString()); } catch (Exception e) { /* sayfa kapandı */ } });
    }

    /** Oyunun bir isteğine verilecek tek cevap */
    class Cevap {
        private final JavaScriptReplyProxy p; private final int id;
        Cevap(JavaScriptReplyProxy p, int id) { this.p = p; this.id = id; }
        void tamam(Object s) { gonder(j -> j.put("sonuc", s == null ? JSONObject.NULL : s)); }
        void hata(String m, String kod) { gonder(j -> { j.put("hata", m == null ? "hata" : m); if (kod != null) j.put("kod", kod); }); }
        void vazgecti() { gonder(j -> { j.put("hata", "vazgeçildi"); j.put("ad", "AbortError"); j.put("kod", "auth/popup-closed-by-user"); }); }
        private void gonder(Yaz y) { runOnUiThread(() -> { try { JSONObject j = new JSONObject().put("id", id); y.yaz(j); p.postMessage(j.toString()); } catch (Exception e) { /* sayfa kapandı */ } }); }
    }
    private interface Yaz { void yaz(JSONObject j) throws Exception; }

    private void is(String is, JSONObject v, Cevap c) throws Exception {
        switch (is) {
            case "google": google(c); break;
            case "uyanik":
                if (v.optBoolean("acik")) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                c.tamam(true); break;
            case "paylas": paylas(v, c); break;
            case "bildirimIzni":
                getSharedPreferences("uygulama", MODE_PRIVATE).edit().putBoolean("bildirimSoruldu", true).apply();
                if (Build.VERSION.SDK_INT < 33) c.tamam(bildirimDurumu()); else izin(ok -> c.tamam(bildirimDurumu()), Manifest.permission.POST_NOTIFICATIONS);
                break;
            case "bildirim": { Map<String, String> d = new HashMap<>(); for (java.util.Iterator<String> k = v.keys(); k.hasNext(); ) { String a = k.next(); d.put(a, v.optString(a)); } Bildirim.goster(this, d); c.tamam(true); break; }
            case "pushAl": if (!BuildConfig.PUSH) { c.hata("bildirim ayarı yok", null); break; }
                FirebaseMessaging.getInstance().getToken().addOnCompleteListener(t -> { if (t.isSuccessful()) c.tamam(t.getResult()); else c.hata(String.valueOf(t.getException()), null); }); break;
            case "pushSil": if (!BuildConfig.PUSH) { c.tamam(true); break; }
                FirebaseMessaging.getInstance().deleteToken().addOnCompleteListener(t -> { if (t.isSuccessful()) c.tamam(true); else c.hata(String.valueOf(t.getException()), null); }); break;
            case "oturum": Oturum.kaydet(this, v); c.tamam(true); break;
            case "surumBak": if (BuildConfig.PLAY) c.hata("play", null); else guncelle.bak(c); break;
            case "surumKur": if (BuildConfig.PLAY) c.hata("play", null); else guncelle.kur(c); break;
            default: c.hata("bilinmeyen istek", null);
        }
    }

    /** Google girişi: Android'in kendi hesap seçicisi. Sonuç oyundaki hesap sistemine kimlik olarak verilir. */
    private void google(Cevap c) {
        int id = getResources().getIdentifier("default_web_client_id", "string", getPackageName());
        if (id == 0) { c.hata("Google girişi henüz ayarlanmadı", "auth/operation-not-supported"); return; }
        GetCredentialRequest q = new GetCredentialRequest.Builder().addCredentialOption(new GetSignInWithGoogleOption.Builder(getString(id)).build()).build();
        CredentialManager.create(this).getCredentialAsync(this, q, new CancellationSignal(), getMainExecutor(), new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
            @Override public void onResult(GetCredentialResponse r) {
                Credential k = r.getCredential();
                if (k instanceof CustomCredential && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(k.getType())) c.tamam(GoogleIdTokenCredential.createFrom(k.getData()).getIdToken());
                else c.hata("beklenmeyen kimlik", "auth/internal-error");
            }
            @Override public void onError(GetCredentialException e) { if (e instanceof GetCredentialCancellationException) c.vazgecti(); else c.hata(e.getMessage(), "auth/internal-error"); }
        });
    }

    private void paylas(JSONObject v, Cevap c) throws Exception {
        Intent i = new Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, v.optString("metin")).setType("text/plain");
        if (v.has("dosya")) {
            File k = new File(getCacheDir(), "paylas"); k.mkdirs();
            File[] eski = k.listFiles(); if (eski != null) for (File f : eski) f.delete();
            File f = new File(k, v.optString("ad", "harf-carki").replaceAll("[^A-Za-z0-9._-]", "_"));
            try (FileOutputStream o = new FileOutputStream(f)) { o.write(Base64.decode(v.getString("dosya"), Base64.DEFAULT)); }
            Uri u = FileProvider.getUriForFile(this, getPackageName() + ".dosya", f);
            i.setType(v.optString("tur", "*/*")).putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            i.setClipData(android.content.ClipData.newRawUri("", u));
        }
        startActivity(Intent.createChooser(i, null)); c.tamam(true);
    }
}
