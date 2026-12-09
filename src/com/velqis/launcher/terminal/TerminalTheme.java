package com.velqis.launcher.terminal;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;

import androidx.core.content.res.ResourcesCompat;

import com.velqis.launcher.LauncherPrefs;
import com.velqis.launcher.R;

/** Colour themes and fonts for the terminal home, in the style of gaming-gear RGB profiles. */
public final class TerminalTheme {

    public static final String PREF_THEME = "pref_terminal_theme";
    public static final String PREF_FONT = "pref_terminal_font";

    /** One palette. */
    public static final class Palette {
        public final String id;
        public final int bg, surface, line, accent, text, warn;
        /** RGB-cycle profile: the border colour sweeps through the hue wheel over time. */
        public boolean rgb;

        Palette(String id, String bg, String surface, String line, String accent, String text,
                String warn) {
            this.id = id;
            this.bg = Color.parseColor(bg);
            this.surface = Color.parseColor(surface);
            this.line = Color.parseColor(line);
            this.accent = Color.parseColor(accent);
            this.text = Color.parseColor(text);
            this.warn = Color.parseColor(warn);
        }
    }

    public static Palette[] THEMES = {
            new Palette("matrix", "#070B09", "#0D1410", "#1F3629", "#34D399", "#D1FAE5", "#FBBF24"),
            new Palette("razer", "#050805", "#0B120A", "#1E3A14", "#44D62C", "#E6FFE0", "#FFE600"),
            new Palette("rog-red", "#0A0506", "#140A0C", "#3A1519", "#FF2D3B", "#FFE3E5", "#FF9F1C"),
            new Palette("cyberpunk", "#0B0A00", "#15140A", "#3A3608", "#FCEE0A", "#FFFBD1", "#00F0FF"),
            new Palette("synthwave", "#0D0221", "#160636", "#3D1A78", "#FF2A9D", "#F6E8FF", "#00E5FF"),
            new Palette("aurora", "#03090D", "#08141B", "#12323F", "#00E5FF", "#DDF8FF", "#FF6AD5"),
            new Palette("alienware", "#05070D", "#0A0F1C", "#1B2A4A", "#4D9BFF", "#E1EDFF", "#7CFFCB"),
            new Palette("amber-crt", "#0A0600", "#140D02", "#3A2808", "#FFB000", "#FFE9B8", "#FF6A00"),
            new Palette("dracula", "#191A21", "#21222C", "#3B3D52", "#BD93F9", "#F8F8F2", "#FFB86C"),
            new Palette("nord", "#1B2029", "#242B38", "#3B4252", "#88C0D0", "#ECEFF4", "#EBCB8B"),
            new Palette("monokai", "#1B1C18", "#262720", "#49483E", "#A6E22E", "#F8F8F2", "#FD971F"),
            new Palette("mono-black", "#000000", "#0A0A0A", "#262626", "#FFFFFF", "#E5E5E5", "#A3A3A3"),
    };

    static {
        Palette rgb = new Palette("rgb", "#05050A", "#0B0B14", "#7C3AED", "#E8E8FF", "#F0F0FF",
                "#FFD166");
        rgb.rgb = true;
        Palette[] all = java.util.Arrays.copyOf(THEMES, THEMES.length + 1);
        all[all.length - 1] = rgb;
        THEMES = all;
    }

    private static volatile Palette sCached;
    /** Drawables and views that must repaint on every RGB tick. */
    private static final java.util.Set<Object> LIVE =
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    public static final String[] FONTS = {
            "jetbrains", "system-mono", "courier", "condensed", "rounded"};

    private TerminalTheme() { }

    public static Palette current(Context c) {
        Palette p = sCached;
        if (p == null) {
            p = byId(LauncherPrefs.getPrefs(c).getString(PREF_THEME, THEMES[0].id));
            sCached = p;
        }
        return p;
    }

    /** Forget the cached palette (theme pref changed). */
    public static void refresh() {
        sCached = null;
    }

