package com.velqis.launcher.views;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.StringRes;

import com.velqis.launcher.R;

/**
 * Modern replacement for {@link android.app.AlertDialog}: a rounded bottom sheet with a drag
 * handle, a blurred wallpaper behind it, and pill shaped buttons. The builder mirrors the
 * AlertDialog.Builder methods that the launcher uses, so existing dialogs can be switched over
 * by changing the class name.
 */
public final class ModernSheet {

    private ModernSheet() { }

    public static final class Builder {
        private final Context mContext;
        private CharSequence mTitle;
        private CharSequence mMessage;
        private View mContent;
        private CharSequence mPositive;
        private CharSequence mNegative;
        private CharSequence mNeutral;
        private DialogInterface.OnClickListener mPositiveListener;
        private DialogInterface.OnClickListener mNegativeListener;
        private DialogInterface.OnClickListener mNeutralListener;

        public Builder(Context context) {
            mContext = context;
        }

        public Builder setTitle(@StringRes int title) {
            mTitle = mContext.getString(title);
            return this;
        }

        public Builder setTitle(CharSequence title) {
            mTitle = title;
            return this;
        }

        public Builder setMessage(@StringRes int message) {
            mMessage = mContext.getString(message);
            return this;
        }

        public Builder setMessage(CharSequence message) {
            mMessage = message;
            return this;
        }

        public Builder setView(View content) {
            mContent = content;
            return this;
        }

        public Builder setPositiveButton(@StringRes int label,
                DialogInterface.OnClickListener listener) {
            mPositive = mContext.getString(label);
            mPositiveListener = listener;
            return this;
        }

        public Builder setNegativeButton(@StringRes int label,
                DialogInterface.OnClickListener listener) {
            mNegative = mContext.getString(label);
            mNegativeListener = listener;
            return this;
        }

        public Builder setNeutralButton(@StringRes int label,
                DialogInterface.OnClickListener listener) {
            mNeutral = mContext.getString(label);
            mNeutralListener = listener;
            return this;
        }

        public Dialog create() {
            final Dialog dialog = new Dialog(mContext, R.style.ModernSheetDialog);
            final float d = mContext.getResources().getDisplayMetrics().density;

            LinearLayout root = new LinearLayout(mContext);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(dp(d, 22), dp(d, 10), dp(d, 22), dp(d, 26));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(mContext.getColor(R.color.sheet_bg));
            float r = dp(d, 28);
            bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
            root.setBackground(bg);

            View handle = new View(mContext);
            GradientDrawable handleBg = new GradientDrawable();
            handleBg.setColor(mContext.getColor(R.color.sheet_handle));
            handleBg.setCornerRadius(dp(d, 2));
            handle.setBackground(handleBg);
            LinearLayout.LayoutParams handleLp =
                    new LinearLayout.LayoutParams(dp(d, 36), dp(d, 4));
            handleLp.gravity = Gravity.CENTER_HORIZONTAL;
            handleLp.bottomMargin = dp(d, 18);
            root.addView(handle, handleLp);

            if (mTitle != null) {
                TextView title = text(mTitle, 21, R.color.sheet_text_primary, true);
                root.addView(title, wrap());
            }
            if (mMessage != null) {
                TextView message = text(mMessage, 15, R.color.sheet_text_secondary, false);
                LinearLayout.LayoutParams lp = wrap();
                lp.topMargin = dp(d, 8);
                root.addView(message, lp);
            }
            if (mContent != null) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = dp(d, 16);
                root.addView(mContent, lp);
            }

            if (mPositive != null || mNegative != null || mNeutral != null) {
                LinearLayout buttons = new LinearLayout(mContext);
                buttons.setOrientation(LinearLayout.HORIZONTAL);
                buttons.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
                if (mNeutral != null) {
                    buttons.addView(textButton(dialog, mNeutral, mNeutralListener,
                            DialogInterface.BUTTON_NEUTRAL));
                }
                if (mNegative != null) {
                    buttons.addView(textButton(dialog, mNegative, mNegativeListener,
                            DialogInterface.BUTTON_NEGATIVE));
                }
                if (mPositive != null) {
                    buttons.addView(pillButton(dialog, mPositive, mPositiveListener));
                }
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = dp(d, 22);
                root.addView(buttons, lp);
            }

            final int basePadBottom = root.getPaddingBottom();
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets bars = insets.getInsets(
                        android.view.WindowInsets.Type.navigationBars());
                v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(),
                        basePadBottom + bars.bottom);
                return insets;
            });
            dialog.setContentView(root);
            configureWindow(dialog);
            return dialog;
        }

        public Dialog show() {
            Dialog dialog = create();
            dialog.show();
            return dialog;
        }

        private void configureWindow(Dialog dialog) {
            Window window = dialog.getWindow();
            if (window == null) {
                return;
            }
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.BOTTOM);
            // Draw behind the navigation keys; the sheet pads its own content by their height.
            window.setDecorFitsSystemWindows(false);
            window.setNavigationBarColor(Color.TRANSPARENT);
            window.setNavigationBarContrastEnforced(false);
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setWindowAnimations(R.style.ModernSheetAnimation);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND
                    | WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.dimAmount = 0.35f;
            lp.setBlurBehindRadius(Math.round(
                    22 * mContext.getResources().getDisplayMetrics().density));
            window.setAttributes(lp);
        }

        private TextView text(CharSequence value, float sizeSp, int colorRes, boolean bold) {
            TextView t = new TextView(mContext);
            t.setText(value);
            t.setTextSize(sizeSp);
            t.setTextColor(mContext.getColor(colorRes));
            t.setFontFeatureSettings(null);
            if (bold) {
                t.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                        android.graphics.Typeface.NORMAL));
            }
            return t;
        }

        private TextView textButton(Dialog dialog, CharSequence label,
                DialogInterface.OnClickListener listener, int which) {
            final float d = mContext.getResources().getDisplayMetrics().density;
            TextView b = text(label, 15, R.color.sheet_accent, true);
            b.setPadding(dp(d, 16), dp(d, 11), dp(d, 16), dp(d, 11));
            b.setBackground(ripple(Color.TRANSPARENT, dp(d, 22)));
            b.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onClick(dialog, which);
                }
                dialog.dismiss();
            });
            return b;
        }

        private TextView pillButton(Dialog dialog, CharSequence label,
                DialogInterface.OnClickListener listener) {
            final float d = mContext.getResources().getDisplayMetrics().density;
            TextView b = text(label, 15, R.color.sheet_on_accent, true);
            b.setGravity(Gravity.CENTER);
            b.setPadding(dp(d, 24), dp(d, 11), dp(d, 24), dp(d, 11));
            b.setBackground(ripple(mContext.getColor(R.color.sheet_accent), dp(d, 24)));
            b.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onClick(dialog, DialogInterface.BUTTON_POSITIVE);
                }
                dialog.dismiss();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = dp(d, 8);
            b.setLayoutParams(lp);
            return b;
        }

        private RippleDrawable ripple(int fill, float radius) {
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(fill);
            shape.setCornerRadius(radius);
            GradientDrawable mask = new GradientDrawable();
            mask.setColor(Color.WHITE);
            mask.setCornerRadius(radius);
            return new RippleDrawable(
                    ColorStateList.valueOf(mContext.getColor(R.color.sheet_ripple)), shape, mask);
        }

        private LinearLayout.LayoutParams wrap() {
            return new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        private static int dp(float density, int value) {
            return Math.round(value * density);
        }
    }
}
