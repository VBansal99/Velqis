package com.velqis.launcher.touch;

import static com.velqis.launcher.LauncherState.ALL_APPS;
import static com.velqis.launcher.LauncherState.NORMAL;

import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import com.velqis.launcher.Launcher;
import com.velqis.launcher.anim.AnimationSuccessListener;
import com.velqis.launcher.model.HomeOnlyMode;
import com.velqis.launcher.util.TouchController;

/**
 * Home-only mode: a vertical swipe down anywhere on the home screen (even over icons) opens the
 * search overlay and shows the keyboard.
 */
public class SwipeDownSearchController implements TouchController {

    private final Launcher mLauncher;
    private final float mSlop;
    private float mDownX;
    private float mDownY;
    private boolean mTracking;

    public SwipeDownSearchController(Launcher launcher) {
        mLauncher = launcher;
        mSlop = ViewConfiguration.get(launcher).getScaledTouchSlop();
    }

    @Override
    public boolean onControllerInterceptTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mDownX = ev.getX();
                mDownY = ev.getY();
                mTracking = HomeOnlyMode.isEnabled(mLauncher) && mLauncher.isInState(NORMAL)
                        && com.velqis.launcher.AbstractFloatingView.getTopOpenView(mLauncher) == null
                        && !mLauncher.getDragController().isDragging();
                return false;
            case MotionEvent.ACTION_MOVE:
                if (!mTracking) {
                    return false;
                }
                float dy = ev.getY() - mDownY;
                float dx = Math.abs(ev.getX() - mDownX);
                if (dy > 3 * mSlop && dy > 2 * dx) {
                    mTracking = false;
                    openSearch();
                    return true;
                }
                if (dx > 2 * mSlop || dy < -2 * mSlop) {
                    mTracking = false;
                }
                return false;
            default:
                mTracking = false;
                return false;
        }
    }

    @Override
    public boolean onControllerTouchEvent(MotionEvent ev) {
        return true;
    }

    private void openSearch() {
        mLauncher.getStateManager().goToState(ALL_APPS, true, new AnimationSuccessListener() {
            @Override
            public void onAnimationSuccess(android.animation.Animator animator) {
                EditText search = mLauncher.getAppsView().getSearchUiManager().getEditText();
                if (search != null) {
                    search.requestFocus();
                    InputMethodManager imm = mLauncher.getSystemService(InputMethodManager.class);
                    if (imm != null) {
                        imm.showSoftInput(search, 0);
                    }
                }
            }
        });
    }
}
