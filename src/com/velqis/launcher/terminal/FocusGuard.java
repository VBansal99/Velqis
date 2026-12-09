package com.velqis.launcher.terminal;

import android.content.Context;
import android.content.SharedPreferences;

import com.velqis.launcher.LauncherPrefs;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The "one screen" rules: work apps, a daily schedule, a pomodoro timer, gated apps that need a
 * typed confirmation, per-day launch counts and command aliases. Everything lives in the
 * launcher's own preferences; nothing here can stop an app that is started from elsewhere.
 */
public final class FocusGuard {

    private static final String K_WORK = "fg_work";
    private static final String K_GATES = "fg_gates";
    private static final String K_SCHEDULE = "fg_schedule";
    private static final String K_TIMER_END = "fg_timer_end";
    private static final String K_ALLOW_PKG = "fg_allow_pkg";
    private static final String K_ALLOW_UNTIL = "fg_allow_until";
    private static final String P_ALIAS = "fg_alias_";
    private static final String P_STAT = "fg_stat_";
    public static final String PHRASE = "i am sure";

    private FocusGuard() { }

    private static SharedPreferences prefs(Context c) {
        return LauncherPrefs.getPrefs(c);
    }

    // ---- package sets -------------------------------------------------------------------------

    private static Set<String> getSet(Context c, String key) {
        Set<String> out = new LinkedHashSet<>();
        String raw = prefs(c).getString(key, "");
        for (String s : raw.split(",")) {
            if (!s.isEmpty()) {
                out.add(s);
            }
        }
        return out;
    }

    private static void putSet(Context c, String key, Set<String> set) {
        prefs(c).edit().putString(key, String.join(",", set)).apply();
    }

    public static Set<String> workApps(Context c) { return getSet(c, K_WORK); }
    public static void setWorkApps(Context c, Set<String> s) { putSet(c, K_WORK, s); }
    public static Set<String> gates(Context c) { return getSet(c, K_GATES); }
    public static void setGates(Context c, Set<String> s) { putSet(c, K_GATES, s); }

    // ---- schedule and timer -------------------------------------------------------------------

    public static String schedule(Context c) {
        return prefs(c).getString(K_SCHEDULE, "");
    }

    public static boolean setSchedule(Context c, String value) {
        if (!value.isEmpty() && !value.matches("([01]?\\d|2[0-3]):[0-5]\\d-([01]?\\d|2[0-3]):[0-5]\\d")) {
            return false;
        }
        prefs(c).edit().putString(K_SCHEDULE, value).apply();
        return true;
    }

    private static int minutes(String hhmm) {
        String[] p = hhmm.split(":");
        return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
    }

    public static boolean scheduleActive(Context c) {
        String s = schedule(c);
        if (s.isEmpty()) {
            return false;
        }
        String[] range = s.split("-");
        int from = minutes(range[0]);
        int to = minutes(range[1]);
        Calendar now = Calendar.getInstance();
        int cur = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        return from <= to ? cur >= from && cur < to : cur >= from || cur < to;
    }

    public static void startTimer(Context c, int minutes) {
        prefs(c).edit().putLong(K_TIMER_END, System.currentTimeMillis() + minutes * 60_000L).apply();
    }

    public static void stopTimer(Context c) {
        prefs(c).edit().remove(K_TIMER_END).apply();
    }

    public static long timerRemainingMs(Context c) {
        long end = prefs(c).getLong(K_TIMER_END, 0);
        return Math.max(0, end - System.currentTimeMillis());
    }

    public static boolean focusActive(Context c) {
        return timerRemainingMs(c) > 0 || scheduleActive(c);
    }

    // ---- blocking -----------------------------------------------------------------------------

    /** Why the launch of {@code pkg} should be held back, or null when it may go ahead. */
    public static String blockReason(Context c, String pkg) {
        if (pkg == null || pkg.equals(c.getPackageName())) {
            return null;
        }
        SharedPreferences p = prefs(c);
        if (pkg.equals(p.getString(K_ALLOW_PKG, "")) && System.currentTimeMillis()
                < p.getLong(K_ALLOW_UNTIL, 0)) {
            return null;
        }
        if (focusActive(c)) {
            Set<String> work = workApps(c);
            if (!work.isEmpty() && !work.contains(pkg)) {
                return timerRemainingMs(c) > 0 ? "focus timer is running" : "work hours";
            }
        }
        if (gates(c).contains(pkg)) {
            return "gated app";
        }
        return null;
    }

    public static void allowOnce(Context c, String pkg) {
        prefs(c).edit().putString(K_ALLOW_PKG, pkg)
                .putLong(K_ALLOW_UNTIL, System.currentTimeMillis() + 60_000L).apply();
    }

    // ---- per-day launch counts ----------------------------------------------------------------

    private static String today() {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
    }

    public static void recordLaunch(Context c, String pkg) {
        if (pkg == null || pkg.equals(c.getPackageName())) {
            return;
        }
        String key = P_STAT + today() + "_" + pkg;
        SharedPreferences p = prefs(c);
        p.edit().putInt(key, p.getInt(key, 0) + 1).apply();
    }

    /** Packages launched today, most opened first. */
    public static List<Map.Entry<String, Integer>> topToday(Context c, int limit) {
        String prefix = P_STAT + today() + "_";
        Map<String, Integer> counts = new HashMap<>();
        for (Map.Entry<String, ?> e : prefs(c).getAll().entrySet()) {
            if (e.getKey().startsWith(prefix) && e.getValue() instanceof Integer) {
                counts.put(e.getKey().substring(prefix.length()), (Integer) e.getValue());
            }
        }
        List<Map.Entry<String, Integer>> list = new ArrayList<>(counts.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());
        return list.size() > limit ? list.subList(0, limit) : list;
    }

    // ---- aliases ------------------------------------------------------------------------------

    public static String alias(Context c, String name) {
        return prefs(c).getString(P_ALIAS + name, null);
    }

    public static void setAlias(Context c, String name, String value) {
        if (value == null) {
            prefs(c).edit().remove(P_ALIAS + name).apply();
        } else {
            prefs(c).edit().putString(P_ALIAS + name, value).apply();
        }
    }

    public static Map<String, String> aliases(Context c) {
        Map<String, String> out = new java.util.TreeMap<>();
        for (Map.Entry<String, ?> e : prefs(c).getAll().entrySet()) {
            if (e.getKey().startsWith(P_ALIAS) && e.getValue() instanceof String) {
                out.put(e.getKey().substring(P_ALIAS.length()), (String) e.getValue());
            }
        }
        return out;
    }
}
