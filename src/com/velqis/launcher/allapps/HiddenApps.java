package com.velqis.launcher.allapps;

import android.content.Context;
import android.content.SharedPreferences;

import com.velqis.launcher.LauncherPrefs;

import java.util.HashSet;
import java.util.Set;

/**
 * Apps the user chose to hide from the app drawer. Hidden apps are still found by search, so they
 * are tucked away rather than lost.
 */
public final class HiddenApps {

    private static final String KEY = "hidden_apps";

    private HiddenApps() { }

    public static boolean isHidden(Context context, String packageName) {
        return LauncherPrefs.getPrefs(context).getStringSet(KEY, java.util.Collections.emptySet())
                .contains(packageName);
    }

    /** Hides or unhides the package. Returns the new hidden state. */
    public static boolean toggle(Context context, String packageName) {
        SharedPreferences prefs = LauncherPrefs.getPrefs(context);
        Set<String> hidden = new HashSet<>(
                prefs.getStringSet(KEY, java.util.Collections.emptySet()));
        boolean nowHidden = hidden.add(packageName);
        if (!nowHidden) {
            hidden.remove(packageName);
        }
        prefs.edit().putStringSet(KEY, hidden).apply();
        return nowHidden;
    }
}
