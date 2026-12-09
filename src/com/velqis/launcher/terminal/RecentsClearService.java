package com.velqis.launcher.terminal;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.List;
import java.util.Locale;

/**
 * Optional helper: when the system Recents screen opens, covers it with a terminal-coloured
 * curtain, presses its "Clear all" button and sends the user straight back home. It only reads
 * the Recents window, never other apps.
 */
public class RecentsClearService extends AccessibilityService {

    private static final int POLL_MS = 50;
    private static final int MAX_TRIES = 20;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private View mCurtain;
    private long mLastRun;
    private boolean mBusy;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return;
        }
        CharSequence cls = event.getClassName();
        if (cls == null || !cls.toString().toLowerCase(Locale.ROOT).contains("recents")) {
            return;
        }
        long now = System.currentTimeMillis();
        if (mBusy || now - mLastRun < 1200) {
            return;
        }
        mBusy = true;
        mLastRun = now;
        showCurtain();
        attempt(0);
    }

    private void attempt(int tries) {
        AccessibilityNodeInfo target = findClearAll();
        if (target != null || tries >= MAX_TRIES) {
            if (target != null) {
                AccessibilityNodeInfo n = target;
                while (n != null && !n.isClickable()) {
                    n = n.getParent();
                }
                if (n != null) {
                    n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                }
            }
            mHandler.postDelayed(() -> performGlobalAction(GLOBAL_ACTION_HOME), 120);
            mHandler.postDelayed(this::finish, 600);
            return;
        }
        mHandler.postDelayed(() -> attempt(tries + 1), POLL_MS);
    }

    private AccessibilityNodeInfo findClearAll() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) {
            return null;
        }
        List<AccessibilityNodeInfo> byId = root.findAccessibilityNodeInfosByViewId(
                "com.miui.home:id/clearAnimView");
        if (byId != null && !byId.isEmpty()) {
            return byId.get(0);
        }
        List<AccessibilityNodeInfo> byText = root.findAccessibilityNodeInfosByText("Clear all");
        if (byText != null && !byText.isEmpty()) {
            return byText.get(0);
        }
        return findByDescription(root);
    }

    private static AccessibilityNodeInfo findByDescription(AccessibilityNodeInfo node) {
        if (node == null) {
            return null;
        }
        CharSequence d = node.getContentDescription();
        if (d != null && d.toString().toLowerCase(Locale.ROOT).contains("clear all")) {
            return node;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo r = findByDescription(node.getChild(i));
            if (r != null) {
                return r;
            }
        }
        return null;
    }

    private void showCurtain() {
        try {
            WindowManager wm = getSystemService(WindowManager.class);
            View v = new View(this);
            v.setBackgroundColor(Color.parseColor("#070B09"));
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.OPAQUE);
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            wm.addView(v, lp);
            mCurtain = v;
        } catch (RuntimeException e) {
            mCurtain = null;
        }
    }

    private void finish() {
        if (mCurtain != null) {
            try {
                getSystemService(WindowManager.class).removeView(mCurtain);
            } catch (RuntimeException ignored) { }
            mCurtain = null;
        }
        mBusy = false;
    }

    @Override
    public void onInterrupt() {
        finish();
    }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        finish();
        return super.onUnbind(intent);
    }
}
