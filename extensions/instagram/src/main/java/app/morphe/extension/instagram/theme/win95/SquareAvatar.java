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
        removeRing(view);
        Drawable drawable = view.getDrawable();
        if (drawable == null || drawable instanceof SquareAvatar) return;
        Bitmap bitmap = bitmapOf(drawable, 0);
        note(view, drawable, bitmap);
        if (bitmap != null && !bitmap.isRecycled()) {
            view.setImageDrawable(new SquareAvatar(bitmap));
        }
    }

    /**
     * The avatar view draws its own thin ring from a drawable it keeps in a field; clearing it
     * leaves the plain square. Found by type, as the field names are obfuscated.
     */
    private static void removeRing(ImageView view) {
        for (Class<?> c = view.getClass(); c != null && c != ImageView.class; c = c.getSuperclass()) {
            if (!c.getName().endsWith("CircularImageView")) continue;
            for (Field field : c.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) continue;
                if (!Drawable.class.isAssignableFrom(field.getType())) continue;
                try {
                    field.setAccessible(true);
                    if (field.get(view) != null) {
                        field.set(view, null);
                        view.invalidate();
                    }
                } catch (Exception ignored) {
                }
            }
        }
    }

    /** What was found on the last few avatars, for Help > Skin report. */
    static final java.util.LinkedHashSet<String> notes = new java.util.LinkedHashSet<>();

    private static void note(ImageView view, Drawable drawable, Bitmap bitmap) {
        if (notes.size() >= 6) return;
        notes.add(drawable.getClass().getName() + (bitmap == null ? " (no picture found)" : " (squared)"));
    }

    /**
     * The bitmap a drawable paints, found by type because Instagram's names are obfuscated.
     * Looks inside layered, wrapped and state drawables, and drawables held in fields.
     */
    private static Bitmap bitmapOf(Drawable drawable, int depth) {
        if (drawable == null || depth > 3) return null;
        if (drawable instanceof android.graphics.drawable.BitmapDrawable) {
            return ((android.graphics.drawable.BitmapDrawable) drawable).getBitmap();
        }
        if (drawable instanceof android.graphics.drawable.LayerDrawable) {
            android.graphics.drawable.LayerDrawable layers = (android.graphics.drawable.LayerDrawable) drawable;
            for (int i = layers.getNumberOfLayers() - 1; i >= 0; i--) {
                Bitmap inner = bitmapOf(layers.getDrawable(i), depth + 1);
                if (inner != null) return inner;
            }
        }
        if (drawable instanceof android.graphics.drawable.DrawableContainer
                && drawable.getCurrent() != drawable) {
            Bitmap inner = bitmapOf(drawable.getCurrent(), depth + 1);
            if (inner != null) return inner;
        }
        if (android.os.Build.VERSION.SDK_INT >= 23
                && drawable instanceof android.graphics.drawable.DrawableWrapper) {
            Bitmap inner = bitmapOf(((android.graphics.drawable.DrawableWrapper) drawable).getDrawable(), depth + 1);
            if (inner != null) return inner;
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
        if (field != null) {
            try {
                Bitmap bitmap = (Bitmap) field.get(drawable);
                if (bitmap != null) return bitmap;
            } catch (Exception ignored) {
            }
        }
        // Instagram's own wrappers keep the real drawable in a field.
        if (cls.getName().startsWith("android.")) return null;
        for (Class<?> c = cls; c != null && c != Drawable.class && c != Object.class; c = c.getSuperclass()) {
            for (Field inner : c.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(inner.getModifiers())) continue;
                if (!Drawable.class.isAssignableFrom(inner.getType())) continue;
                try {
                    inner.setAccessible(true);
                    Bitmap bitmap = bitmapOf((Drawable) inner.get(drawable), depth + 1);
                    if (bitmap != null) return bitmap;
                } catch (Exception ignored) {
                }
            }
        }
        return null;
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

    /**
     * Pictures clipped to a circle by their outline, whatever their class: DM rows and share
     * sheets use other avatar views than the feed.
     */
    static boolean isRoundPicture(View view) {
        if (!(view instanceof ImageView)) return false;
        float density = view.getResources().getDisplayMetrics().density;
        if (view.getWidth() < 24 * density) return false;
        return view.getClipToOutline() && hasRoundOutline(view);
    }

    /** An outline that is a circle: a rounded rectangle whose radius is half its size. */
    static boolean hasRoundOutline(View view) {
        try {
            ViewOutlineProvider provider = view.getOutlineProvider();
            if (provider == null || view.getWidth() == 0) return false;
            android.graphics.Outline outline = new android.graphics.Outline();
            provider.getOutline(view, outline);
            if (android.os.Build.VERSION.SDK_INT < 24) return false;
            float radius = outline.getRadius();
            return radius >= Math.min(view.getWidth(), view.getHeight()) / 2f - 2;
        } catch (Exception ex) {
            return false;
        }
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