    public static boolean isRgb(Context c) {
        return current(c).rgb;
    }

    /** Current sweep colour of the RGB profile (full wheel every ~6 seconds). */
    public static int rgbColor() {
        float hue = (android.os.SystemClock.uptimeMillis() / 17L) % 360L;
        return Color.HSVToColor(new float[] {hue, 0.85f, 1f});
    }

    public static void registerLive(Object o) {
        LIVE.add(o);
    }

    /** Repaint everything registered as live; called by the launcher's RGB ticker. */
    public static void tickLive() {
        for (Object o : LIVE.toArray()) {
            if (o instanceof LiveBox b) {
                b.refresh();
            } else if (o instanceof android.graphics.drawable.Drawable d) {
                d.invalidateSelf();
            } else if (o instanceof android.view.View v) {
                v.invalidate();
            }
        }
    }

    public static Palette byId(String id) {
        for (Palette p : THEMES) {
            if (p.id.equalsIgnoreCase(id)) {
                return p;
            }
        }
        return THEMES[0];
    }

    public static boolean isTheme(String id) {
        for (Palette p : THEMES) {
            if (p.id.equalsIgnoreCase(id)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isFont(String id) {
        for (String f : FONTS) {
            if (f.equalsIgnoreCase(id)) {
                return true;
            }
        }
        return false;
    }

    public static int bg(Context c) { return current(c).bg; }
    public static int surface(Context c) { return current(c).surface; }
    /** Quiet colour for hints and placeholders (never the cycling RGB sweep). */
    public static int dim(Context c) {
        Palette p = current(c);
        return p.rgb ? (p.text & 0x00FFFFFF) | 0x66000000 : p.line;
    }

    public static int line(Context c) {
        Palette p = current(c);
        return p.rgb ? rgbColor() : p.line;
    }
    public static int accent(Context c) { return current(c).accent; }
    public static int text(Context c) { return current(c).text; }
    public static int warn(Context c) { return current(c).warn; }

    public static String fontId(Context c) {
        return LauncherPrefs.getPrefs(c).getString(PREF_FONT, FONTS[0]);
    }

    public static Typeface font(Context c) {
        return font(c, false);
    }

    public static Typeface font(Context c, boolean bold) {
        int style = bold ? Typeface.BOLD : Typeface.NORMAL;
        switch (fontId(c).toLowerCase()) {
            case "system-mono":
                return Typeface.create(Typeface.MONOSPACE, style);
            case "courier":
                return Typeface.create("serif-monospace", style);
            case "condensed":
                return Typeface.create("sans-serif-condensed", style);
            case "rounded":
                return Typeface.create("sans-serif-medium", style);
            default:
                Typeface t = ResourcesCompat.getFont(c,
                        bold ? R.font.jetbrains_mono_bold : R.font.jetbrains_mono);
                return t != null ? t : Typeface.create(Typeface.MONOSPACE, style);
        }
    }

    /** A box whose border follows the live theme colour. */
    private static final class LiveBox extends GradientDrawable {
        private final Context mCtx;
        private final int mStrokePx;

        LiveBox(Context c, int strokePx) {
            mCtx = c.getApplicationContext();
            mStrokePx = strokePx;
        }

        /** Re-reads the live border colour. Called by the ticker, never from draw(). */
        void refresh() {
            setStroke(mStrokePx, line(mCtx));
        }
    }

    /** Surface-coloured box with a 1dp themed border. */
    public static GradientDrawable box(Context c, float radiusDp) {
        float d = c.getResources().getDisplayMetrics().density;
        LiveBox g = new LiveBox(c, Math.max(1, Math.round(d)));
        if (isRgb(c)) {
            registerLive(g);
        }
        g.setColor(surface(c));
        g.setStroke(Math.max(1, Math.round(d)), line(c));
        g.setCornerRadius(radiusDp * d);
        return g;
    }
}
