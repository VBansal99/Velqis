package com.velqis.launcher.views;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.velqis.launcher.Launcher;
import com.velqis.launcher.R;

import java.util.List;

/**
 * Home screen long-press menu as a bottom sheet with a grid of large action tiles, replacing the
 * small stock popup list.
 */
public final class HomeMenuSheet {

    private static final int COLUMNS = 3;

    private HomeMenuSheet() { }

    public static void show(Launcher launcher) {
        final List<OptionsPopupView.OptionItem> items = OptionsPopupView.getOptions(launcher);
        final float d = launcher.getResources().getDisplayMetrics().density;
        final Dialog[] holder = new Dialog[1];

        LinearLayout grid = new LinearLayout(launcher);
        grid.setOrientation(LinearLayout.VERTICAL);

        LinearLayout row = null;
        for (int i = 0; i < items.size(); i++) {
            if (i % COLUMNS == 0) {
                row = new LinearLayout(launcher);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rowLp.topMargin = Math.round((i == 0 ? 0 : 14) * d);
                grid.addView(row, rowLp);
            }
            row.addView(tile(launcher, items.get(i), holder),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        // Pad the last row so tiles keep a consistent width.
        int remainder = items.size() % COLUMNS;
        if (remainder != 0 && row != null) {
            for (int i = remainder; i < COLUMNS; i++) {
                row.addView(new View(launcher),
                        new LinearLayout.LayoutParams(0, 1, 1f));
            }
        }

        holder[0] = new ModernSheet.Builder(launcher)
                .setTitle(R.string.home_menu_title)
                .setView(grid)
                .show();
    }

    private static View tile(Context context, OptionsPopupView.OptionItem item, Dialog[] holder) {
        return tile(context, item.label.toString(), item.icon, v -> {
            if (holder[0] != null) {
                holder[0].dismiss();
            }
            item.clickListener.onLongClick(v);
        });
    }

    /** One action tile: an accent coloured icon on a rounded card with a label underneath. */
    public static View tile(Context context, String labelText,
            android.graphics.drawable.Drawable iconDrawable, View.OnClickListener onClick) {
        final float d = context.getResources().getDisplayMetrics().density;
        LinearLayout tile = new LinearLayout(context);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setPadding(Math.round(4 * d), Math.round(4 * d), Math.round(4 * d),
                Math.round(4 * d));
        tile.setClickable(true);

        FrameLayout iconBox = new FrameLayout(context);
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(context.getColor(R.color.sheet_tile_bg));
        fill.setCornerRadius(22 * d);
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(22 * d);
        iconBox.setBackground(new RippleDrawable(
                ColorStateList.valueOf(context.getColor(R.color.sheet_ripple)), fill, mask));

        ImageView icon = new ImageView(context);
        icon.setImageDrawable(iconDrawable);
        icon.setImageTintList(ColorStateList.valueOf(context.getColor(R.color.sheet_accent)));
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(
                Math.round(28 * d), Math.round(28 * d), Gravity.CENTER);
        iconBox.addView(icon, iconLp);
        tile.addView(iconBox, new LinearLayout.LayoutParams(
                Math.round(64 * d), Math.round(64 * d)));

        TextView label = new TextView(context);
        label.setText(labelText);
        label.setTextSize(12.5f);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        label.setTextColor(context.getColor(R.color.sheet_text_primary));
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelLp.topMargin = Math.round(8 * d);
        tile.addView(label, labelLp);

        tile.setOnClickListener(onClick);
        return tile;
    }
}
