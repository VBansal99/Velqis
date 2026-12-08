package com.velqis.launcher.views;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.velqis.launcher.R;
import com.velqis.launcher.model.HomeIconArranger;

/** "Arrange icons" bottom sheet: pick how the home screen icons should be ordered. */
public final class ArrangeSheet {

    private ArrangeSheet() { }

    public static void show(Context context) {
        final float d = context.getResources().getDisplayMetrics().density;
        final int[] titles = {
                R.string.arrange_alphabetical,
                R.string.arrange_most_used,
                R.string.arrange_fill_gaps};
        final int[] subtitles = {
                R.string.arrange_alphabetical_desc,
                R.string.arrange_most_used_desc,
                R.string.arrange_fill_gaps_desc};

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        final Dialog[] holder = new Dialog[1];

        for (int i = 0; i < titles.length; i++) {
            final int mode = i;
            LinearLayout option = new LinearLayout(context);
            option.setOrientation(LinearLayout.VERTICAL);
            option.setPadding(Math.round(16 * d), Math.round(13 * d), Math.round(16 * d),
                    Math.round(13 * d));
            GradientDrawable fill = new GradientDrawable();
            fill.setColor(context.getColor(R.color.sheet_tile_bg));
            fill.setCornerRadius(18 * d);
            GradientDrawable mask = new GradientDrawable();
            mask.setColor(Color.WHITE);
            mask.setCornerRadius(18 * d);
            option.setBackground(new RippleDrawable(
                    ColorStateList.valueOf(context.getColor(R.color.sheet_ripple)), fill, mask));
            option.setClickable(true);

            TextView title = new TextView(context);
            title.setText(titles[i]);
            title.setTextSize(16);
            title.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                    android.graphics.Typeface.NORMAL));
            title.setTextColor(context.getColor(R.color.sheet_text_primary));
            option.addView(title);

            TextView subtitle = new TextView(context);
            subtitle.setText(subtitles[i]);
            subtitle.setTextSize(13);
            subtitle.setTextColor(context.getColor(R.color.sheet_text_secondary));
            option.addView(subtitle);

            option.setOnClickListener(v -> {
                if (holder[0] != null) {
                    holder[0].dismiss();
                }
                HomeIconArranger.arrange(context, mode);
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Math.round(8 * d);
            content.addView(option, lp);
        }

        holder[0] = new ModernSheet.Builder(context)
                .setTitle(R.string.arrange_icons_title)
                .setView(content)
                .show();
    }
}
