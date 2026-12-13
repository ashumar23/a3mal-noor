package com.ashumar.a3mal;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

/** تخزين مشترك بين الواجهة (WebView) والعدّاد العائم والتذكيرات */
final class Store {
    private Store() {}

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("a3mal", Context.MODE_PRIVATE);
    }

    static String get(Context c, String k) { return prefs(c).getString(k, null); }

    static void set(Context c, String k, String v) { prefs(c).edit().putString(k, v).commit(); }

    static boolean remindersOn(Context c) { return notif(c).optBoolean("on", prefs(c).getBoolean("reminders", true)); }

    /** إعدادات التذكير من شاشة الإعدادات */
    static JSONObject notif(Context c) {
        JSONObject o;
        try { String s = get(c, "a3mal:notif"); o = s == null ? new JSONObject() : new JSONObject(s); }
        catch (Exception e) { o = new JSONObject(); }
        try {
            if (!o.has("on")) o.put("on", prefs(c).getBoolean("reminders", true));
            if (!o.has("every")) o.put("every", 2);
            if (!o.has("maghrib")) o.put("maghrib", true);
            if (!o.has("pre")) o.put("pre", 0);
            if (!o.has("stopDone")) o.put("stopDone", true);
            if (!o.has("left")) o.put("left", true);
            if (!o.has("prog")) o.put("prog", true);
        } catch (Exception ignored) {}
        return o;
    }

    static boolean nightDone(Context c, String key) {
        JSONArray acts = acts(c);
        if (acts.length() == 0) return false;
        JSONObject st = state(c, key, acts.length());
        return st.optBoolean("fin") || doneCount(st, acts) >= acts.length();
    }

    static void setReminders(Context c, boolean on) { prefs(c).edit().putBoolean("reminders", on).commit(); }

    /** كل ليلة: [وقت المغرب, وقت الفجر التالي, مفتاح الليلة] بالميلي ثانية، مرتّبة تصاعدياً */
    static JSONArray nights(Context c) {
        try {
            String s = get(c, "a3mal:nights");
            return s == null ? new JSONArray() : new JSONArray(s);
        } catch (Exception e) { return new JSONArray(); }
    }

    /** آخر ليلة بدأ مغربها قبل الآن */
    static JSONArray currentNight(Context c, long now) {
        JSONArray n = nights(c), best = null;
        for (int i = 0; i < n.length(); i++) {
            JSONArray x = n.optJSONArray(i);
            if (x != null && x.optLong(0) <= now) best = x;
        }
        return best;
    }

    static boolean inNight(JSONArray x, long now) {
        return x != null && now >= x.optLong(0) && now < x.optLong(1);
    }

    static JSONArray acts(Context c) {
        try {
            String s = get(c, "a3mal:acts");
            return s == null ? new JSONArray() : new JSONArray(s);
        } catch (Exception e) { return new JSONArray(); }
    }

    static JSONObject state(Context c, String key, int n) {
        try {
            String s = get(c, "a3mal:" + key);
            if (s != null) {
                JSONObject o = new JSONObject(s);
                JSONArray arr = o.optJSONArray("c");
                if (arr == null) { arr = new JSONArray(); o.put("c", arr); }
                for (int i = arr.length(); i < n; i++) arr.put(0);
                return o;
            }
            JSONArray z = new JSONArray();
            for (int i = 0; i < n; i++) z.put(0);
            return new JSONObject().put("i", 0).put("c", z);
        } catch (Exception e) { return new JSONObject(); }
    }

    static void saveState(Context c, String key, JSONObject o) { set(c, "a3mal:" + key, o.toString()); }

    static int doneCount(JSONObject st, JSONArray acts) {
        JSONArray c = st.optJSONArray("c");
        if (c == null) return 0;
        int d = 0;
        for (int i = 0; i < acts.length(); i++) {
            JSONObject a = acts.optJSONObject(i);
            if (a != null && c.optInt(i) >= a.optInt("c")) d++;
        }
        return d;
    }

    static String ar(long n) {
        String s = String.valueOf(n);
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) b.append(ch >= '0' && ch <= '9' ? (char) ('٠' + (ch - '0')) : ch);
        return b.toString();
    }
}
