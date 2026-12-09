package com.velqis.launcher.terminal;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

import com.velqis.launcher.model.data.AppInfo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Parses and runs the launcher's terminal commands. Every command maps to a real, permission-safe
 * Android action; nothing here executes shell commands.
 */
public final class TerminalEngine {

    public static final String PROMPT = "root@velqis:~# ";

    private static final Set<String> COMMANDS = new HashSet<>(Arrays.asList(
            "help", "apps", "search", "open", "settings", "battery", "storage", "network",
            "wifi", "bluetooth", "clear", "history", "theme", "system", "ram",
            "focus", "shield", "studio", "recon", "set", "autoclear", "bars", "uninstall",
            "font", "work", "gate", "pomo", "schedule", "alias", "unalias", "stats", "i", "mic", "notifs"));
    private static final String KEY_STUDIO = "terminal_studio_pkg";

    private final Context mContext;
    private final Supplier<List<AppInfo>> mApps;
    private final Consumer<AppInfo> mLauncher;
    private final List<String> mHistory = new ArrayList<>();

    public TerminalEngine(Context context, Supplier<List<AppInfo>> apps,
            Consumer<AppInfo> launcher) {
        mContext = context;
        mApps = apps;
        mLauncher = launcher;
    }

    public static boolean isCommand(String line) {
        if (line == null) {
            return false;
        }
        String t = line.trim().toLowerCase(Locale.ROOT);
        if (t.isEmpty()) {
            return false;
        }
        return COMMANDS.contains(normalize(t.split("\\s+")[0]));
    }

    /** "./focus.sh" and "focus" are the same quick action. */
    private static String normalize(String word) {
        if (word.startsWith("./")) {
            word = word.substring(2);
        }
        if (word.endsWith(".sh")) {
            word = word.substring(0, word.length() - 3);
        }
        return word;
    }

    /** Commands that start with, or are within two edits of, the typed word. */
    public static List<String> suggest(String word) {
        List<String> out = new ArrayList<>();
        if (word == null || word.trim().isEmpty()) {
            return out;
        }
        String w = normalize(word.trim().toLowerCase(Locale.ROOT));
        List<String> names = new ArrayList<>(COMMANDS);
        java.util.Collections.sort(names);
        for (String c : names) {
            if (c.startsWith(w) || editDistance(c, w) <= 2) {
                out.add(c);
            }
        }
        return out;
    }

