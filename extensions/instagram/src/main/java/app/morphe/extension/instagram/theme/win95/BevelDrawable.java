/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.theme.win95;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;

/**
 * Classic two-pixel 3D border: raised for buttons and windows, sunken for pressed
 * buttons, selected tabs and fields.
 */
public class BevelDrawable extends Drawable {
    public static final int RAISED = 0;
    public static final int SUNKEN = 1;
    /** Sunken with a dithered checker fill, like a latched toolbar button. */
    public static final int LATCHED = 2;

    private final int style;
    private final int fill;
    private final float px;
    private final float inset;
    /** Draw the bevel as the largest centered square, like a toolbar icon button. */
    private boolean square;
    private final Paint paint = new Paint();
    private Paint dither;

    public BevelDrawable(int style, int fill, float density) {
        this(style, fill, density, 0f);
    }

    /** {@code inset} leaves a plain border of {@code fill} around the bevel. */
    public BevelDrawable(int style, int fill, float density, float inset) {
        this.style = style;
        this.fill = fill;
        this.px = Math.max(1f, Math.round(density));
        this.inset = inset;
    }

    /** Pressed and selected states sink; never reports padding, so layouts are untouched. */
    public static void addButtonStates(StateListDrawable states, float density, float inset) {
        addButtonStates(states, density, inset, false);
    }

    public static void addButtonStates(StateListDrawable states, float density, float inset,
                                       boolean square) {
        int[][] stateSets = {
                {android.R.attr.state_pressed}, {android.R.attr.state_selected}, {}};
        int[] styles = {SUNKEN, LATCHED, RAISED};
        for (int i = 0; i < styles.length; i++) {
            // Square buttons sit on a see-through background so only the box shows.
            BevelDrawable bevel = new BevelDrawable(styles[i], square ? 0 : Win95.SILVER, density, inset);
            bevel.square = square;
            states.addState(stateSets[i], bevel);
        }
    }

    /** Just the border, no fill: drawn over a photo as its foreground to frame it. */
    public static BevelDrawable frame(int style, float density) {
        return new BevelDrawable(style, 0, density);
    }

    public static StateListDrawable button(float density) {
        StateListDrawable states = new StateListDrawable();
        addButtonStates(states, density, 0f);
        return states;
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        paint.setStyle(Paint.Style.FILL);
        if ((fill >>> 24) != 0) {
            paint.setColor(fill);
            canvas.drawRect(b, paint);
        }

        float l = b.left + inset, t = b.top + inset, r = b.right - inset, btm = b.bottom - inset;
        if (square) {
            float side = Math.min(r - l, btm - t);
            float cx = (l + r) / 2f, cy = (t + btm) / 2f;
            l = cx - side / 2f;
            r = cx + side / 2f;
            t = cy - side / 2f;
            btm = cy + side / 2f;
            paint.setColor(Win95.SILVER);
            canvas.drawRect(l, t, r, btm, paint);
        }
        if (r - l < 4 * px || btm - t < 4 * px) return;

        if (style == LATCHED) {
            if (dither == null) dither = ditherPaint(px);
            canvas.drawRect(l + 2 * px, t + 2 * px, r - 2 * px, btm - 2 * px, dither);
        }

        boolean raised = style == RAISED;
        int outerLight = raised ? Win95.WHITE : Win95.BLACK;
        int outerDark = raised ? Win95.BLACK : Win95.WHITE;
        int innerLight = raised ? Win95.LIGHT : Win95.DARK;
        int innerDark = raised ? Win95.DARK : Win95.LIGHT;

        edge(canvas, l, t, r, btm, outerLight, outerDark);
        edge(canvas, l + px, t + px, r - px, btm - px, innerLight, innerDark);
    }

    private void edge(Canvas c, float l, float t, float r, float b, int light, int dark) {
        paint.setColor(light);
        c.drawRect(l, t, r - px, t + px, paint);
        c.drawRect(l, t, l + px, b - px, paint);
        paint.setColor(dark);
        c.drawRect(l, b - px, r, b, paint);
        c.drawRect(r - px, t, r, b, paint);
    }

    /** Silver and white checkerboard, one cell per device-independent pixel, as a tiled shader. */
    public static Paint ditherPaint(float density) {
        int cell = Math.max(1, Math.round(density));
        Bitmap tile = Bitmap.createBitmap(cell * 2, cell * 2, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(tile);
        c.drawColor(Win95.SILVER);
        Paint white = new Paint();
        white.setColor(Win95.WHITE);
        c.drawRect(0, 0, cell, cell, white);
        c.drawRect(cell, cell, cell * 2, cell * 2, white);
        Paint paint = new Paint();
        paint.setShader(new BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
        return paint;
    }

    @Override
    public boolean getPadding(Rect padding) {
        padding.set(0, 0, 0, 0);
        return false;
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        // Instagram tints the backgrounds it set; the bevel keeps its own colors.
    }

    @Override
    public void setTintList(android.content.res.ColorStateList tint) {
    }

    @Override
    public void setTintMode(android.graphics.PorterDuff.Mode tintMode) {
    }

    @Override
    public int getOpacity() {
        return (fill >>> 24) == 0xFF ? PixelFormat.OPAQUE : PixelFormat.TRANSLUCENT;
    }
}
