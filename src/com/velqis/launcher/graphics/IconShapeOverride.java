package com.velqis.launcher.graphics;

import android.content.Context;
import android.graphics.Path;
import android.graphics.RectF;

import com.android.launcher3.icons.BaseIconFactory;
import com.velqis.launcher.LauncherPrefs;

/**
 * User selectable icon outlines. The chosen shape is applied by {@link BaseIconFactory} when
 * icon bitmaps are generated, so it affects the home screen, dock, folders and the app drawer.
 */
public final class IconShapeOverride {

    public static final String KEY_ICON_SHAPE = "pref_icon_shape";
    public static final String SHAPE_SYSTEM = "system";
    public static final String SHAPE_SQUIRCLE = "squircle";
    public static final String SHAPE_CIRCLE = "circle";
    public static final String SHAPE_ROUNDED_SQUARE = "rounded_square";
    public static final String SHAPE_HEXAGON = "hexagon";
    public static final String SHAPE_OCTAGON = "octagon";
    public static final String SHAPE_SQUARE = "square";
    public static final String SHAPE_SQUARISH = "squarish";
    public static final String SHAPE_PENTAGON = "pentagon";
    public static final String SHAPE_DIAMOND = "diamond";
    public static final String SHAPE_SHIELD = "shield";
    public static final String SHAPE_CHAMFER = "chamfer";
    public static final String SHAPE_ARCH = "arch";
    public static final String SHAPE_LEAF = "leaf";

    public static final String KEY_ICON_BORDER = "pref_icon_border";
    public static final String BORDER_NONE = "none";
    public static final String BORDER_THIN = "thin";
    public static final String BORDER_NEON = "neon";

    private IconShapeOverride() { }

    /** Returns the stored shape key, defaulting to the system shape. */
    public static String getShapeKey(Context context) {
        return LauncherPrefs.getPrefs(context).getString(KEY_ICON_SHAPE, SHAPE_SYSTEM);
    }

    public static String getBorderKey(Context context) {
        return LauncherPrefs.getPrefs(context).getString(KEY_ICON_BORDER, BORDER_NONE);
    }

    /** Installs the stored shape and border into the icon factory. */
    public static void apply(Context context) {
        apply(getShapeKey(context));
        applyBorder(getBorderKey(context));
    }

    public static void applyBorder(String key) {
        if (BORDER_THIN.equals(key)) {
            BaseIconFactory.sBorderStyle = 1;
        } else if (BORDER_NEON.equals(key)) {
            BaseIconFactory.sBorderStyle = 2;
        } else {
            BaseIconFactory.sBorderStyle = 0;
        }
    }

    public static void apply(String key) {
        if (key == null) {
            key = SHAPE_SYSTEM;
        }
        BaseIconFactory.sForegroundScale = foregroundScale(key);
        switch (key) {
            case SHAPE_SQUARE:
                BaseIconFactory.sShapeProvider = IconShapeOverride::square;
                break;
            case SHAPE_SQUARISH:
                BaseIconFactory.sShapeProvider = IconShapeOverride::squarish;
                break;
            case SHAPE_PENTAGON:
                BaseIconFactory.sShapeProvider = IconShapeOverride::pentagon;
                break;
            case SHAPE_DIAMOND:
                BaseIconFactory.sShapeProvider = IconShapeOverride::diamond;
                break;
            case SHAPE_SHIELD:
                BaseIconFactory.sShapeProvider = IconShapeOverride::shield;
                break;
            case SHAPE_CHAMFER:
                BaseIconFactory.sShapeProvider = IconShapeOverride::chamfer;
                break;
            case SHAPE_ARCH:
                BaseIconFactory.sShapeProvider = IconShapeOverride::arch;
                break;
            case SHAPE_LEAF:
                BaseIconFactory.sShapeProvider = IconShapeOverride::leaf;
                break;
            case SHAPE_SQUIRCLE:
                BaseIconFactory.sShapeProvider = IconShapeOverride::squircle;
                break;
            case SHAPE_CIRCLE:
                BaseIconFactory.sShapeProvider = IconShapeOverride::circle;
                break;
            case SHAPE_ROUNDED_SQUARE:
                BaseIconFactory.sShapeProvider = IconShapeOverride::roundedSquare;
                break;
            case SHAPE_HEXAGON:
                BaseIconFactory.sShapeProvider = IconShapeOverride::hexagon;
                break;
            case SHAPE_OCTAGON:
                BaseIconFactory.sShapeProvider = IconShapeOverride::octagon;
                break;
            default:
                BaseIconFactory.sShapeProvider = null;
        }
    }

