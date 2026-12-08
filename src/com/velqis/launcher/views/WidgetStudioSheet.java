package com.velqis.launcher.views;

import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.velqis.launcher.Launcher;
import com.velqis.launcher.LauncherSettings;
import com.velqis.launcher.R;
import com.velqis.launcher.model.WidgetItem;
import com.velqis.launcher.widget.PendingAddWidgetInfo;
import com.velqis.launcher.widget.model.WidgetsListBaseEntry;
import com.velqis.launcher.widget.model.WidgetsListHeaderEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Modern widget picker: a searchable two column grid of widget cards grouped by app. Tapping a
 * card adds the widget to the home screen.
 */
public final class WidgetStudioSheet {

    private WidgetStudioSheet() { }

    private static final int TYPE_SECTION = 0;
    private static final int TYPE_WIDGET = 1;

    private static final class Row {
        final int type;
        final String appTitle;
        final Drawable appIcon;
        final WidgetItem item;

        Row(String appTitle, Drawable appIcon) {
            this.type = TYPE_SECTION;
            this.appTitle = appTitle;
            this.appIcon = appIcon;
            this.item = null;
        }

        Row(String appTitle, WidgetItem item) {
            this.type = TYPE_WIDGET;
            this.appTitle = appTitle;
            this.appIcon = null;
            this.item = item;
        }
    }

    public static void show(Launcher launcher) {
        final float d = launcher.getResources().getDisplayMetrics().density;
        final List<WidgetsListBaseEntry> entries =
                launcher.getWidgetPickerDataProvider().get().getAllWidgets();
        final List<Row> all = new ArrayList<>();
        for (WidgetsListBaseEntry entry : entries) {
            if (!(entry instanceof WidgetsListHeaderEntry)) {
                continue;
            }
            List<Row> widgets = new ArrayList<>();
            final String appTitle = entry.mPkgItem.title == null
                    ? "" : entry.mPkgItem.title.toString();
            for (WidgetItem item : entry.mWidgets) {
                if (item.widgetInfo != null) {
                    widgets.add(new Row(appTitle, item));
                }
            }
            if (widgets.isEmpty()) {
                continue;
            }
            all.add(new Row(appTitle, entry.mPkgItem.newIcon(launcher)));
            all.addAll(widgets);
        }

        final List<Row> shown = new ArrayList<>(all);
        final Dialog[] holder = new Dialog[1];
        final WidgetAdapter adapter = new WidgetAdapter(launcher, shown, holder);

        LinearLayout content = new LinearLayout(launcher);
        content.setOrientation(LinearLayout.VERTICAL);

        EditText search = new EditText(launcher);
        search.setHint(R.string.widget_studio_search);
        search.setSingleLine(true);
        search.setTextSize(15);
        search.setTextColor(launcher.getColor(R.color.sheet_text_primary));
        search.setHintTextColor(launcher.getColor(R.color.sheet_text_secondary));
        search.setBackgroundResource(R.drawable.bg_all_apps_searchbox);
        search.setPadding(Math.round(20 * d), 0, Math.round(20 * d), 0);
        content.addView(search, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(48 * d)));

