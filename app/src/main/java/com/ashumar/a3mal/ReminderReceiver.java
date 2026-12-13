package com.ashumar.a3mal;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

/** تذكير كل ساعتين من المغرب حتى الفجر */
public class ReminderReceiver extends BroadcastReceiver {
    static final String ACTION_REMIND = "com.ashumar.a3mal.REMIND";
    static final String CHANNEL = "reminders";
    static final long TWO_H = 2L * 3600_000L;

    @Override
    public void onReceive(Context c, Intent in) {
        String a = in.getAction();
        if (ACTION_REMIND.equals(a)) {
            long now = System.currentTimeMillis();
            JSONArray night = Store.currentNight(c, now);
            JSONObject cfg = Store.notif(c);
            boolean skip = cfg.optBoolean("stopDone", true) && night != null && Store.nightDone(c, night.optString(2));
            if (Store.remindersOn(c) && Store.inNight(night, now) && !skip) notifyNow(c, night, now);
        }
        schedule(c);
    }

    /** أوقات التذكير لليلة واحدة حسب الإعدادات */
    static java.util.List<Long> slots(JSONObject cfg, long m, long f) {
        java.util.List<Long> l = new java.util.ArrayList<>();
        long every = Math.max(1, cfg.optInt("every", 2)) * 3600_000L;
        long t = cfg.optBoolean("maghrib", true) ? m : m + every;
        for (; t < f - 10 * 60_000L; t += every) l.add(t);
        int pre = cfg.optInt("pre", 0);
        if (pre > 0) {
            long p = f - pre * 60_000L;
            boolean near = false;
            for (long x : l) if (Math.abs(x - p) < 15 * 60_000L) near = true;
            if (p > m && !near) l.add(p);
        }
        java.util.Collections.sort(l);
        return l;
    }

    static long nextTime(Context c, long now) {
        JSONObject cfg = Store.notif(c);
        JSONArray n = Store.nights(c);
        for (int i = 0; i < n.length(); i++) {
            JSONArray x = n.optJSONArray(i);
            if (x == null) continue;
            long m = x.optLong(0), f = x.optLong(1);
            if (f <= now) continue;
            if (cfg.optBoolean("stopDone", true) && m <= now && Store.nightDone(c, x.optString(2))) continue;
            for (long t : slots(cfg, m, f)) if (t > now + 30_000L) return t;
        }
        return -1;
    }

    static PendingIntent pi(Context c) {
        Intent i = new Intent(c, ReminderReceiver.class).setAction(ACTION_REMIND);
        return PendingIntent.getBroadcast(c, 11, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent p = pi(c);
        am.cancel(p);
        if (!Store.remindersOn(c)) return;
        long t = nextTime(c, System.currentTimeMillis());
        if (t <= 0) return;
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p);
        }
    }

    static void channel(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null || nm.getNotificationChannel(CHANNEL) != null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "تذكير أعمال أشهر النور", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("تذكير كل ساعتين من المغرب حتى الفجر");
        ch.enableVibration(true);
        nm.createNotificationChannel(ch);
    }

    static void notifyNow(Context c, JSONArray night, long now) {
        channel(c);
        JSONObject cfg = Store.notif(c);
        long left = Math.max(0, night.optLong(1) - now);
        long h = left / 3600_000L, m = (left % 3600_000L) / 60_000L;
        String rest = "باقي " + (h > 0 ? Store.ar(h) + " س و" : "") + Store.ar(m) + " د حتى صلاة الصبح";

        JSONArray acts = Store.acts(c);
        String prog = "";
        if (acts.length() > 0) {
            JSONObject st = Store.state(c, night.optString(2), acts.length());
            int d = Store.doneCount(st, acts);
            prog = d >= acts.length() ? "أنهيت أعمال الليلة، تقبّل الله"
                    : "خلصت " + Store.ar(d) + " من " + Store.ar(acts.length()) + " أعمال";
        }
        StringBuilder body = new StringBuilder();
        if (cfg.optBoolean("left", true)) body.append(rest);
        if (cfg.optBoolean("prog", true) && !prog.isEmpty()) body.append(body.length() > 0 ? "\n" : "").append(prog);
        if (body.length() == 0) body.append("حان وقت أعمال الليلة");
        boolean start = Math.abs(now - night.optLong(0)) < 5 * 60_000L;
        String title = start ? "بدأ وقت أعمال أشهر النور" : "تذكير: أعمال أشهر النور";
        String first = body.toString().split("\n")[0];

        Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pOpen = PendingIntent.getActivity(c, 12, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(title)
                .setContentText(first)
                .setStyle(new Notification.BigTextStyle().bigText(body.toString()))
                .setColor(0xFF1F5BFF)
                .setContentIntent(pOpen)
                .setAutoCancel(true)
                .build();
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        try { if (nm != null) nm.notify(21, n); } catch (SecurityException ignored) {}
    }

    /** تذكير تجريبي من الإعدادات */
    static void test(Context c) {
        long now = System.currentTimeMillis();
        JSONArray n = Store.nights(c);
        for (int i = 0; i < n.length(); i++) {
            JSONArray x = n.optJSONArray(i);
            if (x != null && x.optLong(1) > now) { notifyNow(c, x, now); return; }
        }
    }
}
