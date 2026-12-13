package com.ashumar.a3mal;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONArray;

public class MainActivity extends Activity {
    private WebView web;
    private boolean wantOverlay = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        web.setBackgroundColor(0xFF030A3D);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setTextZoom(100);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new Bridge(), "Android");
        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
        ReminderReceiver.channel(this);
        ReminderReceiver.schedule(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (wantOverlay && Settings.canDrawOverlays(this)) {
            wantOverlay = false;
            startOverlay();
        }
        if (web != null) web.evaluateJavascript("window.onNativeResume&&window.onNativeResume()", null);
    }

    @Override
    public void onBackPressed() {
        moveTaskToBack(true);
    }

    void startOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            wantOverlay = true;
            Toast.makeText(this, "اسمح للتطبيق بالظهور فوق التطبيقات الأخرى", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            return;
        }
        startForegroundService(new Intent(this, OverlayService.class));
        moveTaskToBack(true);
    }

    class Bridge {
        @JavascriptInterface public String get(String k) { return Store.get(MainActivity.this, k); }

        @JavascriptInterface public void set(String k, String v) {
            Store.set(MainActivity.this, k, v);
            if ("a3mal:notif".equals(k) || k.startsWith("a3mal:20")) ReminderReceiver.schedule(MainActivity.this);
        }

        @JavascriptInterface public void syncNights(String json) {
            Store.set(MainActivity.this, "a3mal:nights", json);
            ReminderReceiver.schedule(MainActivity.this);
        }

        @JavascriptInterface public boolean remindersOn() { return Store.remindersOn(MainActivity.this); }

        @JavascriptInterface public void setReminders(boolean on) {
            Store.setReminders(MainActivity.this, on);
            ReminderReceiver.schedule(MainActivity.this);
        }

        @JavascriptInterface public void testNotif() { ReminderReceiver.test(MainActivity.this); }

        @JavascriptInterface public void startOverlay() { runOnUiThread(MainActivity.this::startOverlay); }

        @JavascriptInterface public void vibrate(String json) {
            try {
                Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                if (v == null) return;
                json = json.trim();
                if (json.startsWith("[")) {
                    JSONArray a = new JSONArray(json);
                    long[] p = new long[a.length() + 1];
                    for (int i = 0; i < a.length(); i++) p[i + 1] = a.getLong(i);
                    v.vibrate(VibrationEffect.createWaveform(p, -1));
                } else {
                    v.vibrate(VibrationEffect.createOneShot(Long.parseLong(json), VibrationEffect.DEFAULT_AMPLITUDE));
                }
            } catch (Exception ignored) {}
        }
    }
}