        RecyclerView list = new RecyclerView(launcher);
        GridLayoutManager manager = new GridLayoutManager(launcher, 2);
        manager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return shown.get(position).type == TYPE_SECTION ? 2 : 1;
            }
        });
        list.setLayoutManager(manager);
        list.setAdapter(adapter);
        list.setClipToPadding(false);
        list.setPadding(0, Math.round(6 * d), 0, Math.round(6 * d));
        int height = Math.round(launcher.getResources().getDisplayMetrics().heightPixels * 0.58f);
        LinearLayout.LayoutParams listLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, height);
        listLp.topMargin = Math.round(10 * d);
        content.addView(list, listLp);

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) { }

            @Override
            public void afterTextChanged(Editable s) {
                String q = s.toString().trim().toLowerCase(Locale.ROOT);
                shown.clear();
                if (q.isEmpty()) {
                    shown.addAll(all);
                } else {
                    Row pendingSection = null;
                    for (Row row : all) {
                        if (row.type == TYPE_SECTION) {
                            pendingSection = row;
                        } else if (row.appTitle.toLowerCase(Locale.ROOT).contains(q)
                                || row.item.label.toLowerCase(Locale.ROOT).contains(q)) {
                            if (pendingSection != null) {
                                shown.add(pendingSection);
                                pendingSection = null;
                            }
                            shown.add(row);
                        }
                    }
                }
                adapter.notifyDataSetChanged();
            }
        });

        holder[0] = new ModernSheet.Builder(launcher)
                .setTitle(R.string.widget_studio_title)
                .setView(content)
                .show();
    }

    private static void addWidget(Launcher launcher, WidgetItem item) {
        final PendingAddWidgetInfo info = new PendingAddWidgetInfo(item.widgetInfo,
                LauncherSettings.Favorites.CONTAINER_WIDGETS_TRAY);
        launcher.getWorkspace().post(() ->
                launcher.getAccessibilityDelegate().addToWorkspace(info,
                        /* accessibility= */ false, /* finishCallback= */ success -> { }));
    }

    private static final class WidgetAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final Launcher mLauncher;
        private final List<Row> mRows;
        private final Dialog[] mDialog;

        WidgetAdapter(Launcher launcher, List<Row> rows, Dialog[] dialog) {
            mLauncher = launcher;
            mRows = rows;
            mDialog = dialog;
        }

        @Override
        public int getItemViewType(int position) {
            return mRows.get(position).type;
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            final float d = mLauncher.getResources().getDisplayMetrics().density;
            LinearLayout root = new LinearLayout(mLauncher);
            root.setOrientation(LinearLayout.VERTICAL);
            if (viewType == TYPE_SECTION) {
                root.setOrientation(LinearLayout.HORIZONTAL);
                root.setGravity(Gravity.CENTER_VERTICAL);
                root.setPadding(Math.round(4 * d), Math.round(16 * d), 0, Math.round(6 * d));
                root.setLayoutParams(new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
                return new RecyclerView.ViewHolder(root) { };
            }
            root.setPadding(Math.round(10 * d), Math.round(10 * d), Math.round(10 * d),
                    Math.round(12 * d));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(mLauncher.getColor(R.color.sheet_tile_bg));
            bg.setCornerRadius(22 * d);
            bg.setStroke(Math.round(d), mLauncher.getColor(R.color.glass_stroke));
            root.setBackground(bg);
            RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(Math.round(4 * d), Math.round(4 * d), Math.round(4 * d),
                    Math.round(4 * d));
            root.setLayoutParams(lp);
            return new RecyclerView.ViewHolder(root) { };
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            final Row row = mRows.get(position);
            final float d = mLauncher.getResources().getDisplayMetrics().density;
            LinearLayout root = (LinearLayout) holder.itemView;
            root.removeAllViews();
            if (row.type == TYPE_SECTION) {
                ImageView icon = new ImageView(mLauncher);
                icon.setImageDrawable(row.appIcon);
                root.addView(icon, new LinearLayout.LayoutParams(
                        Math.round(26 * d), Math.round(26 * d)));
                TextView name = new TextView(mLauncher);
                name.setText(row.appTitle);
                name.setTextSize(14);
                name.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                        android.graphics.Typeface.NORMAL));
                name.setTextColor(mLauncher.getColor(R.color.sheet_text_primary));
                LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                nameLp.leftMargin = Math.round(10 * d);
                root.addView(name, nameLp);
                return;
            }

            final WidgetItem item = row.item;
            ImageView preview = new ImageView(mLauncher);
            preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
            Drawable image = null;
            try {
                image = item.widgetInfo.loadPreviewImage(mLauncher, 0);
                if (image == null) {
                    image = item.widgetInfo.loadIcon(mLauncher,
                            mLauncher.getResources().getDisplayMetrics().densityDpi);
                }
            } catch (RuntimeException e) {
                // Some providers throw while loading previews; show the label only.
            }
            preview.setImageDrawable(image);
            root.addView(preview, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.round(96 * d)));

            TextView label = new TextView(mLauncher);
            label.setText(item.label);
            label.setTextSize(13.5f);
            label.setMaxLines(2);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            label.setGravity(Gravity.CENTER_HORIZONTAL);
            label.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                    android.graphics.Typeface.NORMAL));
            label.setTextColor(mLauncher.getColor(R.color.sheet_text_primary));
            LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            labelLp.topMargin = Math.round(8 * d);
            root.addView(label, labelLp);

            TextView size = new TextView(mLauncher);
            size.setText(item.spanX + " × " + item.spanY);
            size.setTextSize(12);
            size.setGravity(Gravity.CENTER);
            size.setTextColor(mLauncher.getColor(R.color.sheet_accent));
            LinearLayout.LayoutParams sizeLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sizeLp.topMargin = Math.round(2 * d);
            root.addView(size, sizeLp);

            root.setClickable(true);
            root.setOnClickListener(v -> {
                if (mDialog[0] != null) {
                    mDialog[0].dismiss();
                }
                addWidget(mLauncher, item);
            });
        }

        @Override
        public int getItemCount() {
            return mRows.size();
        }
    }
}
