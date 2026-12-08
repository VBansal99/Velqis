package com.velqis.launcher.views;

import android.app.Dialog;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Switch;

import com.velqis.launcher.LauncherPrefs;
import com.velqis.launcher.R;
import com.velqis.launcher.util.Themes;

import java.util.List;

/**
 * "Wallpaper & style" bottom sheet. Replaces the system "Complete action using" chooser with
 * direct, labelled actions.
 */
public final class WallpaperStyleSheet {

    private WallpaperStyleSheet() { }

    public static void show(Context context) {
        final Dialog[] holder = new Dialog[1];

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(HomeMenuSheet.tile(context, context.getString(R.string.wallpaper_photos),
                drawable(context, R.drawable.ic_wallpaper_photo), v -> {
                    holder[0].dismiss();
                    openPhotos(context);
                }), cell());
        row.addView(HomeMenuSheet.tile(context, context.getString(R.string.wallpaper_live),
                drawable(context, R.drawable.ic_wallpaper_live), v -> {
                    holder[0].dismiss();
                    start(context, new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));
                }), cell());
        row.addView(HomeMenuSheet.tile(context, context.getString(R.string.icon_style_title),
                drawable(context, R.drawable.ic_icon_style), v -> {
                    holder[0].dismiss();
                    IconStyleDialog.show(context);
                }), cell());

        final float d = context.getResources().getDisplayMetrics().density;
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.addView(row);

        Switch themed = new Switch(context);
        themed.setText(R.string.themed_icons_title);
        themed.setTextSize(16);
        themed.setTextColor(context.getColor(R.color.sheet_text_primary));
        themed.setChecked(Themes.isThemedIconEnabled(context));
        themed.setOnCheckedChangeListener((b, checked) ->
                LauncherPrefs.getPrefs(context).edit()
                        .putBoolean(Themes.KEY_THEMED_ICONS, checked).apply());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Math.round(22 * d);
        content.addView(themed, lp);

        holder[0] = new ModernSheet.Builder(context)
                .setTitle(R.string.wallpaper_style_title)
                .setView(content)
                .show();
    }

    private static LinearLayout.LayoutParams cell() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private static Drawable drawable(Context context, int res) {
        return context.getDrawable(res);
    }

    private static void openPhotos(Context context) {
        Intent intent = new Intent(Intent.ACTION_SET_WALLPAPER);
        PackageManager pm = context.getPackageManager();
        List<ResolveInfo> handlers = pm.queryIntentActivities(intent, 0);
        for (ResolveInfo info : handlers) {
            if (info.activityInfo.packageName.contains("photos")) {
                intent.setPackage(info.activityInfo.packageName);
                break;
            }
        }
        if (intent.getPackage() == null && !handlers.isEmpty()) {
            intent.setPackage(handlers.get(0).activityInfo.packageName);
        }
        start(context, intent);
    }

    private static void start(Context context, Intent intent) {
        try {
            context.startActivity(intent);
        } catch (RuntimeException e) {
            // No app available to handle this wallpaper action.
        }
    }
}