    /** Outline for a shape key at the given size, used for previews. */
    public static Path pathFor(String key, float size) {
        if (key == null) {
            key = SHAPE_SYSTEM;
        }
        switch (key) {
            case SHAPE_CIRCLE:
                return circle(size);
            case SHAPE_ROUNDED_SQUARE:
                return roundedSquare(size);
            case SHAPE_HEXAGON:
                return hexagon(size);
            case SHAPE_OCTAGON:
                return octagon(size);
            case SHAPE_SQUARE:
                return square(size);
            case SHAPE_SQUARISH:
                return squarish(size);
            case SHAPE_PENTAGON:
                return pentagon(size);
            case SHAPE_DIAMOND:
                return diamond(size);
            case SHAPE_SHIELD:
                return shield(size);
            case SHAPE_CHAMFER:
                return chamfer(size);
            case SHAPE_ARCH:
                return arch(size);
            case SHAPE_LEAF:
                return leaf(size);
            default:
                // "System default" and squircle both preview as a smooth squircle.
                return squircle(size);
        }
    }

    /** Narrow shapes need smaller artwork so logos are not clipped at the corners. */
    private static float foregroundScale(String key) {
        switch (key) {
            case SHAPE_DIAMOND:
                return 0.68f;
            case SHAPE_PENTAGON:
            case SHAPE_SHIELD:
                return 0.86f;
            case SHAPE_HEXAGON:
            case SHAPE_OCTAGON:
            case SHAPE_LEAF:
            case SHAPE_ARCH:
                return 0.94f;
            default:
                return 1f;
        }
    }

    private static Path square(float size) {
        Path p = new Path();
        float r = size * 0.1f;
        p.addRoundRect(new RectF(0, 0, size, size), r, r, Path.Direction.CW);
        return p;
    }

    /** Tighter superellipse (n = 8): nearly square with softly rounded corners. */
    private static Path squarish(float size) {
        return superellipse(size, 8.0);
    }

    private static Path pentagon(float size) {
        return roundedPolygon(size, 5, 0f, 0.98f, 0.2f);
    }

    private static Path diamond(float size) {
        return roundedPolygon(size, 4, 0f, 1.0f, 0.22f);
    }

    /** Heater shield: flat top with soft corners, sides curving into a point at the bottom. */
    private static Path shield(float size) {
        Path p = new Path();
        float s = size;
        p.moveTo(0.14f * s, 0.04f * s);
        p.lineTo(0.86f * s, 0.04f * s);
        p.quadTo(0.96f * s, 0.04f * s, 0.96f * s, 0.14f * s);
        p.lineTo(0.96f * s, 0.5f * s);
        p.cubicTo(0.96f * s, 0.78f * s, 0.74f * s, 0.92f * s, 0.5f * s, 0.99f * s);
        p.cubicTo(0.26f * s, 0.92f * s, 0.04f * s, 0.78f * s, 0.04f * s, 0.5f * s);
        p.lineTo(0.04f * s, 0.14f * s);
        p.quadTo(0.04f * s, 0.04f * s, 0.14f * s, 0.04f * s);
        p.close();
        return p;
    }

    /** Sci-fi tile: square with two opposite corners cut at 45 degrees. */
    private static Path chamfer(float size) {
        float c = size * 0.26f;
        Path p = new Path();
        p.moveTo(c, 0);
        p.lineTo(size, 0);
        p.lineTo(size, size - c);
        p.lineTo(size - c, size);
        p.lineTo(0, size);
        p.lineTo(0, c);
        p.close();
        return p;
    }

