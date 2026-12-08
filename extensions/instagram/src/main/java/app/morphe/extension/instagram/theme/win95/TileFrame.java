/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.theme.win95;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/**
 * The Search grid's photo frame from the mockup: a raised silver edge with the photo sunken
 * inside it. Drawn over the tile as its foreground, so the grid's layout is never touched.
 */
final class TileFrame extends Drawable {
    private final BevelDrawable raised;
    private final BevelDrawable sunken;
    private final Paint band = new Paint();
    private final int px;
    private final Rect inner = new Rect();

    TileFrame(float density) {
        px = Math.max(1, Math.round(density));
        raised = BevelDrawable.frame(BevelDrawable.RAISED, density);
        sunken = BevelDrawable.frame(BevelDrawable.SUNKEN, density);
        band.setColor(Win95.SILVER);
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        // Raised outer edge: two pixels.
        raised.setBounds(b);
        raised.draw(canvas);
        // A silver band inside it, then the sunken edge around the photo.
        int edge = 2 * px;
        int width = 2 * px;
        int l = b.left + edge, t = b.top + edge, r = b.right - edge, btm = b.bottom - edge;
        if (r - l <= 2 * width || btm - t <= 2 * width) return;
        canvas.drawRect(l, t, r, t + width, band);
        canvas.drawRect(l, btm - width, r, btm, band);
        canvas.drawRect(l, t + width, l + width, btm - width, band);
        canvas.drawRect(r - width, t + width, r, btm - width, band);
        inner.set(l + width, t + width, r - width, btm - width);
        sunken.setBounds(inner);
        sunken.draw(canvas);
    }

    @Override
    public boolean getPadding(Rect padding) {
        padding.set(0, 0, 0, 0);
        return false;
    }

    @Override
    public void setAlpha(int alpha) {
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
