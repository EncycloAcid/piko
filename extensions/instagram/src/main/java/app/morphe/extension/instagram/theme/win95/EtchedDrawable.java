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

/** Silver panel with an etched rule (grey over white) along its top or bottom edge. */
public class EtchedDrawable extends Drawable {
    private final Paint paint = new Paint();
    private final float px;
    private final boolean top;

    public EtchedDrawable(float density, boolean top) {
        this.px = Math.max(1f, Math.round(density));
        this.top = top;
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        paint.setColor(Win95.SILVER);
        canvas.drawRect(b, paint);
        float y = top ? b.top : b.bottom - 2 * px;
        paint.setColor(Win95.DARK);
        canvas.drawRect(b.left, y, b.right, y + px, paint);
        paint.setColor(Win95.WHITE);
        canvas.drawRect(b.left, y + px, b.right, y + 2 * px, paint);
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
        paint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
