package com.ashumar.a3mal;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** عدّاد عائم فوق كل التطبيقات: الرقم فوق، وزر «اضغط» تحته */
public class OverlayService extends Service {
    private WindowManager wm;
    private LinearLayout root;
    private TextView name, count, btn;
    private WindowManager.LayoutParams lp;
    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean locked = false;
    private float d;

    private final Runnable refresher = new Runnable() {
        @Override public void run() { refresh(); h.postDelayed(this, 1000); }
    };

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        startFg();
        d = getResources().getDisplayMetrics().density;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        build();
        h.post(refresher);
    }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        if (i != null && "STOP".equals(i.getAction())) { stopSelf(); return START_NOT_STICKY; }
        return START_NOT_STICKY;
    }

    private void startFg() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null && nm.getNotificationChannel("overlay") == null) {
            nm.createNotificationChannel(new NotificationChannel("overlay", "العدّاد العائم", NotificationManager.IMPORTANCE_LOW));
        }
        PendingIntent stop = PendingIntent.getService(this, 31,
                new Intent(this, OverlayService.class).setAction("STOP"), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, "overlay")
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("العدّاد العائم شغّال")
                .setContentText("اضغط هنا لإيقافه")
                .setContentIntent(stop)
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(7, n);
    }

    private int dp(float v) { return Math.round(v * d); }

    @SuppressLint("ClickableViewAccessibility")
    private void build() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(10), dp(6), dp(10), dp(10));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xF21238FF, 0xF23D7BFF});
        bg.setCornerRadius(dp(26));
        bg.setStroke(dp(1.5f), 0x99FFFFFF);
        root.setBackground(bg);
        root.setElevation(dp(8));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView close = new TextView(this);
        close.setText("✕");
        close.setTextColor(0xCCFFFFFF);
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        close.setPadding(dp(6), dp(2), dp(6), dp(2));
        close.setOnClickListener(v -> stopSelf());
        name = new TextView(this);
        name.setTextColor(0xFFF3E6C6);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setMaxWidth(dp(110));
        name.setGravity(Gravity.CENTER);
        top.addView(close);
        top.addView(name);
        root.addView(top);

        count = new TextView(this);
        count.setTextColor(0xFFFFFFFF);
        count.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        count.setTypeface(Typeface.DEFAULT_BOLD);
        count.setGravity(Gravity.CENTER);
        root.addView(count);

        btn = new TextView(this);
        btn.setText("اضغط");
        btn.setTextColor(0xFF0B1460);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setGravity(Gravity.CENTER);
        GradientDrawable bb = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFFFFFAF0, 0xFFF3E6C6});
        bb.setShape(GradientDrawable.OVAL);
        bb.setStroke(dp(2), 0xFFFFFFFF);
        btn.setBackground(bb);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(dp(78), dp(78));
        bl.topMargin = dp(4);
        root.addView(btn, bl);
        btn.setOnClickListener(v -> tap());
        btn.setOnLongClickListener(v -> { undo(); return true; });

        lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.x = dp(16);
        lp.y = dp(220);

        root.setOnTouchListener(new View.OnTouchListener() {
            int sx, sy; float tx, ty;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = lp.x; sy = lp.y; tx = e.getRawX(); ty = e.getRawY(); return true;
                    case MotionEvent.ACTION_MOVE:
                        lp.x = sx + (int) (e.getRawX() - tx);
                        lp.y = sy + (int) (e.getRawY() - ty);
                        try { wm.updateViewLayout(root, lp); } catch (Exception ignored) {}
                        return true;
                }
                return false;
            }
        });
        wm.addView(root, lp);
        refresh();
    }

    /** يرجع [مفتاح الليلة, الأعمال, الحالة] أو null */
    private Object[] ctx() {
        JSONArray night = Store.currentNight(this, System.currentTimeMillis());
        JSONArray acts = Store.acts(this);
        if (night == null || acts.length() == 0) return null;
        String key = night.optString(2);
        return new Object[]{key, acts, Store.state(this, key, acts.length())};
    }

    private void refresh() {
        Object[] x = ctx();
        if (x == null) { name.setText("افتح التطبيق مرّة"); count.setText("—"); return; }
        JSONArray acts = (JSONArray) x[1];
        JSONObject st = (JSONObject) x[2];
        if (st.optBoolean("fin")) { name.setText("تقبّل الله"); count.setText("✓"); return; }
        int i = Math.min(st.optInt("i"), acts.length() - 1);
        JSONObject a = acts.optJSONObject(i);
        int target = a == null ? 1 : a.optInt("c", 1);
        int v = st.optJSONArray("c") == null ? 0 : st.optJSONArray("c").optInt(i);
        name.setText(Store.ar(i + 1) + ". " + (a == null ? "" : a.optString("n")));
        count.setText(Store.ar(v) + " / " + Store.ar(target));
    }

    private void vib(long[] p) {
        try {
            Vibrator vb = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (vb != null) vb.vibrate(p.length == 1 ? VibrationEffect.createOneShot(p[0], VibrationEffect.DEFAULT_AMPLITUDE)
                    : VibrationEffect.createWaveform(p, -1));
        } catch (Exception ignored) {}
    }

    private void tap() {
        if (locked) return;
        try {
            Object[] x = ctx();
            if (x == null) return;
            String key = (String) x[0];
            JSONArray acts = (JSONArray) x[1];
            JSONObject st = (JSONObject) x[2];
            if (st.optBoolean("fin")) return;
            int i = Math.min(st.optInt("i"), acts.length() - 1);
            int target = acts.getJSONObject(i).optInt("c", 1);
            JSONArray c = st.getJSONArray("c");
            int v = c.optInt(i);
            if (v >= target) { advance(); refresh(); return; }
            v++;
            c.put(i, v);
            Store.saveState(this, key, st);
            if (v >= target) {
                vib(new long[]{0, 60, 60, 140});
                locked = true;
                h.postDelayed(() -> { locked = false; advance(); refresh(); }, 700);
            } else {
                vib(v % 100 == 0 ? new long[]{0, 90, 50, 90} : new long[]{15});
            }
            refresh();
        } catch (Exception ignored) {}
    }

    private void advance() {
        try {
            Object[] x = ctx();
            if (x == null) return;
            JSONArray acts = (JSONArray) x[1];
            JSONObject st = (JSONObject) x[2];
            int i = st.optInt("i");
            if (i < acts.length() - 1) st.put("i", i + 1); else st.put("fin", true);
            Store.saveState(this, (String) x[0], st);
        } catch (Exception ignored) {}
    }

    private void undo() {
        try {
            Object[] x = ctx();
            if (x == null) return;
            JSONObject st = (JSONObject) x[2];
            JSONArray c = st.getJSONArray("c");
            int i = st.optInt("i");
            if (st.optBoolean("fin")) st.put("fin", false);
            else if (c.optInt(i) > 0) c.put(i, c.optInt(i) - 1);
            else if (i > 0) st.put("i", i - 1);
            Store.saveState(this, (String) x[0], st);
            vib(new long[]{40});
            refresh();
        } catch (Exception ignored) {}
    }

    @Override
    public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        try { if (root != null) wm.removeView(root); } catch (Exception ignored) {}
        super.onDestroy();
    }
}
