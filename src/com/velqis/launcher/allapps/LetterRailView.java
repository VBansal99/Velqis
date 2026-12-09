package com.velqis.launcher.allapps;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

import com.velqis.launcher.R;

import java.util.function.BooleanSupplier;

/**
 * A thin A-Z rail on the right edge of the app drawer. Sliding a finger along it jumps the list to
 * that letter and shows a large magnified bubble beside the finger.
 */
public final class LetterRailView extends View {

    /** Called when the user moves to a letter. */
    public interface Listener {
        void onLetter(char letter);
    }

    private static final String LETTERS = "#ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final Paint mLetterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBubbleText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float mDensity;
    private final float mRailWidth;
    private final float mPad;

    private BooleanSupplier mHidden = () -> false;
    private Listener mListener;
    private boolean[] mAvailable = new boolean[LETTERS.length()];
    private java.util.function.Supplier<boolean[]> mAvailableProvider;
    private int mActive = -1;
    private float mTouchY;

    public LetterRailView(Context context) {
        super(context);
        mDensity = context.getResources().getDisplayMetrics().density;
        mRailWidth = 30 * mDensity;
        mPad = 6 * mDensity;
        mLetterPaint.setTextAlign(Paint.Align.CENTER);
        mLetterPaint.setTextSize(10.5f * mDensity);
        mLetterPaint.setTypeface(com.velqis.launcher.terminal.TerminalTheme.font(context));
        mBubblePaint.setStyle(Paint.Style.STROKE);
        mBubblePaint.setStrokeWidth(1.5f * mDensity);
        mBubblePaint.setColor(com.velqis.launcher.terminal.TerminalTheme.warn(context));
        mBubbleText.setTextAlign(Paint.Align.CENTER);
        mBubbleText.setTextSize(34 * mDensity);
        mBubbleText.setColor(com.velqis.launcher.terminal.TerminalTheme.warn(context));
        mBubbleText.setTypeface(com.velqis.launcher.terminal.TerminalTheme.font(context, true));
    }

    public void setHiddenSupplier(BooleanSupplier hidden) {
        mHidden = hidden;
    }

    public void setListener(Listener listener) {
        mListener = listener;
    }

    /** Supplies the letters that have at least one app; the others are drawn dimmed. */
    public void setAvailableProvider(java.util.function.Supplier<boolean[]> provider) {
        mAvailableProvider = provider;
    }

    public static int indexOf(char letter) {
        int i = LETTERS.indexOf(Character.toUpperCase(letter));
        return i < 0 ? 0 : i;
    }

    public static int count() {
        return LETTERS.length();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mHidden.getAsBoolean()) {
            return;
        }
        if (mAvailableProvider != null) {
            mAvailable = mAvailableProvider.get();
        }
        final float railLeft = getWidth() - mRailWidth;
        final float step = (getHeight() - 2 * mPad) / LETTERS.length();
        final int primary = com.velqis.launcher.terminal.TerminalTheme.accent(getContext());
        final int accent = com.velqis.launcher.terminal.TerminalTheme.warn(getContext());
        for (int i = 0; i < LETTERS.length(); i++) {
            final float cy = mPad + step * (i + 0.5f);
            final boolean available = i < mAvailable.length && mAvailable[i];
            mLetterPaint.setColor(i == mActive ? accent : primary);
            mLetterPaint.setAlpha(i == mActive ? 255 : (available ? 190 : 70));
            // Letters near the finger bulge outward like a magnifier lens.
            float dx = 0;
            float scale = 1f;
            if (mActive >= 0) {
                float distance = Math.abs(i - mActive);
                dx = distance == 0 ? -4 * mDensity : 0;
            }
            canvas.save();
            canvas.translate(railLeft + mRailWidth / 2f + dx, cy);
            canvas.scale(scale, scale);
            canvas.drawText(String.valueOf(LETTERS.charAt(i)), 0,
                    mLetterPaint.getTextSize() * 0.36f, mLetterPaint);
            canvas.restore();
        }
        if (mActive >= 0) {
            final float r = 30 * mDensity;
            final float cx = railLeft - 56 * mDensity;
            final float cy = Math.max(r, Math.min(getHeight() - r, mTouchY));
            canvas.drawRoundRect(cx - r, cy - r, cx + r, cy + r, 8 * mDensity, 8 * mDensity,
                    mBubblePaint);
            canvas.drawText(String.valueOf(LETTERS.charAt(mActive)), cx,
                    cy + mBubbleText.getTextSize() * 0.36f, mBubbleText);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (mHidden.getAsBoolean()) {
            return false;
        }
        final boolean onRail = event.getX() >= getWidth() - mRailWidth;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (!onRail) {
                    return false;
                }
                getParent().requestDisallowInterceptTouchEvent(true);
                update(event.getY());
                return true;
            case MotionEvent.ACTION_MOVE:
                update(event.getY());
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                mActive = -1;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private void update(float y) {
        mTouchY = y;
        final float step = (getHeight() - 2 * mPad) / LETTERS.length();
        int index = (int) ((y - mPad) / step);
        index = Math.max(0, Math.min(LETTERS.length() - 1, index));
        if (index != mActive) {
            mActive = index;
            performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
            if (mListener != null) {
                mListener.onLetter(LETTERS.charAt(index));
            }
        }
        invalidate();
    }
}
