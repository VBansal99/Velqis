package com.velqis.launcher.allapps;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import com.velqis.launcher.model.data.AppInfo;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Best-effort grouping of apps into a handful of everyday categories, for the optional
 * "Group apps by category" drawer layout. Uses the app's own declared category when it has one,
 * and falls back to well known keywords in the app name / package name.
 */
public final class AppCategorizer {

    public static final String[] CATEGORIES = {
            "Social", "Finance", "Travel", "Shopping", "Media", "Games", "Productivity",
            "Utilities", "Other"};

    private static final String[][] KEYWORDS = {
            // Social
            {"whatsapp", "instagram", "facebook", "telegram", "snapchat", "linkedin", "twitter",
                    "reddit", "discord", "signal", "threads", "messenger", "sharechat", "bitchat"},
            // Finance
            {"pay", "bank", "upi", "wallet", "groww", "zerodha", "kite", "hdfc", "hsbc", "sbi",
                    "icici", "axis", "paytm", "phonepe", "gpay", "bhim", "cred", "insur", "invest",
                    "mutual", "stock", "loan", "finance", "money", "splitwise", "ownly", "tax"},
            // Travel
            {"redbus", "irctc", "makemytrip", "ola", "uber", "rapido", "indrive", "taxi", "metro",
                    "maps", "flight", "train", "confirmtkt", "goibibo", "cleartrip", "ixigo", "bus",
                    "travel", "hotel", "oyo", "navigation"},
            // Shopping & food
            {"amazon", "flipkart", "myntra", "ajio", "meesho", "blinkit", "zepto", "swiggy",
                    "zomato", "bigbasket", "nykaa", "shop", "mart", "deal"},
            // Media
            {"music", "spotify", "youtube", "netflix", "hotstar", "video", "photos", "gallery",
                    "camera", "player", "podcast", "radio", "recorder", "audio"},
            // Games
            {"game", "minecraft", "ludo", "pubg", "bgmi", "clash"},
            // Productivity & AI
            {"docs", "drive", "notes", "keep", "calendar", "mail", "gmail", "notion", "slack",
                    "claude", "chatgpt", "gemini", "copilot", "github", "office", "sheets",
                    "slides", "meet", "zoom", "outlier", "job", "linkedin"},
            // Utilities
            {"calculator", "clock", "compass", "file", "download", "setting", "contacts", "phone",
                    "security", "vpn", "browser", "chrome", "brave", "test", "scanner", "weather",
                    "translate", "store", "lens"},
    };

    private static final Map<String, Integer> sCache = new HashMap<>();

    private AppCategorizer() { }

    /** Returns an index into {@link #CATEGORIES}. */
    public static int categoryOf(Context context, AppInfo app) {
        final String pkg = app.componentName.getPackageName();
        Integer cached = sCache.get(pkg);
        if (cached != null) {
            return cached;
        }
        int result = compute(context, app, pkg);
        sCache.put(pkg, result);
        return result;
    }

    private static int compute(Context context, AppInfo app, String pkg) {
        final String haystack = ((app.title == null ? "" : app.title.toString()) + " " + pkg)
                .toLowerCase(Locale.ROOT);
        // Games first: a game's name rarely collides with the other keyword lists.
        if (declaredCategory(context, pkg) == ApplicationInfo.CATEGORY_GAME) {
            return 5;
        }
        for (int i = 0; i < KEYWORDS.length; i++) {
            for (String keyword : KEYWORDS[i]) {
                if (haystack.contains(keyword)) {
                    return i;
                }
            }
        }
        switch (declaredCategory(context, pkg)) {
            case ApplicationInfo.CATEGORY_SOCIAL:
                return 0;
            case ApplicationInfo.CATEGORY_MAPS:
                return 2;
            case ApplicationInfo.CATEGORY_AUDIO:
            case ApplicationInfo.CATEGORY_VIDEO:
            case ApplicationInfo.CATEGORY_IMAGE:
                return 4;
            case ApplicationInfo.CATEGORY_PRODUCTIVITY:
            case ApplicationInfo.CATEGORY_NEWS:
                return 6;
            default:
                return CATEGORIES.length - 1;
        }
    }

    private static int declaredCategory(Context context, String pkg) {
        try {
            return context.getPackageManager().getApplicationInfo(pkg, 0).category;
        } catch (PackageManager.NameNotFoundException e) {
            return ApplicationInfo.CATEGORY_UNDEFINED;
        }
    }
}
