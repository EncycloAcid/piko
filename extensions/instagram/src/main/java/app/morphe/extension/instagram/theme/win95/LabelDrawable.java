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

/** A short black caption drawn as an image, for icon buttons that become text buttons. */
public class LabelDrawable extends Drawable {
    private final String text;
    private final Paint paint = new Paint();
    private final int width;
    private final int height;

    public LabelDrawable(String text, float density) {
        this(text, density, 14, false);
    }

    public LabelDrawable(String text, float density, float sizeDp, boolean bold) {
        this.text = text;
        paint.setColor(Win95.BLACK);
        paint.setTextSize(sizeDp * density);
        paint.setTypeface(bold ? Win95Frame.FONT_BOLD : Win95Frame.FONT);
        paint.setTextAlign(Paint.Align.CENTER);
        width = Math.round(paint.measureText(text));
        height = Math.round(paint.getFontSpacing());
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        Paint.FontMetrics m = paint.getFontMetrics();
        float baseline = b.exactCenterY() - (m.ascent + m.descent) / 2f;
        // Shrinks to fit a view narrower than the text instead of cutting it off.
        boolean shrink = width > b.width() && b.width() > 0;
        if (shrink) {
            canvas.save();
            float scale = b.width() / (float) width;
            canvas.scale(scale, scale, b.exactCenterX(), b.exactCenterY());
        }
        canvas.drawText(text, b.exactCenterX(), baseline, paint);
        if (shrink) canvas.restore();
    }

    @Override
    public int getIntrinsicWidth() {
        return width;
    }

    @Override
    public int getIntrinsicHeight() {
        return height;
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
        return PixelFormat.TRANSLUCENT;
    }
}
