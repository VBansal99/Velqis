package com.velqis.launcher.model;

import android.content.ComponentName;
import android.content.Context;

import com.velqis.launcher.InvariantDeviceProfile;
import com.velqis.launcher.LauncherAppState;
import com.velqis.launcher.LauncherSettings.Favorites;
import com.velqis.launcher.allapps.AppUsageTracker;
import com.velqis.launcher.model.data.ItemInfo;
import com.velqis.launcher.util.Executors;
import com.velqis.launcher.util.IntArray;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;

/**
 * Re-places the app icons, shortcuts and folders on the home screen into the grid in a chosen
 * order, closing gaps. Widgets and the search bar keep their cells; icons flow around them.
 */
public final class HomeIconArranger {

    public static final int MODE_ALPHABETICAL = 0;
    public static final int MODE_MOST_USED = 1;
    public static final int MODE_FILL_GAPS = 2;

    private HomeIconArranger() { }

    public static void arrange(Context context, int mode) {
        final Context appContext = context.getApplicationContext();
        final LauncherAppState state = LauncherAppState.getInstance(appContext);
        final InvariantDeviceProfile idp = InvariantDeviceProfile.INSTANCE.get(appContext);
        final int cols = idp.numColumns;
        final int rows = idp.numRows;

        state.getModel().enqueueModelUpdateTask((taskController, dataModel, apps) -> {
            final List<ItemInfo> movable = new ArrayList<>();
            // screenId -> occupied cells (cells held by widgets, the search bar, etc.)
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
                    if (item.container != Favorites.CONTAINER_DESKTOP) {
                        continue;
                    }
                    if (isMovable(item)) {
                        movable.add(item);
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

            sort(appContext, movable, mode);

            final List<Integer> screenIds = new ArrayList<>(occupancy.keySet());
            int screenIndex = 0;
            int x = 0;
            int y = 0;
            final ModelWriter writer = taskController.getModelWriter();
            for (ItemInfo item : movable) {
                boolean placed = false;
                while (!placed) {
                    if (screenIndex >= screenIds.size()) {
                        int newId = screenIds.get(screenIds.size() - 1) + 1;
                        screenIds.add(newId);
                        occupancy.put(newId, new boolean[cols][rows]);
                    }
                    int screenId = screenIds.get(screenIndex);
                    boolean[][] grid = occupancy.get(screenId);
                    while (y < rows && !placed) {
                        if (!grid[x][y]) {
                            grid[x][y] = true;
                            if (item.screenId != screenId || item.cellX != x || item.cellY != y) {
                                writer.moveItemInDatabase(
                                        item, Favorites.CONTAINER_DESKTOP, screenId, x, y);
                            }
                            placed = true;
                        }
                        if (++x >= cols) {
                            x = 0;
                            y++;
                        }
                    }
                    if (!placed) {
                        screenIndex++;
                        x = 0;
                        y = 0;
                    }
                }
            }
            // Re-load after the queued DB writes so the workspace shows the new order.
            Executors.MODEL_EXECUTOR.execute(() -> state.getModel().forceReload());
        });
    }

    private static boolean isMovable(ItemInfo item) {
        return item.itemType == Favorites.ITEM_TYPE_APPLICATION
                || item.itemType == Favorites.ITEM_TYPE_DEEP_SHORTCUT
                || item.itemType == Favorites.ITEM_TYPE_FOLDER;
    }

    private static void sort(Context context, List<ItemInfo> items, int mode) {
        final Comparator<ItemInfo> byPosition = (a, b) -> {
            int s = Integer.compare(a.screenId, b.screenId);
            if (s != 0) {
                return s;
            }
            int r = Integer.compare(a.cellY, b.cellY);
            return r != 0 ? r : Integer.compare(a.cellX, b.cellX);
        };
        final Comparator<ItemInfo> byTitle = (a, b) -> {
            String ta = a.title == null ? "" : a.title.toString();
            String tb = b.title == null ? "" : b.title.toString();
            int c = ta.compareToIgnoreCase(tb);
            return c != 0 ? c : byPosition.compare(a, b);
        };
        switch (mode) {
            case MODE_ALPHABETICAL:
                items.sort(byTitle);
                break;
            case MODE_MOST_USED:
                items.sort((a, b) -> {
                    int c = Integer.compare(usage(context, b), usage(context, a));
                    return c != 0 ? c : byTitle.compare(a, b);
                });
                break;
            default:
                items.sort(byPosition);
        }
    }

    private static int usage(Context context, ItemInfo item) {
        ComponentName cn = item.getTargetComponent();
        return cn == null ? 0 : AppUsageTracker.launchCount(context, cn.getPackageName());
    }
}
