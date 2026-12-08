/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.theme.win95;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

import java.lang.ref.WeakReference;

/**
 * A pixel icon with two looks, picked from the icon Instagram set underneath it: the heart
 * turns red once a post is liked, and the bookmark fills in once it is saved. Instagram's
 * icon stays in the view, hidden, so its own code keeps working.
 */
final class StateIcon extends Drawable {
    static final int RED = 0;
    static final int FILLED = 1;

    private final WeakReference<ImageView> view;
    private final int mode;
    private final PixelIcon off;
    private final PixelIcon on;
    private WeakReference<Drawable> lastDrawable = new WeakReference<>(null);
    private int lastKey;
    private boolean lastOn;

    StateIcon(ImageView view, int mode, String offName, String onName, float density) {
        this.view = new WeakReference<>(view);
        this.mode = mode;
        this.off = new PixelIcon(offName, density);
        this.on = new PixelIcon(onName, density);
    }

    boolean isMode(int mode) {
        return this.mode == mode;
    }

    @Override
    public void draw(Canvas canvas) {
        ImageView v = view.get();
        if (v != null) {
            Drawable drawable = v.getDrawable();
            int key = (v.isSelected() ? 1 : 0) | (v.isActivated() ? 2 : 0)
                    | (System.identityHashCode(v.getImageTintList()) << 2)
                    ^ System.identityHashCode(v.getColorFilter());
            if (drawable != lastDrawable.get() || key != lastKey) {
                lastDrawable = new WeakReference<>(drawable);
                lastKey = key;
                lastOn = mode == RED ? isRed(drawable) : isFilled(drawable);
            }
        }
        PixelIcon icon = lastOn ? on : off;
        icon.setBounds(getBounds());
        icon.draw(canvas);
    }

    /** Whether a drawable is mostly red, like Instagram's liked heart. */
    static boolean isRed(Drawable drawable) {
        Bitmap probe = render(drawable, 24);
        if (probe == null) return false;
        int red = 0;
        for (int y = 0; y < 24; y++) {
            for (int x = 0; x < 24; x++) {
                int c = probe.getPixel(x, y);
                if ((c >>> 24) > 128 && ((c >> 16) & 0xFF) > 180
                        && ((c >> 8) & 0xFF) < 110 && (c & 0xFF) < 130) red++;
            }
        }
        probe.recycle();
        return red > 12;
    }

    /** Whether an outline icon is filled in: its middle is painted, not see-through. */
    static boolean isFilled(Drawable drawable) {
        Bitmap probe = render(drawable, 24);
        if (probe == null) return false;
        int solid = 0;
        for (int y = 9; y < 15; y++) {
            for (int x = 9; x < 15; x++) {
                if ((probe.getPixel(x, y) >>> 24) > 128) solid++;
            }
        }
        probe.recycle();
        return solid > 24;
    }

    /**
     * Draws a drawable small, at full strength: the view hides it by fading it out, so its
     * alpha is lifted for the probe and put back, without telling the view.
     */
    private static Bitmap render(Drawable drawable, int size) {
        if (drawable == null) return null;
        Drawable.Callback callback = drawable.getCallback();
        int alpha = drawable.getAlpha();
        Rect saved = drawable.copyBounds();
        try {
            Bitmap probe = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            drawable.setCallback(null);
            drawable.setAlpha(255);
            drawable.setBounds(0, 0, size, size);
            drawable.draw(new Canvas(probe));
            return probe;
        } catch (Exception ex) {
            return null;
        } finally {
            drawable.setBounds(saved);
            drawable.setAlpha(alpha);
            drawable.setCallback(callback);
        }
    }

    @Override
    public int getIntrinsicWidth() {
        return off.getIntrinsicWidth();
    }

    @Override
    public int getIntrinsicHeight() {
        return off.getIntrinsicHeight();
    }

    @Override
    public void setAlpha(int alpha) {
        off.setAlpha(alpha);
        on.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        // Icons keep their own colors.
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
