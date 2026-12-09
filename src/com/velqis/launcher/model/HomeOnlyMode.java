package com.velqis.launcher.model;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.velqis.launcher.InvariantDeviceProfile;
import com.velqis.launcher.LauncherAppState;
import com.velqis.launcher.LauncherPrefs;
import com.velqis.launcher.LauncherSettings.Favorites;
import com.velqis.launcher.model.data.AppInfo;
import com.velqis.launcher.model.data.ItemInfo;
import com.velqis.launcher.model.data.WorkspaceItemInfo;
import com.velqis.launcher.util.Executors;
import com.velqis.launcher.util.IntArray;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

/**
 * "Home screen only" mode: there is no app drawer. Every installed app lives on the home screen,
 * and any app that is not placed yet is added into the first free cell, A-Z.
 */
public final class HomeOnlyMode {

    public static final String KEY = "pref_home_only";

    private static final Handler sHandler = new Handler(Looper.getMainLooper());
    private static boolean sPending = false;

    private HomeOnlyMode() { }

    public static boolean isEnabled(Context context) {
        return LauncherPrefs.getPrefs(context).getBoolean(KEY, true);
    }

    /** Coalesces bursts of app list updates into one sync. */
    public static void requestSync(Context context) {
        if (!isEnabled(context) || sPending) {
            return;
        }
        sPending = true;
        final Context appContext = context.getApplicationContext();
        sHandler.postDelayed(() -> {
            sPending = false;
            sync(appContext);
        }, 1500);
    }

    /** Places every installed app that is not on the home screen yet. */
    public static void sync(Context context) {
        final Context appContext = context.getApplicationContext();
        final LauncherAppState state = LauncherAppState.getInstance(appContext);
        final InvariantDeviceProfile idp = InvariantDeviceProfile.INSTANCE.get(appContext);
        final int cols = idp.numColumns;
        final int rows = idp.numRows;
        final String ownPackage = appContext.getPackageName();

        state.getModel().enqueueModelUpdateTask((taskController, dataModel, apps) -> {
            final Set<String> placed = new HashSet<>();
            final TreeMap<Integer, boolean[][]> occupancy = new TreeMap<>();
            final IntArray screens = dataModel.collectWorkspaceScreens();
            for (int i = 0; i < screens.size(); i++) {
                occupancy.put(screens.get(i), new boolean[cols][rows]);
            }
            if (occupancy.isEmpty()) {
                occupancy.put(0, new boolean[cols][rows]);
            }
            synchronized (dataModel) {
                for (ItemInfo item : dataModel.itemsIdMap) {
                    if (item.getTargetComponent() != null && item.user != null) {
                        placed.add(item.getTargetComponent().flattenToString()
                                + "|" + item.user.hashCode());
                    }
                    if (item.container != Favorites.CONTAINER_DESKTOP) {
                        continue;
                    }
                    if (item.itemType == Favorites.ITEM_TYPE_APPLICATION
                            || item.itemType == Favorites.ITEM_TYPE_DEEP_SHORTCUT
                            || item.itemType == Favorites.ITEM_TYPE_FOLDER) {
                        boolean[][] grid = occupancy.get(item.screenId);
                        if (grid == null) {
                            grid = new boolean[cols][rows];
                            occupancy.put(item.screenId, grid);
                        }
                        if (item.cellX >= 0 && item.cellX < cols
                                && item.cellY >= 0 && item.cellY < rows) {
                            grid[item.cellX][item.cellY] = true;
                        }
                    } else {
                        boolean[][] grid = occupancy.get(item.screenId);
                        if (grid == null) {
                            grid = new boolean[cols][rows];
                            occupancy.put(item.screenId, grid);
                        }
                        for (int x = item.cellX; x < item.cellX + item.spanX && x < cols; x++) {
                            for (int y = item.cellY; y < item.cellY + item.spanY && y < rows; y++) {
                                if (x >= 0 && y >= 0) {
                                    grid[x][y] = true;
                                }
                            }
                        }
                    }
                }
            }

            final List<AppInfo> missing = new ArrayList<>();
            for (AppInfo app : apps.data) {
                if (app.componentName == null
                        || ownPackage.equals(app.componentName.getPackageName())) {
                    continue;
                }
                if (!placed.contains(app.componentName.flattenToString()
                        + "|" + app.user.hashCode())) {
                    missing.add(app);
                }
            }
            if (missing.isEmpty()) {
                return;
            }
            missing.sort((a, b) -> {
                String ta = a.title == null ? "" : a.title.toString();
                String tb = b.title == null ? "" : b.title.toString();
                return ta.compareToIgnoreCase(tb);
            });

            final List<Integer> screenIds = new ArrayList<>(occupancy.keySet());
            final ModelWriter writer = taskController.getModelWriter();
            int screenIndex = 0;
            int x = 0;
            int y = 0;
            for (AppInfo app : missing) {
                boolean done = false;
                while (!done) {
                    if (screenIndex >= screenIds.size()) {
                        int newId = screenIds.get(screenIds.size() - 1) + 1;
                        screenIds.add(newId);
                        occupancy.put(newId, new boolean[cols][rows]);
                    }
                    final int screenId = screenIds.get(screenIndex);
                    final boolean[][] grid = occupancy.get(screenId);
                    while (y < rows && !done) {
                        if (!grid[x][y]) {
                            grid[x][y] = true;
                            WorkspaceItemInfo item = app.makeWorkspaceItem(appContext);
                            writer.addItemToDatabase(
                                    item, Favorites.CONTAINER_DESKTOP, screenId, x, y);
                            done = true;
                        }
                        if (++x >= cols) {
                            x = 0;
                            y++;
                        }
                    }
                    if (!done) {
                        screenIndex++;
                        x = 0;
                        y = 0;
                    }
                }
            }
            Executors.MODEL_EXECUTOR.execute(() -> state.getModel().forceReload());
        });
    }
}
