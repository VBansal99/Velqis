package com.velqis.launcher.gestures;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

import com.velqis.launcher.R;

/**
 * Device admin that only holds the "force lock" policy, so a double tap on the home screen can
 * turn the screen off. It cannot wipe, track or read anything on the device.
 */
public class LockScreenAdmin extends DeviceAdminReceiver {

    public static final String KEY_DOUBLE_TAP_LOCK = "pref_double_tap_lock";

    /** Locks the screen, or asks the user to grant the admin permission the first time. */
    public static void lockOrRequest(Context context) {
        DevicePolicyManager dpm = context.getSystemService(DevicePolicyManager.class);
        ComponentName admin = new ComponentName(context, LockScreenAdmin.class);
        if (dpm != null && dpm.isAdminActive(admin)) {
            dpm.lockNow();
            return;
        }
        Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        context.getString(R.string.double_tap_lock_admin_explanation));
        // Must be started from an Activity context: Settings refuses ADD_DEVICE_ADMIN as a new task.
        context.startActivity(intent);
    }
}
