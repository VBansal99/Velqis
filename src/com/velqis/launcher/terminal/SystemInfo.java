package com.velqis.launcher.terminal;

import android.app.ActivityManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;

import java.util.Locale;

/** Reads real device state. Anything Android does not expose is reported as "unavailable". */
public final class SystemInfo {

    private SystemInfo() { }

    public static final String UNAVAILABLE = "unavailable";

    /** Battery percent, or -1 if unknown. */
    public static int batteryPercent(Context c) {
        Intent i = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) {
            return -1;
        }
        int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        return level < 0 || scale <= 0 ? -1 : Math.round(level * 100f / scale);
    }

    /** True while plugged in (charging or full). */
    public static boolean isCharging(Context c) {
        Intent i = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) {
            return false;
        }
        return i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }

    public static String battery(Context c) {
        Intent i = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int pct = batteryPercent(c);
        if (i == null || pct < 0) {
            return "battery: " + UNAVAILABLE;
        }
        int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                || status == BatteryManager.BATTERY_STATUS_FULL;
        int tenthsC = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
        String temp = tenthsC == Integer.MIN_VALUE ? UNAVAILABLE
                : String.format(Locale.US, "%.1f C", tenthsC / 10f);
        return String.format(Locale.US, "battery: %d%%  %s  temp: %s",
                pct, charging ? "charging" : "discharging", temp);
    }

    /** RAM in use, 0-100, or -1. */
    public static int ramUsedPercent(Context c) {
        ActivityManager am = c.getSystemService(ActivityManager.class);
        if (am == null) {
            return -1;
        }
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        return mi.totalMem <= 0 ? -1
                : Math.round((mi.totalMem - mi.availMem) * 100f / mi.totalMem);
    }

    /** Internal storage in use, 0-100, or -1. */
    public static int storageUsedPercent() {
        try {
            StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
            long total = fs.getTotalBytes();
            return total <= 0 ? -1
                    : Math.round((total - fs.getAvailableBytes()) * 100f / total);
        } catch (RuntimeException e) {
            return -1;
        }
    }

    public static String ram(Context c) {
        ActivityManager am = c.getSystemService(ActivityManager.class);
        if (am == null) {
            return "ram: " + UNAVAILABLE;
        }
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        return String.format(Locale.US, "ram: %s free of %s%s",
                gb(mi.availMem), gb(mi.totalMem), mi.lowMemory ? "  (LOW)" : "");
    }

    public static String storage() {
        try {
            StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
            long total = fs.getTotalBytes();
            long free = fs.getAvailableBytes();
            return String.format(Locale.US, "storage: %s used of %s  (%s free)",
                    gb(total - free), gb(total), gb(free));
        } catch (RuntimeException e) {
            return "storage: " + UNAVAILABLE;
        }
    }

    public static String network(Context c) {
        try {
            return networkUnsafe(c);
        } catch (SecurityException e) {
            return "network: " + UNAVAILABLE + " (permission)";
        }
    }

    private static String networkUnsafe(Context c) {
        ConnectivityManager cm = c.getSystemService(ConnectivityManager.class);
        if (cm == null) {
            return "network: " + UNAVAILABLE;
        }
        Network n = cm.getActiveNetwork();
        NetworkCapabilities caps = n == null ? null : cm.getNetworkCapabilities(n);
        if (caps == null) {
            return "network: offline";
        }
        String type = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? "wifi"
                : caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? "cellular"
                : caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ? "ethernet"
                : caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ? "vpn" : "other";
        boolean validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        return "network: " + type + (validated ? " (internet ok)" : " (no internet)");
    }

    /** Short tag for the header: WIFI / 5G-LTE / OFF. */
    public static String networkShort(Context c) {
        String s = network(c);
        if (s.contains("wifi")) {
            return "WIFI";
        } else if (s.contains("cellular")) {
            return "CELL";
        } else if (s.contains("offline")) {
            return "OFF";
        }
        return s.contains(UNAVAILABLE) ? "?" : "NET";
    }

    public static String wifi(Context c) {
        try {
            WifiManager wm = c.getApplicationContext().getSystemService(WifiManager.class);
            if (wm == null) {
                return "wifi: " + UNAVAILABLE;
            }
            return "wifi: " + (wm.isWifiEnabled() ? "enabled" : "disabled")
                    + "  (SSID needs location permission: not requested)";
        } catch (SecurityException e) {
            return "wifi: " + UNAVAILABLE + " (permission)";
        }
    }

    public static String bluetooth(Context c) {
        try {
            BluetoothManager bm = c.getSystemService(BluetoothManager.class);
            BluetoothAdapter a = bm == null ? null : bm.getAdapter();
            if (a == null) {
                return "bluetooth: not supported";
            }
            return "bluetooth: " + (a.isEnabled() ? "enabled" : "disabled");
        } catch (SecurityException e) {
            return "bluetooth: " + UNAVAILABLE + " (permission)";
        }
    }

    public static String device() {
        return Build.MANUFACTURER + " " + Build.MODEL + " · Android " + Build.VERSION.RELEASE
                + " (API " + Build.VERSION.SDK_INT + ")";
    }

    private static String gb(long bytes) {
        return String.format(Locale.US, "%.1fG", bytes / (1024f * 1024f * 1024f));
    }
}
