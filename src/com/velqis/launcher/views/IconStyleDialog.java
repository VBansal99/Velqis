package com.velqis.launcher.views;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import com.velqis.launcher.BubbleTextView;
import com.velqis.launcher.LauncherPrefs;
import com.velqis.launcher.R;
import com.velqis.launcher.graphics.IconShapeOverride;

/**
 * "Icon style" bottom sheet: pick an icon shape from live previews, add an optional border
 * (thin line or neon glow) and toggle home screen labels.
 */
public final class IconStyleDialog {

    private IconStyleDialog() { }

    private static final int COLUMNS = 4;

    private static final String[] SHAPE_KEYS = {
            IconShapeOverride.SHAPE_SYSTEM,
            IconShapeOverride.SHAPE_SQUIRCLE,
            IconShapeOverride.SHAPE_CIRCLE,
            IconShapeOverride.SHAPE_ROUNDED_SQUARE,
            IconShapeOverride.SHAPE_SQUARISH,
            IconShapeOverride.SHAPE_SQUARE,
            IconShapeOverride.SHAPE_HEXAGON,
            IconShapeOverride.SHAPE_OCTAGON,
            IconShapeOverride.SHAPE_PENTAGON,
            IconShapeOverride.SHAPE_DIAMOND,
            IconShapeOverride.SHAPE_SHIELD,
            IconShapeOverride.SHAPE_CHAMFER,
            IconShapeOverride.SHAPE_ARCH,
            IconShapeOverride.SHAPE_LEAF,
    };

    private static final int[] SHAPE_LABELS = {
            R.string.icon_shape_system,
            R.string.icon_shape_squircle,
            R.string.icon_shape_circle,
            R.string.icon_shape_rounded_square,
            R.string.icon_shape_squarish,
            R.string.icon_shape_square,
            R.string.icon_shape_hexagon,
            R.string.icon_shape_octagon,
            R.string.icon_shape_pentagon,
            R.string.icon_shape_diamond,
            R.string.icon_shape_shield,
            R.string.icon_shape_chamfer,
            R.string.icon_shape_arch,
            R.string.icon_shape_leaf,
    };

    private static final String[] BORDER_KEYS = {
            IconShapeOverride.BORDER_NONE,
            IconShapeOverride.BORDER_THIN,
            IconShapeOverride.BORDER_NEON,
    };

    private static final int[] BORDER_LABELS = {
            R.string.icon_border_none,
            R.string.icon_border_thin,
            R.string.icon_border_neon,
    };

    /** Human readable name of a stored shape key. */
    public static String shapeLabel(Context context, String key) {
        for (int i = 0; i < SHAPE_KEYS.length; i++) {
            if (SHAPE_KEYS[i].equals(key)) {
                return context.getString(SHAPE_LABELS[i]);
            }
        }
        return key;
    }

    public static void show(Context context) {
        final SharedPreferences prefs = LauncherPrefs.getPrefs(context);
        final String[] selectedShape = {prefs.getString(
                IconShapeOverride.KEY_ICON_SHAPE, IconShapeOverride.SHAPE_SYSTEM)};
        final String[] selectedBorder = {prefs.getString(
                IconShapeOverride.KEY_ICON_BORDER, IconShapeOverride.BORDER_NONE)};
        final boolean hideLabels = prefs.getBoolean(BubbleTextView.KEY_HIDE_HOME_LABELS, false);
        final float d = context.getResources().getDisplayMetrics().density;

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);

        content.addView(sectionHeader(context, R.string.icon_shape_title));

        // Shape grid
        final ShapeTile[] tiles = new ShapeTile[SHAPE_KEYS.length];
        LinearLayout grid = new LinearLayout(context);
        grid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = null;
        for (int i = 0; i < SHAPE_KEYS.length; i++) {
            if (i % COLUMNS == 0) {
                row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rowLp.topMargin = Math.round((i == 0 ? 0 : 12) * d);
                grid.addView(row, rowLp);
            }
            final String key = SHAPE_KEYS[i];
            LinearLayout cell = new LinearLayout(context);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);

            ShapeTile tile = new ShapeTile(context, key, selectedBorder);
            tile.setSelectedShape(key.equals(selectedShape[0]));
            tiles[i] = tile;
            tile.setOnClickListener(v -> {
                selectedShape[0] = key;
                for (ShapeTile t : tiles) {
                    t.setSelectedShape(t.mKey.equals(key));
                }
            });
            cell.addView(tile, new LinearLayout.LayoutParams(Math.round(60 * d),
                    Math.round(60 * d)));

            TextView label = new TextView(context);
            label.setText(SHAPE_LABELS[i]);
            label.setTextSize(11.5f);
            label.setGravity(Gravity.CENTER);
            label.setMaxLines(2);
            label.setTextColor(context.getColor(R.color.sheet_text_secondary));
            LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            labelLp.topMargin = Math.round(5 * d);
            cell.addView(label, labelLp);

