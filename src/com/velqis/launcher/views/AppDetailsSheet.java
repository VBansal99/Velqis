package com.velqis.launcher.views;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.velqis.launcher.Launcher;
import com.velqis.launcher.R;
import com.velqis.launcher.allapps.AppUsageTracker;
import com.velqis.launcher.allapps.HiddenApps;
import com.velqis.launcher.model.data.AppInfo;
import com.velqis.launcher.model.data.ItemInfo;
import com.velqis.launcher.model.data.ItemInfoWithIcon;
import com.velqis.launcher.util.PackageManagerHelper;

/**
 * Long-press "Details" card for an app: how often and when it is used, plus quick actions to open
 * its system info, hide it from the drawer, add it to the home screen or uninstall it.
 */
public final class AppDetailsSheet {

    private AppDetailsSheet() { }

    public static void show(Launcher launcher, ItemInfo item) {
        if (item.getTargetComponent() == null) {
            return;
        }
        final String pkg = item.getTargetComponent().getPackageName();
        final float d = launcher.getResources().getDisplayMetrics().density;
        final Dialog[] holder = new Dialog[1];

        LinearLayout content = new LinearLayout(launcher);
        content.setOrientation(LinearLayout.VERTICAL);

        // Header: icon + name + usage summary
        LinearLayout header = new LinearLayout(launcher);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        if (item instanceof ItemInfoWithIcon) {
            ImageView icon = new ImageView(launcher);
            icon.setImageDrawable(((ItemInfoWithIcon) item).newIcon(launcher));
            header.addView(icon, new LinearLayout.LayoutParams(
                    Math.round(52 * d), Math.round(52 * d)));
        }
        LinearLayout texts = new LinearLayout(launcher);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(launcher);
        name.setText(item.title);
        name.setTextSize(19);
        name.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                android.graphics.Typeface.NORMAL));
        name.setTextColor(launcher.getColor(R.color.sheet_text_primary));
        texts.addView(name);
        TextView usage = new TextView(launcher);
        usage.setText(usageSummary(launcher, pkg));
        usage.setTextSize(13.5f);
        usage.setTextColor(launcher.getColor(R.color.sheet_text_secondary));
        texts.addView(usage);
        LinearLayout.LayoutParams textsLp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textsLp.leftMargin = Math.round(14 * d);
        header.addView(texts, textsLp);
        content.addView(header);

        // Quick actions
        LinearLayout actions = new LinearLayout(launcher);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        final boolean hidden = HiddenApps.isHidden(launcher, pkg);
        actions.addView(HomeMenuSheet.tile(launcher, launcher.getString(R.string.details_app_info),
                launcher.getDrawable(R.drawable.ic_app_details), v -> {
                    holder[0].dismiss();
                    PackageManagerHelper.startDetailsActivityForInfo(launcher, item,
                            null, null);
                }), cell());
        actions.addView(HomeMenuSheet.tile(launcher,
                launcher.getString(hidden ? R.string.details_unhide : R.string.details_hide),
                launcher.getDrawable(R.drawable.ic_hide_app), v -> {
                    holder[0].dismiss();
                    HiddenApps.toggle(launcher, pkg);
                    launcher.getAppsView().getAppsStore().refresh();
                }), cell());
        if (item instanceof AppInfo) {
            actions.addView(HomeMenuSheet.tile(launcher,
                    launcher.getString(R.string.details_add_home),
                    launcher.getDrawable(R.drawable.ic_arrange_icons), v -> {
                        holder[0].dismiss();
                        launcher.getStateManager().goToState(
                                com.velqis.launcher.LauncherState.NORMAL);
                        launcher.getWorkspace().post(() ->
                                launcher.getAccessibilityDelegate().addToWorkspace(
                                        ((AppInfo) item).makeWorkspaceItem(launcher),
                                        false, success -> { }));
                    }), cell());
        }
        actions.addView(HomeMenuSheet.tile(launcher,
                launcher.getString(R.string.details_uninstall),
                launcher.getDrawable(R.drawable.ic_uninstall_app), v -> {
                    holder[0].dismiss();
                    launcher.startActivity(new Intent(Intent.ACTION_DELETE,
                            Uri.fromParts("package", pkg, null)));
                }), cell());
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsLp.topMargin = Math.round(22 * d);
        content.addView(actions, actionsLp);

        holder[0] = new ModernSheet.Builder(launcher)
                .setTitle(R.string.details_title)
                .setView(content)
                .show();
    }

    private static LinearLayout.LayoutParams cell() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private static String usageSummary(Context context, String pkg) {
        int count = AppUsageTracker.launchCount(context, pkg);
        if (count == 0) {
            return context.getString(R.string.details_never_opened);
        }
        long last = AppUsageTracker.lastLaunch(context, pkg);
        String when = DateUtils.getRelativeTimeSpanString(last, System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS).toString();
        String topTime = AppUsageTracker.topBucketLabel(context, pkg);
        String base = context.getResources().getQuantityString(
                R.plurals.details_opened_times, count, count) + " · " + when;
        return topTime == null ? base : base + " · " + topTime;
    }
}
