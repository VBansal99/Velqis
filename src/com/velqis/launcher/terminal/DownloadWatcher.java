package com.velqis.launcher.terminal;

import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Reads progress notifications (Chrome, Play Store, download managers ...) so the terminal can
 * show running downloads. Needs the user to grant notification access once in Settings.
 */
public final class DownloadWatcher {

    private DownloadWatcher() { }

    /** One running download. */
    public static final class Item {
        public final String app;
        public final String title;
        public final int percent;

        Item(String app, String title, int percent) {
            this.app = app;
            this.title = title;
            this.percent = percent;
        }
    }

    private static volatile List<Item> sActive = Collections.emptyList();
    private static volatile Runnable sListener;
    private static final java.util.ArrayDeque<String> sRecent = new java.util.ArrayDeque<>();

    /** Last few notifications as "[hh:mm] app: title text", newest first. Memory only. */
    public static synchronized List<String> recent() {
        return new ArrayList<>(sRecent);
    }

    private static synchronized void remember(String line) {
        if (!sRecent.isEmpty() && sRecent.peekFirst().substring(8).equals(line.substring(8))) {
            return;
        }
        sRecent.addFirst(line);
        while (sRecent.size() > 6) {
            sRecent.removeLast();
        }
    }
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static List<Item> active() {
        return sActive;
    }

    /** Called on the main thread whenever the list of running downloads changes. */
    public static void setListener(Runnable r) {
        sListener = r;
    }

    public static boolean isEnabled(Context c) {
        String flat = Settings.Secure.getString(c.getContentResolver(),
                "enabled_notification_listeners");
        return flat != null && flat.contains(c.getPackageName()
                + "/com.velqis.launcher.notification.NotificationListener");
    }

    public static void openAccessSettings(Context c) {
        c.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    /** Called by the launcher's own NotificationListener service. */
    public static void onListenerConnected(NotificationListenerService svc) {
        refresh(svc);
    }

    public static void onNotificationPosted(NotificationListenerService svc,
            StatusBarNotification sbn) {
        Notification n = sbn.getNotification();
        Bundle e = n.extras;
        boolean quiet = (n.flags & (Notification.FLAG_ONGOING_EVENT
                | Notification.FLAG_GROUP_SUMMARY)) != 0
                || e.getInt(Notification.EXTRA_PROGRESS_MAX, 0) > 0;
        CharSequence title = e.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence text = e.getCharSequence(Notification.EXTRA_TEXT);
        if (!quiet && title != null && !sbn.getPackageName().equals(svc.getPackageName())) {
            String app;
            try {
                PackageManager pm = svc.getPackageManager();
                app = String.valueOf(pm.getApplicationLabel(
                        pm.getApplicationInfo(sbn.getPackageName(), 0)));
            } catch (PackageManager.NameNotFoundException ex) {
                app = sbn.getPackageName();
            }
            String body = title + (text == null ? "" : ": " + text);
            if (body.length() > 60) {
                body = body.substring(0, 59) + "\u2026";
            }
            remember(new java.text.SimpleDateFormat("[HH:mm] ", java.util.Locale.US)
                    .format(new java.util.Date()) + app.toLowerCase().replace(' ', '-')
                    + ": " + body);
        }
        refresh(svc);
    }

    public static void onNotificationRemoved(NotificationListenerService svc) {
        refresh(svc);
    }

    private static void refresh(NotificationListenerService svc) {
        List<Item> found = new ArrayList<>();
        try {
            StatusBarNotification[] all = svc.getActiveNotifications();
            PackageManager pm = svc.getPackageManager();
            if (all != null) {
                for (StatusBarNotification sbn : all) {
                    Bundle e = sbn.getNotification().extras;
                    int max = e.getInt(Notification.EXTRA_PROGRESS_MAX, 0);
                    if (max <= 0 || e.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)) {
                        continue;
                    }
                    int pct = Math.min(100, Math.max(0,
                            Math.round(100f * e.getInt(Notification.EXTRA_PROGRESS, 0) / max)));
                    CharSequence title = e.getCharSequence(Notification.EXTRA_TITLE);
                    String app;
                    try {
                        app = String.valueOf(pm.getApplicationLabel(
                                pm.getApplicationInfo(sbn.getPackageName(), 0)));
                    } catch (PackageManager.NameNotFoundException ex) {
                        app = sbn.getPackageName();
                    }
                    found.add(new Item(app.toLowerCase().replace(' ', '-'),
                            title == null ? "" : title.toString(), pct));
                }
            }
        } catch (RuntimeException ignored) {
            // The system may refuse while the listener is (dis)connecting.
        }
        sActive = found;
        Runnable l = sListener;
        if (l != null) {
            MAIN.post(l);
        }
    }
}