            row.addView(cell, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        // Keep the last row's tiles the same width.
        int remainder = SHAPE_KEYS.length % COLUMNS;
        if (remainder != 0 && row != null) {
            for (int i = remainder; i < COLUMNS; i++) {
                row.addView(new View(context), new LinearLayout.LayoutParams(0, 1, 1f));
            }
        }
        LinearLayout.LayoutParams gridLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gridLp.topMargin = Math.round(10 * d);
        content.addView(grid, gridLp);

        // Border chips
        TextView borderHeader = sectionHeader(context, R.string.icon_border_title);
        LinearLayout.LayoutParams borderHeaderLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        borderHeaderLp.topMargin = Math.round(20 * d);
        content.addView(borderHeader, borderHeaderLp);

        LinearLayout chips = new LinearLayout(context);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        final TextView[] chipViews = new TextView[BORDER_KEYS.length];
        for (int i = 0; i < BORDER_KEYS.length; i++) {
            final String key = BORDER_KEYS[i];
            TextView chip = new TextView(context);
            chip.setText(BORDER_LABELS[i]);
            chip.setTextSize(14);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(Math.round(16 * d), Math.round(9 * d), Math.round(16 * d),
                    Math.round(9 * d));
            chip.setClickable(true);
            chipViews[i] = chip;
            styleChip(context, chip, key.equals(selectedBorder[0]));
            chip.setOnClickListener(v -> {
                selectedBorder[0] = key;
                for (int j = 0; j < chipViews.length; j++) {
                    styleChip(context, chipViews[j], BORDER_KEYS[j].equals(key));
                }
                for (ShapeTile t : tiles) {
                    t.invalidate();
                }
            });
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chipLp.rightMargin = Math.round(8 * d);
            chips.addView(chip, chipLp);
        }
        LinearLayout.LayoutParams chipsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipsLp.topMargin = Math.round(10 * d);
        content.addView(chips, chipsLp);

        Switch labelSwitch = new Switch(context);
        labelSwitch.setText(R.string.hide_home_labels_title);
        labelSwitch.setTextSize(16);
        labelSwitch.setTextColor(context.getColor(R.color.sheet_text_primary));
        labelSwitch.setChecked(hideLabels);
        LinearLayout.LayoutParams switchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        switchLp.topMargin = Math.round(22 * d);
        content.addView(labelSwitch, switchLp);

        // The grid is tall, so let it scroll on small screens.
        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(content);

        new ModernSheet.Builder(context)
                .setTitle(R.string.icon_style_title)
                .setView(scroll)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.icon_style_apply, (dialog, which) -> {
                    // One edit so a single reload picks up everything.
                    prefs.edit()
                            .putBoolean(BubbleTextView.KEY_HIDE_HOME_LABELS,
                                    labelSwitch.isChecked())
                            .putString(IconShapeOverride.KEY_ICON_BORDER, selectedBorder[0])
                            .putString(IconShapeOverride.KEY_ICON_SHAPE, selectedShape[0])
                            .apply();
                })
                .show();
    }

    private static TextView sectionHeader(Context context, int textRes) {
        TextView header = new TextView(context);
        header.setText(textRes);
        header.setTextSize(13);
        header.setTextColor(context.getColor(R.color.sheet_text_secondary));
        return header;
    }

    private static void styleChip(Context context, TextView chip, boolean selected) {
        final float d = context.getResources().getDisplayMetrics().density;
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(24 * d);
        bg.setColor(context.getColor(selected
                ? R.color.sheet_tile_selected_bg : R.color.sheet_tile_bg));
        if (selected) {
            bg.setStroke(Math.round(1.5f * d), context.getColor(R.color.sheet_accent));
        }
        chip.setBackground(bg);
        chip.setTextColor(context.getColor(selected
                ? R.color.sheet_accent : R.color.sheet_text_primary));
    }

    /** A square tile that draws one icon outline, highlighted when selected. */
    private static final class ShapeTile extends View {
        final String mKey;
        private final String[] mBorder;
        private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mShape = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mPreviewBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mTilePath = new Path();
        private boolean mIsSelected;

        ShapeTile(Context context, String key, String[] border) {
            super(context);
            mKey = key;
            mBorder = border;
            final float d = context.getResources().getDisplayMetrics().density;
            mStroke.setStyle(Paint.Style.STROKE);
            mStroke.setStrokeWidth(2f * d);
            mShape.setStyle(Paint.Style.FILL);
            mPreviewBorder.setStyle(Paint.Style.STROKE);
            setClickable(true);
        }

        void setSelectedShape(boolean value) {
            mIsSelected = value;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final Context c = getContext();
            final float w = getWidth();
            final float d = c.getResources().getDisplayMetrics().density;
            mFill.setColor(c.getColor(mIsSelected
                    ? R.color.sheet_tile_selected_bg : R.color.sheet_tile_bg));
            canvas.drawRoundRect(0, 0, w, w, 20 * d, 20 * d, mFill);
            if (mIsSelected) {
                mStroke.setColor(c.getColor(R.color.sheet_accent));
                canvas.drawRoundRect(d, d, w - d, w - d, 19 * d, 19 * d, mStroke);
            }
            final float inset = w * 0.22f;
            mTilePath.reset();
            mTilePath.addPath(IconShapeOverride.pathFor(mKey, w - 2 * inset), inset, inset);
            mShape.setColor(c.getColor(mIsSelected
                    ? R.color.sheet_accent : R.color.sheet_text_secondary));
            canvas.drawPath(mTilePath, mShape);
            // Preview the chosen border on every tile.
            final String border = mBorder[0];
            if (IconShapeOverride.BORDER_THIN.equals(border)) {
                mPreviewBorder.setColor(0x99FFFFFF);
                mPreviewBorder.setStrokeWidth(1.5f * d);
                canvas.drawPath(mTilePath, mPreviewBorder);
            } else if (IconShapeOverride.BORDER_NEON.equals(border)) {
                mPreviewBorder.setColor(c.getColor(R.color.sheet_accent));
                mPreviewBorder.setStrokeWidth(2f * d);
                canvas.drawPath(mTilePath, mPreviewBorder);
            }
        }
    }
}
