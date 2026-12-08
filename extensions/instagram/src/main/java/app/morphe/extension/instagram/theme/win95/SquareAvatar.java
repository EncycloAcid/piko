/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.theme.win95;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

/**
 * Square profile pictures, like the photo thumbnails of early-2000s software. Instagram clips
 * its avatars to a circle and draws them as a circle-shaped bitmap; both are undone here.
 */
final class SquareAvatar extends Drawable {
    private static final Map<Class<?>, Field> BITMAP_FIELDS = new HashMap<>();

    private final Bitmap bitmap;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect src = new Rect();

    private SquareAvatar(Bitmap bitmap) {
        this.bitmap = bitmap;
    }

    /** Makes a circular Instagram avatar square. Leaves it as it is if it is not understood. */
    static void apply(ImageView view) {
        if (view.getClipToOutline()) {
            view.setClipToOutline(false);
            view.setOutlineProvider(ViewOutlineProvider.BOUNDS);
        }
        Drawable drawable = view.getDrawable();
        if (drawable == null || drawable instanceof SquareAvatar) return;
        Bitmap bitmap = bitmapOf(drawable);
        if (bitmap != null && !bitmap.isRecycled()) {
            view.setImageDrawable(new SquareAvatar(bitmap));
        }
    }

    /** The bitmap a drawable paints, found by type because Instagram's names are obfuscated. */
    private static Bitmap bitmapOf(Drawable drawable) {
        if (drawable instanceof android.graphics.drawable.BitmapDrawable) {
            return ((android.graphics.drawable.BitmapDrawable) drawable).getBitmap();
        }
        Class<?> cls = drawable.getClass();
        Field field;
        synchronized (BITMAP_FIELDS) {
            if (BITMAP_FIELDS.containsKey(cls)) {
                field = BITMAP_FIELDS.get(cls);
            } else {
                field = findBitmapField(cls);
                BITMAP_FIELDS.put(cls, field);
            }
        }
        if (field == null) return null;
        try {
            return (Bitmap) field.get(drawable);
        } catch (Exception ex) {
            return null;
        }
    }

    private static Field findBitmapField(Class<?> cls) {
        for (Class<?> c = cls; c != null && c != Drawable.class && c != Object.class; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                if (field.getType() == Bitmap.class
                        && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    field.setAccessible(true);
                    return field;
                }
            }
        }
        return null;
    }

    /** Instagram's avatar views, and subclasses such as the story tray's. */
    static boolean isAvatar(View view) {
        if (!(view instanceof ImageView)) return false;
        for (Class<?> c = view.getClass(); c != null && c != ImageView.class; c = c.getSuperclass()) {
            if (c.getName().endsWith("CircularImageView")) return true;
        }
        return false;
    }

    @Override
    public void draw(Canvas canvas) {
        if (bitmap.isRecycled()) return;
        Rect b = getBounds();
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        // Center crop.
        if (w * b.height() > h * b.width()) {
            int cropW = Math.round(h * (b.width() / (float) Math.max(1, b.height())));
            src.set((w - cropW) / 2, 0, (w + cropW) / 2, h);
        } else {
            int cropH = Math.round(w * (b.height() / (float) Math.max(1, b.width())));
            src.set(0, (h - cropH) / 2, w, (h + cropH) / 2);
        }
        canvas.drawBitmap(bitmap, src, b, paint);
    }

    @Override
    public int getIntrinsicWidth() {
        return -1; // fill the view; draw() crops
    }

    @Override
    public int getIntrinsicHeight() {
        return -1;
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