    /** Arch: fully round top, nearly flat bottom. */
    private static Path arch(float size) {
        Path p = new Path();
        float top = size * 0.5f;
        float bottom = size * 0.14f;
        p.addRoundRect(new RectF(0, 0, size, size),
                new float[]{top, top, top, top, bottom, bottom, bottom, bottom},
                Path.Direction.CW);
        return p;
    }

    /** Leaf: two large rounded corners on opposite sides, two small ones on the others. */
    private static Path leaf(float size) {
        Path p = new Path();
        float big = size * 0.5f;
        float small = size * 0.12f;
        p.addRoundRect(new RectF(0, 0, size, size),
                new float[]{big, big, small, small, big, big, small, small},
                Path.Direction.CW);
        return p;
    }

    private static Path circle(float size) {
        Path p = new Path();
        p.addOval(new RectF(0, 0, size, size), Path.Direction.CW);
        return p;
    }

    private static Path roundedSquare(float size) {
        Path p = new Path();
        float r = size * 0.26f;
        p.addRoundRect(new RectF(0, 0, size, size), r, r, Path.Direction.CW);
        return p;
    }

    /** Superellipse (|x|^n + |y|^n = 1, n = 4.6): the smooth "continuous corner" look. */
    private static Path squircle(float size) {
        return superellipse(size, 4.6);
    }

    private static Path superellipse(float size, double n) {
        final int steps = 96;
        final float half = size / 2f;
        Path p = new Path();
        for (int i = 0; i <= steps; i++) {
            double t = 2 * Math.PI * i / steps;
            double cos = Math.cos(t);
            double sin = Math.sin(t);
            float x = (float) (Math.signum(cos) * Math.pow(Math.abs(cos), 2.0 / n));
            float y = (float) (Math.signum(sin) * Math.pow(Math.abs(sin), 2.0 / n));
            float px = half + x * half;
            float py = half + y * half;
            if (i == 0) {
                p.moveTo(px, py);
            } else {
                p.lineTo(px, py);
            }
        }
        p.close();
        return p;
    }

    /** Pointy-top hexagon with softened corners. */
    private static Path hexagon(float size) {
        return roundedPolygon(size, 6, 0f, 0.96f, 0.16f);
    }

    /** Octagon with softened corners. */
    private static Path octagon(float size) {
        return roundedPolygon(size, 8, (float) (Math.PI / 8), 0.98f, 0.14f);
    }

    /**
     * Regular polygon inscribed in the icon square, with each corner rounded by cutting a
     * fraction of the adjacent edges and joining the cuts with a quadratic curve.
     */
    private static Path roundedPolygon(float size, int sides, float startAngle,
            float radiusFraction, float cornerRound) {
        final float cx = size / 2f;
        final float cy = size / 2f;
        final float radius = size / 2f * radiusFraction;
        final float[] xs = new float[sides];
        final float[] ys = new float[sides];
        for (int i = 0; i < sides; i++) {
            double a = startAngle + 2 * Math.PI * i / sides - Math.PI / 2;
            xs[i] = cx + (float) (radius * Math.cos(a));
            ys[i] = cy + (float) (radius * Math.sin(a));
        }
        Path p = new Path();
        for (int i = 0; i < sides; i++) {
            int prev = (i + sides - 1) % sides;
            int next = (i + 1) % sides;
            float inX = xs[i] + (xs[prev] - xs[i]) * cornerRound;
            float inY = ys[i] + (ys[prev] - ys[i]) * cornerRound;
            float outX = xs[i] + (xs[next] - xs[i]) * cornerRound;
            float outY = ys[i] + (ys[next] - ys[i]) * cornerRound;
            if (i == 0) {
                p.moveTo(inX, inY);
            } else {
                p.lineTo(inX, inY);
            }
            p.quadTo(xs[i], ys[i], outX, outY);
        }
        p.close();
        return p;
    }
}