    private static int editDistance(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] t = prev;
            prev = cur;
            cur = t;
        }
        return prev[b.length()];
    }

    /** True if some installed app name matches the query. */
    public boolean hasAppMatch(String query) {
        return !match(query).isEmpty();
    }

    /** Result of a command. {@code clear} wipes the console instead of printing. */
    public static final class Result {
        public final List<String> lines = new ArrayList<>();
        public boolean clear;
        /** The activity must be recreated to apply a new theme or font. */
        public boolean recreate;
        /** Start speech recognition and run what was said. */
        public boolean voice;
    }

    public Result execute(String line) {
        Result r = new Result();
        String trimmed = line == null ? "" : line.trim();
        if (trimmed.isEmpty()) {
            return r;
        }
        mHistory.add(trimmed);
        String[] parts = trimmed.split("\\s+", 2);
        String cmd = normalize(parts[0].toLowerCase(Locale.ROOT));
        String arg = parts.length > 1 ? parts[1].trim() : "";
        switch (cmd) {
            case "help":
                r.lines.add("VELQIS COMMANDS  (leading ./ is optional)");
                r.lines.add("");
                r.lines.add("APPS");
                r.lines.add("  apps                 list every installed app");
                r.lines.add("  search <name>        find apps by name");
                r.lines.add("  open <name>          launch an app (or just type its name)");
                r.lines.add("  uninstall <name>     remove an app (system asks to confirm)");
                r.lines.add("");
                r.lines.add("FOCUS");
                r.lines.add("  pomo <min>|stop      focus timer; non-work apps are held back");
                r.lines.add("  work [add|rm <app>]  apps allowed while focus is on");
                r.lines.add("  schedule HH:MM-HH:MM daily focus hours  |  schedule off");
                r.lines.add("  gate [add|rm <app>]  app needs 'i am sure <app>' to open");
                r.lines.add("  i am sure <app>      open a held-back app for 60s");
                r.lines.add("  stats                apps you opened today");
                r.lines.add("  notifs               recent notifications (needs notification access)");
                r.lines.add("  mic                  speak a command");
                r.lines.add("");
                r.lines.add("LOOK");
                r.lines.add("  theme [name]         list / set colour theme (rgb cycles)");
                r.lines.add("  font [name]          list / set font");
                r.lines.add("  bars                 toggle status/nav bars on home");
                r.lines.add("");
                r.lines.add("SYSTEM");
                r.lines.add("  system               device dashboard");
                r.lines.add("  battery | ram | storage | network | wifi | bluetooth");
                r.lines.add("  settings             open Android settings");
                r.lines.add("  autoclear            recents button clears all apps");
                r.lines.add("  clear [apps]         clear screen / close recent apps");
                r.lines.add("");
                r.lines.add("SCRIPTS");
                r.lines.add("  ./focus.sh ./shield.sh ./studio.sh ./recon.sh");
                r.lines.add("  set studio <app>     app that ./studio.sh opens");
                r.lines.add("");
                r.lines.add("SHELL");
                r.lines.add("  alias <n> <cmd>      shortcut, e.g. alias w work add chrome");
                r.lines.add("  unalias <n>  |  alias (list)");
                r.lines.add("  history              commands you typed");
                r.lines.add("  help                 this list");
                r.lines.add("any other text searches apps.");
                break;
            case "apps": {
                List<AppInfo> apps = sorted();
                r.lines.add(apps.size() + " apps");
                StringBuilder sb = new StringBuilder();
                for (AppInfo a : apps) {
                    String name = String.valueOf(a.title).toLowerCase(Locale.ROOT);
                    if (sb.length() + name.length() > 34) {
                        r.lines.add("  " + sb);
                        sb.setLength(0);
                    }
                    sb.append(name).append("  ");
                }
                if (sb.length() > 0) {
                    r.lines.add("  " + sb);
                }
                break;
            }
            case "search": {
                if (arg.isEmpty()) {
                    r.lines.add("usage: search <app name>");
                    break;
                }
                List<AppInfo> hits = match(arg);
                if (hits.isEmpty()) {
                    r.lines.add("no match for '" + arg + "'");
                }
                for (AppInfo a : hits) {
                    r.lines.add("  ./" + String.valueOf(a.title).toLowerCase(Locale.ROOT)
                            .replace(' ', '-'));
                }
                break;
            }
            case "work":
            case "gate": {
                boolean work = cmd.equals("work");
                java.util.Set<String> set = work ? FocusGuard.workApps(mContext)
                        : FocusGuard.gates(mContext);
                String[] w = arg.split("\\s+", 2);
                if (arg.isEmpty() || w[0].equals("list")) {
                    r.lines.add(cmd + ": " + (set.isEmpty() ? "(none)" : ""));
                    for (String p : set) {
                        r.lines.add("  " + labelOf(p));
                    }
                    break;
                }
                boolean add = w[0].equals("add");
                boolean rm = w[0].equals("rm");
                if ((!add && !rm) || w.length < 2) {
                    r.lines.add("usage: " + cmd + " add|rm <app>");
                    break;
                }
                List<AppInfo> hits = match(w[1]);
                if (hits.isEmpty()) {
                    r.lines.add(cmd + ": '" + w[1] + "': app not found");
                    break;
                }
                String pkg = hits.get(0).componentName.getPackageName();
                if (add) {
                    set.add(pkg);
                } else {
                    set.remove(pkg);
                }
                if (work) {
                    FocusGuard.setWorkApps(mContext, set);
                } else {
                    FocusGuard.setGates(mContext, set);
                }
                r.lines.add(cmd + (add ? " + " : " - ") + hits.get(0).title);
                break;
            }
            case "pomo": {
                if (arg.equals("stop") || arg.equals("off")) {
                    FocusGuard.stopTimer(mContext);
                    r.lines.add("pomo: stopped");
                } else if (arg.matches("\\d{1,3}")) {
                    int m = Integer.parseInt(arg);
                    FocusGuard.startTimer(mContext, Math.max(1, m));
                    r.lines.add("pomo: " + Math.max(1, m) + " min started"
                            + (FocusGuard.workApps(mContext).isEmpty()
                            ? " (add apps with 'work add <app>' to hold back others)" : ""));
                } else {
                    long left = FocusGuard.timerRemainingMs(mContext) / 60000;
                    r.lines.add(left > 0 ? "pomo: " + left + " min left" : "usage: pomo <minutes> | pomo stop");
                }
                break;
            }
            case "schedule": {
                if (arg.isEmpty()) {
                    String s = FocusGuard.schedule(mContext);
                    r.lines.add("schedule: " + (s.isEmpty() ? "off" : s));
                } else if (arg.equals("off")) {
                    FocusGuard.setSchedule(mContext, "");
                    r.lines.add("schedule: off");
                } else if (FocusGuard.setSchedule(mContext, arg)) {
                    r.lines.add("schedule: " + arg + " (work apps only in this window)");
                } else {
                    r.lines.add("usage: schedule HH:MM-HH:MM | schedule off");
                }
                break;
            }
            case "alias": {
                String[] w = arg.split("\\s+", 2);
                if (arg.isEmpty()) {
                    java.util.Map<String, String> all = FocusGuard.aliases(mContext);
                    r.lines.add(all.isEmpty() ? "alias: none. usage: alias <name> <command>" : "aliases:");
                    for (java.util.Map.Entry<String, String> e : all.entrySet()) {
                        r.lines.add("  " + e.getKey() + "='" + e.getValue() + "'");
                    }
                } else if (w.length < 2) {
                    r.lines.add("usage: alias <name> <command>");
                } else if (COMMANDS.contains(w[0])) {
                    r.lines.add("alias: '" + w[0] + "' is a built-in command");
                } else {
                    FocusGuard.setAlias(mContext, w[0], w[1]);
                    r.lines.add("alias " + w[0] + "='" + w[1] + "'");
                }
                break;
            }
            case "unalias":
                FocusGuard.setAlias(mContext, arg, null);
                r.lines.add("unalias " + arg);
                break;
            case "mic":
                r.voice = true;
                r.lines.add("listening ...");
                break;
            case "notifs": {
                if (!DownloadWatcher.isEnabled(mContext)) {
                    r.lines.add("notifs: grant notification access (tap ./enable-downloads)");
                    break;
                }
                List<String> n = DownloadWatcher.recent();
                r.lines.add(n.isEmpty() ? "notifs: none" : "notifications:");
                r.lines.addAll(n);
                break;
            }
            case "i": {
                if (!arg.toLowerCase(Locale.ROOT).startsWith("am sure ")) {
                    r.lines.add("i: command not found");
                    break;
                }
                List<AppInfo> hits = match(arg.substring(8).trim());
                if (hits.isEmpty()) {
                    r.lines.add("i am sure: app not found");
                    break;
                }
                FocusGuard.allowOnce(mContext, hits.get(0).componentName.getPackageName());
                mLauncher.accept(hits.get(0));
                r.lines.add("ok. opening " + hits.get(0).title);
                break;
            }
            case "stats": {
                java.util.List<java.util.Map.Entry<String, Integer>> top =
                        FocusGuard.topToday(mContext, 8);
                r.lines.add(top.isEmpty() ? "stats: nothing launched today" : "launches today:");
                for (java.util.Map.Entry<String, Integer> e : top) {
                    int n = Math.min(e.getValue(), 20);
                    r.lines.add("  " + String.format(Locale.US, "%-14s", labelOf(e.getKey()))
                            + " " + "#".repeat(n) + " " + e.getValue());
                }
                break;
            }
            case "uninstall": {
                if (arg.isEmpty()) {
                    r.lines.add("usage: uninstall <app name>");
                    break;
                }
                List<AppInfo> hits = match(arg);
                if (hits.isEmpty()) {
                    r.lines.add("uninstall: '" + arg + "': app not found");
                    break;
                }
                AppInfo a = hits.get(0);
                String pkg = a.componentName.getPackageName();
                if (pkg.equals(mContext.getPackageName())) {
                    r.lines.add("uninstall: refusing to remove the launcher itself");
                    break;
                }
                try {
                    mContext.startActivity(new Intent(Intent.ACTION_DELETE,
                            android.net.Uri.fromParts("package", pkg, null))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    r.lines.add("uninstalling " + a.title + " ... confirm in the system dialog");
                } catch (RuntimeException e) {
                    r.lines.add("uninstall: could not start (" + e.getClass().getSimpleName() + ")");
                }
                break;
            }
            case "open": {
                if (arg.isEmpty()) {
                    r.lines.add("usage: open <app name>");
                    break;
                }
                List<AppInfo> hits = match(arg);
                if (hits.isEmpty()) {
                    r.lines.add("open: '" + arg + "': app not found");
                } else {
                    AppInfo a = hits.get(0);
                    if (FocusGuard.blockReason(mContext,
                            a.componentName.getPackageName()) == null) {
                        r.lines.add("launching " + a.title + " ...");
                    }
                    mLauncher.accept(a);
                }
                break;
            }
            case "settings": {
                try {
                    Intent i = new Intent(Settings.ACTION_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    mContext.startActivity(i);
                    r.lines.add("opening settings ...");
                } catch (RuntimeException e) {
                    r.lines.add("settings: could not open");
                }
                break;
            }
            case "battery":
                r.lines.add(SystemInfo.battery(mContext));
                break;
            case "ram":
                r.lines.add(SystemInfo.ram(mContext));
                break;
            case "storage":
                r.lines.add(SystemInfo.storage());
                break;
            case "network":
                r.lines.add(SystemInfo.network(mContext));
                break;
            case "wifi":
                r.lines.add(SystemInfo.wifi(mContext));
                break;
            case "bluetooth":
                r.lines.add(SystemInfo.bluetooth(mContext));
                break;
            case "system":
                r.lines.addAll(snapshot());
                break;
            case "focus": {
                android.content.SharedPreferences p =
                        com.velqis.launcher.LauncherPrefs.getPrefs(mContext);
                boolean on = !p.getBoolean("pref_hide_home_labels", false);
                p.edit().putBoolean("pref_hide_home_labels", on).apply();
                r.lines.add("focus: " + (on ? "ON  (home labels hidden)" : "OFF (home labels shown)"));
                break;
            }
            case "bars": {
                android.content.SharedPreferences bp =
                        com.velqis.launcher.LauncherPrefs.getPrefs(mContext);
                boolean imm = !bp.getBoolean("pref_terminal_immersive", true);
                bp.edit().putBoolean("pref_terminal_immersive", imm).apply();
                r.lines.add("bars: " + (imm ? "hidden (swipe from edge to peek)" : "shown")
                        + " - applies on next home");
                break;
            }
            case "autoclear": {
                if (isRecentsServiceOn()) {
                    r.lines.add("autoclear: ON. recents button clears all apps and returns home.");
                } else {
                    try {
                        mContext.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                        r.lines.add("autoclear: OFF. enable 'Velqis: clear Recents' in accessibility.");
                    } catch (RuntimeException e) {
                        r.lines.add("autoclear: accessibility settings not available");
                    }
                }
                break;
            }
            case "shield":
                try {
                    mContext.startActivity(new Intent(Settings.ACTION_PRIVACY_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    r.lines.add("shield: opening privacy settings ...");
                } catch (RuntimeException e) {
                    r.lines.add("shield: privacy settings not available on this device");
                }
                break;
            case "studio": {
                String pkg = com.velqis.launcher.LauncherPrefs.getPrefs(mContext)
                        .getString(KEY_STUDIO, null);
                Intent li = pkg == null ? null
                        : mContext.getPackageManager().getLaunchIntentForPackage(pkg);
                if (li == null) {
                    r.lines.add("studio: not configured. use: set studio <app name>");
                } else {
                    r.lines.add("studio: launching " + pkg + " ...");
                    mContext.startActivity(li.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                }
                break;
            }
            case "recon":
                r.lines.add("recon: network overview");
                r.lines.add(SystemInfo.network(mContext));
                r.lines.add(SystemInfo.wifi(mContext));
                r.lines.add(SystemInfo.bluetooth(mContext));
                break;
            case "set": {
                String[] sa = arg.split("\\s+", 2);
                if (sa.length < 2 || !sa[0].equalsIgnoreCase("studio")) {
                    r.lines.add("usage: set studio <app name>");
                    break;
                }
                List<AppInfo> hits = match(sa[1]);
                if (hits.isEmpty()) {
                    r.lines.add("set: '" + sa[1] + "': app not found");
                } else {
                    String pkg = hits.get(0).componentName.getPackageName();
                    com.velqis.launcher.LauncherPrefs.getPrefs(mContext).edit()
                            .putString(KEY_STUDIO, pkg).apply();
                    r.lines.add("studio -> " + hits.get(0).title + " (" + pkg + ")");
                }
                break;
            }
            case "clear":
                if (arg.equalsIgnoreCase("apps")) {
                    r.lines.addAll(clearApps());
                } else {
                    r.clear = true;
                }
                break;
            case "history":
                if (mHistory.size() <= 1) {
                    r.lines.add("(empty)");
                }
                for (int i = 0; i < mHistory.size() - 1; i++) {
                    r.lines.add(String.format(Locale.US, "%4d  %s", i + 1, mHistory.get(i)));
                }
                break;
            case "theme": {
                android.content.SharedPreferences tp =
                        com.velqis.launcher.LauncherPrefs.getPrefs(mContext);
                if (arg.isEmpty()) {
                    r.lines.add("theme: " + TerminalTheme.current(mContext).id
                            + "   font: " + TerminalTheme.fontId(mContext));
                    StringBuilder tb = new StringBuilder("themes:");
                    for (TerminalTheme.Palette p : TerminalTheme.THEMES) {
                        tb.append("  ").append(p.id);
                    }
                    r.lines.add(tb.toString());
                    r.lines.add("usage: theme <name>   (e.g. theme razer)");
                } else if (TerminalTheme.isTheme(arg)) {
                    tp.edit().putString(TerminalTheme.PREF_THEME,
                            TerminalTheme.byId(arg).id).apply();
                    TerminalTheme.refresh();
                    r.lines.add("theme: " + TerminalTheme.byId(arg).id + " applied");
                    r.recreate = true;
                } else {
                    r.lines.add("theme: '" + arg + "' not found. type 'theme' to list");
                }
                break;
            }
            case "font": {
                if (arg.isEmpty()) {
                    StringBuilder fb = new StringBuilder("font: " + TerminalTheme.fontId(mContext)
                            + "   options:");
                    for (String f : TerminalTheme.FONTS) {
                        fb.append("  ").append(f);
                    }
                    r.lines.add(fb.toString());
                } else if (TerminalTheme.isFont(arg)) {
                    com.velqis.launcher.LauncherPrefs.getPrefs(mContext).edit()
                            .putString(TerminalTheme.PREF_FONT, arg.toLowerCase()).apply();
                    r.lines.add("font: " + arg.toLowerCase() + " applied");
                    r.recreate = true;
                } else {
                    r.lines.add("font: '" + arg + "' not found. type 'font' to list");
                }
                break;
            }
            default:
                r.lines.add(cmd + ": command not found");
        }
        return r;
    }

    private boolean isRecentsServiceOn() {
        String enabled = Settings.Secure.getString(mContext.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return enabled != null && enabled.contains(mContext.getPackageName()
                + "/" + RecentsClearService.class.getName());
    }

    /**
     * Asks Android to stop the background processes of every launchable app. This frees memory;
     * the recents cards themselves are owned by the system and cannot be removed by a launcher.
     */
    private List<String> clearApps() {
        List<String> out = new ArrayList<>();
        android.app.ActivityManager am = mContext.getSystemService(android.app.ActivityManager.class);
        if (am == null) {
            out.add("clear apps: unavailable");
            return out;
        }
        Set<String> pkgs = new HashSet<>();
        for (AppInfo a : mApps.get()) {
            if (a.componentName != null) {
                pkgs.add(a.componentName.getPackageName());
            }
        }
        pkgs.remove(mContext.getPackageName());
        try {
            for (String p : pkgs) {
                am.killBackgroundProcesses(p);
            }
            out.add("clear apps: stop requested for " + pkgs.size() + " apps");
            out.add("background processes freed. " + SystemInfo.ram(mContext));
        } catch (SecurityException e) {
            out.add("clear apps: unavailable (permission)");
        }
        return out;
    }

    /** Real-device dashboard lines. */
    public List<String> snapshot() {
        List<String> l = new ArrayList<>();
        l.add("VELQIS · " + SystemInfo.device());
        l.add(SystemInfo.battery(mContext));
        l.add(SystemInfo.ram(mContext));
        l.add(SystemInfo.storage());
        l.add(SystemInfo.network(mContext));
        l.add(SystemInfo.bluetooth(mContext));
        l.add("cpu/process info: unavailable (blocked by Android)");
        return l;
    }

    /** All launchable apps, A-Z. */
    public List<AppInfo> allSorted() {
        return sorted();
    }

    public void launch(AppInfo app) {
        mLauncher.accept(app);
    }

    /** Replaces a user alias in the first word with its command. */
    public String expandAlias(String line) {
        if (line == null) {
            return null;
        }
        String t = line.trim();
        String[] p = t.split("\\s+", 2);
        String a = p.length == 0 ? null : FocusGuard.alias(mContext, p[0]);
        return a == null ? line : (p.length > 1 ? a + " " + p[1] : a);
    }

    private String labelOf(String pkg) {
        for (AppInfo a : mApps.get()) {
            if (a.componentName.getPackageName().equals(pkg)) {
                return String.valueOf(a.title).toLowerCase(Locale.ROOT).replace(' ', '-');
            }
        }
        return pkg;
    }

    private List<AppInfo> sorted() {
        List<AppInfo> apps = new ArrayList<>(mApps.get());
        apps.sort((a, b) -> String.valueOf(a.title).compareToIgnoreCase(String.valueOf(b.title)));
        return apps;
    }

    /** Prefix matches first, then substring matches. */
    private List<AppInfo> match(String query) {
        String q = query.toLowerCase(Locale.ROOT);
        List<AppInfo> prefix = new ArrayList<>();
        List<AppInfo> contains = new ArrayList<>();
        for (AppInfo a : sorted()) {
            String n = String.valueOf(a.title).toLowerCase(Locale.ROOT);
            if (n.startsWith(q)) {
                prefix.add(a);
            } else if (n.contains(q)) {
                contains.add(a);
            }
        }
        prefix.addAll(contains);
        return prefix;
    }
}
