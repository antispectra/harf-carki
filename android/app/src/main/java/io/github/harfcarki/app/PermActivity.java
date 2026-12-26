package io.github.harfcarki.app;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Açılış izin ekranı: bildirim, pil kısıtlaması, otomatik başlatma, arka planda açılma (Xiaomi/Redmi/POCO vb.).
 * Telefon desteklemiyorsa o satır hiç görünmez. Hepsi tamamsa doğrudan oyuna geçer.
 */
public class PermActivity extends Activity {
    private static final int REQ_NOTIF = 7;
    private static final int GREEN = Color.parseColor("#2f6f5e");
    private static final int BG = Color.parseColor("#111614");
    private static final int CARD = Color.parseColor("#1b2320");
    private static final int MUTED = Color.parseColor("#9aa6a0");
    private SharedPreferences sp;
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("perm", MODE_PRIVATE);
        if (allDone()) { openGame(); return; }
        build();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (list != null) fill();
    }

    private boolean isTr() {
        String l = java.util.Locale.getDefault().getLanguage();
        return !"az".equals(l);
    }

    private String tx(String tr, String az) { return isTr() ? tr : az; }

    private boolean notifOk() {
        if (Build.VERSION.SDK_INT < 33) return true;
        return checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean batteryOk() {
        if (Build.VERSION.SDK_INT < 23) return true;
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        return pm == null || pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    private boolean can(Intent i) {
        try { if (i == null) return false;
            // Ekranı adıyla verilen istek her zaman "var" görünür; telefonda gerçekten olup olmadığına bakılır
            if (i.getComponent() != null) { getPackageManager().getActivityInfo(i.getComponent(), 0); return true; }
            return i.resolveActivity(getPackageManager()) != null; } catch (Exception e) { return false; }
    }

    private Intent comp(String pkg, String cls) {
        Intent i = new Intent();
        i.setComponent(new ComponentName(pkg, cls));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return i;
    }

    /** Üreticiye göre "otomatik başlatma" ekranı */
    private Intent autostartIntent() {
        List<Intent> c = new ArrayList<>();
        c.add(comp("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"));
        c.add(comp("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"));
        c.add(comp("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"));
        c.add(comp("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"));
        c.add(comp("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"));
        c.add(comp("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"));
        c.add(comp("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"));
        c.add(comp("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"));
        c.add(comp("com.letv.android.letvsafe", "com.letv.android.letvsafe.AutobootManageActivity"));
        c.add(comp("com.asus.mobilemanager", "com.asus.mobilemanager.entry.FunctionActivity"));
        for (Intent i : c) if (can(i)) return i;
        return null;
    }

    /** Xiaomi/Redmi/POCO: "arka planda açılır pencere" ve diğer özel izinler */
    private Intent miuiOtherIntent() {
        Intent i = comp("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity");
        i.setAction("miui.intent.action.APP_PERM_EDITOR");
        i.putExtra("extra_pkgname", getPackageName());
        if (can(i)) return i;
        Intent j = comp("com.miui.securitycenter", "com.miui.permcenter.permissions.AppPermissionsEditorActivity");
        j.setAction("miui.intent.action.APP_PERM_EDITOR");
        j.putExtra("extra_pkgname", getPackageName());
        if (can(j)) return j;
        return null;
    }

    private Intent appDetails() {
        Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return i;
    }

    private boolean allDone() {
        boolean a = autostartIntent() == null || sp.getBoolean("auto", false);
        boolean o = miuiOtherIntent() == null || sp.getBoolean("other", false);
        return sp.getBoolean("skip", false) || (notifOk() && batteryOk() && a && o);
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable round(int color, int r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(r));
        return g;
    }

    private void build() {
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(40), dp(22), dp(28));
        sv.addView(root);
        // Android 15 ve sonrasında ekran sistem çubuklarının altına uzar; içerik aynı yerde kalsın.
        if (Build.VERSION.SDK_INT >= 35) sv.setOnApplyWindowInsetsListener((v, w) -> {
            android.graphics.Insets s1 = w.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
            v.setPadding(s1.left, s1.top, s1.right, s1.bottom);
            return w;
        });

        TextView t = new TextView(this);
        t.setText(tx("Harf Çarkı için izinler", "Harf Çarkı üçün icazələr"));
        t.setTextColor(Color.WHITE);
        t.setTextSize(24);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(t);

        TextView s = new TextView(this);
        s.setText(tx("Mesaj ve davet bildirimlerinin uygulama kapalıyken de gelmesi için aşağıdaki izinleri aç.",
                "Mesaj və dəvət bildirişlərinin tətbiq bağlı olanda da gəlməsi üçün aşağıdakı icazələri aç."));
        s.setTextColor(MUTED);
        s.setTextSize(15);
        s.setPadding(0, dp(8), 0, dp(18));
        root.addView(s);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);

        Button go = new Button(this);
        go.setText(tx("Oyuna başla", "Oyuna başla"));
        go.setAllCaps(false);
        go.setTextColor(Color.WHITE);
        go.setTextSize(17);
        go.setTypeface(Typeface.DEFAULT_BOLD);
        go.setBackground(round(GREEN, 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(56));
        lp.topMargin = dp(18);
        go.setLayoutParams(lp);
        go.setOnClickListener(v -> openGame());
        root.addView(go);

        TextView skip = new TextView(this);
        skip.setText(tx("Bir daha sorma", "Bir daha soruşma"));
        skip.setTextColor(MUTED);
        skip.setTextSize(14);
        skip.setGravity(Gravity.CENTER);
        skip.setPadding(0, dp(16), 0, 0);
        skip.setOnClickListener(v -> { sp.edit().putBoolean("skip", true).apply(); openGame(); });
        root.addView(skip);

        setContentView(sv);
        fill();
    }

    private void fill() {
        list.removeAllViews();
        if (Build.VERSION.SDK_INT >= 33)
            row("🔔", tx("Bildirimler", "Bildirişlər"), tx("Mesaj, davet ve arkadaş isteklerini göster", "Mesaj, dəvət və dost istəklərini göstər"),
                    notifOk(), v -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF));
        if (Build.VERSION.SDK_INT >= 23)
            row("🔋", tx("Pil kısıtlamasını kaldır", "Batareya məhdudiyyətini götür"), tx("Telefon uygulamayı arka planda kapatmasın", "Telefon tətbiqi arxa planda bağlamasın"),
                    batteryOk(), v -> {
                        Intent i = BuildConfig.PLAY ? new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                : new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()));
                        if (can(i)) startActivity(i); else startActivity(appDetails());
                    });
        final Intent au = autostartIntent();
        if (au != null)
            row("🚀", tx("Otomatik başlatma", "Avtomatik başlatma"), tx("Listede Harf Çarkı'nı aç", "Siyahıda Harf Çarkı'nı aç"),
                    sp.getBoolean("auto", false), v -> { sp.edit().putBoolean("auto", true).apply(); try { startActivity(au); } catch (Exception e) { startActivity(appDetails()); } });
        final Intent ot = miuiOtherIntent();
        if (ot != null)
            row("🪟", tx("Arka planda açılma ve diğer izinler", "Arxa planda açılma və digər icazələr"),
                    tx("\"Arka planda açılır pencereler\" ve \"Kilit ekranında göster\"i aç", "\"Arxa planda açılan pəncərələr\" və \"Kilid ekranında göstər\"i aç"),
                    sp.getBoolean("other", false), v -> { sp.edit().putBoolean("other", true).apply(); try { startActivity(ot); } catch (Exception e) { startActivity(appDetails()); } });
    }

    private void row(String ic, String title, String sub, boolean ok, View.OnClickListener on) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(14), dp(14), dp(14), dp(14));
        r.setBackground(round(CARD, 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(10);
        r.setLayoutParams(lp);

        TextView i = new TextView(this);
        i.setText(ic);
        i.setTextSize(24);
        i.setPadding(0, 0, dp(12), 0);
        r.addView(i);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        TextView a = new TextView(this);
        a.setText(title);
        a.setTextColor(Color.WHITE);
        a.setTextSize(16);
        a.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(a);
        TextView b2 = new TextView(this);
        b2.setText(sub);
        b2.setTextColor(MUTED);
        b2.setTextSize(13);
        col.addView(b2);
        r.addView(col);

        TextView st = new TextView(this);
        st.setText(ok ? "✓" : tx("Aç", "Aç"));
        st.setTextColor(Color.WHITE);
        st.setTextSize(ok ? 18 : 15);
        st.setTypeface(Typeface.DEFAULT_BOLD);
        st.setGravity(Gravity.CENTER);
        st.setPadding(dp(16), dp(8), dp(16), dp(8));
        st.setBackground(round(ok ? Color.parseColor("#2a3430") : GREEN, 999));
        r.addView(st);
        if (!ok) r.setOnClickListener(on);
        list.addView(r);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] p, int[] g) {
        super.onRequestPermissionsResult(code, p, g);
        fill();
    }

    private void openGame() {
        startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP));
        finish();
    }
}
