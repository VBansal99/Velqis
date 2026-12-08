package com.velqis.launcher.allapps;

import android.content.Context;
import android.content.SharedPreferences;

import com.velqis.launcher.LauncherPrefs;
import com.velqis.launcher.model.data.AppInfo;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Remembers how often, how recently and at what time of day apps are launched from the launcher,
 * fully on device. Drives the "Recent" and time-of-day suggestion rows, the usage glow behind
 * frequently used icons, and the app detail card.
 */
public final class AppUsageTracker {

    private static final String PREFIX_COUNT = "usage_count_";
    private static final String PREFIX_LAST = "usage_last_";
    private static final String PREFIX_BUCKET = "usage_bucket_";
    public static final int ROW_SIZE = 5;

    private static final int HEAT_MIN_LAUNCHES = 3;
    private static final int HEAT_TOP_APPS = 8;

    // Cached snapshot used by the heat glow, rebuilt after every recorded launch.
    private static volatile Map<String, Float> sHeat = null;

    private AppUsageTracker() { }

    /** Records one launch of the given package. */
    public static void record(Context context, String packageName) {
        if (packageName == null || packageName.equals(context.getPackageName())) {
            return;
        }
        SharedPreferences prefs = LauncherPrefs.getPrefs(context);
        String bucketKey = PREFIX_BUCKET + currentBucket() + "_" + packageName;
        prefs.edit()
                .putInt(PREFIX_COUNT + packageName, prefs.getInt(PREFIX_COUNT + packageName, 0) + 1)
                .putLong(PREFIX_LAST + packageName, System.currentTimeMillis())
                .putInt(bucketKey, prefs.getInt(bucketKey, 0) + 1)
                .apply();
        sHeat = null;
    }

    /** 0 = morning, 1 = afternoon, 2 = evening, 3 = night. */
    public static int currentBucket() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 5 && hour < 12) {
            return 0;
        } else if (hour >= 12 && hour < 17) {
            return 1;
        } else if (hour >= 17 && hour < 22) {
            return 2;
        }
        return 3;
    }

    public static String bucketName(int bucket) {
        switch (bucket) {
            case 0:
                return "Morning picks";
            case 1:
                return "Afternoon picks";
            case 2:
                return "Evening picks";
            default:
                return "Night picks";
        }
    }

    /** How many times the package has been launched from the launcher. */
    public static int launchCount(Context context, String packageName) {
        return LauncherPrefs.getPrefs(context).getInt(PREFIX_COUNT + packageName, 0);
    }

    /** "Mostly mornings" style label for when the package is used most, or null if unclear. */
    public static String topBucketLabel(Context context, String packageName) {
        SharedPreferences prefs = LauncherPrefs.getPrefs(context);
        int best = -1;
        int bestCount = 0;
        int total = 0;
        for (int b = 0; b < 4; b++) {
            int c = prefs.getInt(PREFIX_BUCKET + b + "_" + packageName, 0);
            total += c;
            if (c > bestCount) {
                bestCount = c;
                best = b;
            }
        }
        if (best < 0 || total < 3 || bestCount * 2 < total) {
            return null;
        }
        String[] names = {"Mostly mornings", "Mostly afternoons", "Mostly evenings",
                "Mostly at night"};
        return names[best];
    }

    /** Epoch millis of the last launch, or 0 if never launched. */
    public static long lastLaunch(Context context, String packageName) {
        return LauncherPrefs.getPrefs(context).getLong(PREFIX_LAST + packageName, 0L);
    }

    /**
     * 0..1 "heat" of a package: the most used apps glow, the rest do not. Only the top few apps
     * with a few launches qualify, so the glow stays meaningful.
     */
    public static float heatFor(Context context, String packageName) {
        Map<String, Float> heat = sHeat;
        if (heat == null) {
            heat = buildHeat(context);
            sHeat = heat;
        }
        Float value = heat.get(packageName);
        return value == null ? 0f : value;
    }

    private static Map<String, Float> buildHeat(Context context) {
        Map<String, ?> all = LauncherPrefs.getPrefs(context).getAll();
        List<Map.Entry<String, Integer>> counts = new ArrayList<>();
        for (Map.Entry<String, ?> e : all.entrySet()) {
            if (e.getKey().startsWith(PREFIX_COUNT) && e.getValue() instanceof Integer) {
                counts.add(new java.util.AbstractMap.SimpleEntry<>(
                        e.getKey().substring(PREFIX_COUNT.length()), (Integer) e.getValue()));
            }
        }
        counts.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        Map<String, Float> result = new HashMap<>();
        if (counts.isEmpty()) {
            return result;
        }
        float max = counts.get(0).getValue();
        for (int i = 0; i < counts.size() && i < HEAT_TOP_APPS; i++) {
            int count = counts.get(i).getValue();
            if (count >= HEAT_MIN_LAUNCHES) {
                result.put(counts.get(i).getKey(), Math.max(0.35f, count / max));
            }
        }
        return result;
    }

    /** Most recently launched apps, newest first. */
    public static List<AppInfo> recent(Context context, List<AppInfo> allApps, int limit) {
        Map<String, ?> all = LauncherPrefs.getPrefs(context).getAll();
        List<AppInfo> result = new ArrayList<>(allApps);
        result.removeIf(app -> lastLaunch(all, app) == 0);
        result.sort((a, b) -> Long.compare(lastLaunch(all, b), lastLaunch(all, a)));
        return result.size() > limit ? new ArrayList<>(result.subList(0, limit)) : result;
    }

    /** Apps the user usually opens at this time of day. */
    public static List<AppInfo> suggestedNow(Context context, List<AppInfo> allApps, int limit) {
        Map<String, ?> all = LauncherPrefs.getPrefs(context).getAll();
        final String prefix = PREFIX_BUCKET + currentBucket() + "_";
        List<AppInfo> result = new ArrayList<>(allApps);
        result.removeIf(app -> bucketCount(all, prefix, app) < 2);
        result.sort((a, b) -> Integer.compare(
                bucketCount(all, prefix, b), bucketCount(all, prefix, a)));
        return result.size() > limit ? new ArrayList<>(result.subList(0, limit)) : result;
    }

    /** Most frequently launched apps that are not already in {@code exclude}. */
    public static List<AppInfo> mostUsed(Context context, List<AppInfo> allApps,
            List<AppInfo> exclude, int limit) {
        Map<String, ?> all = LauncherPrefs.getPrefs(context).getAll();
        List<AppInfo> result = new ArrayList<>(allApps);
        result.removeIf(app -> launchCount(all, app) == 0 || exclude.contains(app));
        result.sort((a, b) -> Integer.compare(launchCount(all, b), launchCount(all, a)));
        return result.size() > limit ? new ArrayList<>(result.subList(0, limit)) : result;
    }

    private static int bucketCount(Map<String, ?> all, String prefix, AppInfo app) {
        Object v = all.get(prefix + app.componentName.getPackageName());
        return v instanceof Integer ? (Integer) v : 0;
    }

    private static int launchCount(Map<String, ?> all, AppInfo app) {
        Object v = all.get(PREFIX_COUNT + app.componentName.getPackageName());
        return v instanceof Integer ? (Integer) v : 0;
    }

    private static long lastLaunch(Map<String, ?> all, AppInfo app) {
        Object v = all.get(PREFIX_LAST + app.componentName.getPackageName());
        return v instanceof Long ? (Long) v : 0L;
    }
}
