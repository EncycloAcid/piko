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
import android.os.SystemClock;
import android.view.View;
import android.view.ViewOverlay;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import app.morphe.extension.shared.Logger;

/**
 * Pixel-icon buttons over the Reels like / comment / repost / share / save column.
 *
 * Instagram draws that column with Jetpack Compose, so its icons are not views that can be
 * restyled. Instead the column is drawn once into a bitmap, each icon is found as a tall band
 * of drawn pixels, and a beveled pixel-icon button is laid over it in the view's overlay.
 * Overlays never take touches, so taps still reach Instagram's own buttons underneath.
 */
final class ReelsUfi {
    private static final long MIN_INTERVAL_MS = 700;
    /** Top to bottom, as Instagram orders the column. */
    private static final String[] ORDER = {
            PixelIcon.LIKE, PixelIcon.COMMENT, PixelIcon.REPOST, PixelIcon.SHARE, PixelIcon.SAVE,
    };

    private static final Map<View, Long> lastRun = new WeakHashMap<>();
    private static final Map<View, List<Drawable>> added = new WeakHashMap<>();

    private ReelsUfi() {
    }

    static void update(View column) {
        int width = column.getWidth();
        int height = column.getHeight();
        if (width <= 0 || height <= 0 || !column.isShown()) return;
        long now = SystemClock.uptimeMillis();
        Long last = lastRun.get(column);
        if (last != null && now - last < MIN_INTERVAL_MS) return;
        lastRun.put(column, now);

        ViewOverlay overlay = column.getOverlay();
        List<Drawable> previous = added.remove(column);
        if (previous != null) for (Drawable d : previous) overlay.remove(d);

        Bitmap bitmap = null;
        try {
            bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            column.draw(new Canvas(bitmap));
            List<Rect> icons = findIcons(bitmap, column.getResources().getDisplayMetrics().density);
            note("Reels column " + width + "x" + height + ": " + icons.size() + " icons at "
                    + icons);
            if (icons.isEmpty()) {
                // Not drawn yet: try again on the next scan instead of waiting out the interval.
                lastRun.remove(column);
                column.postDelayed(() -> update(column), MIN_INTERVAL_MS);
            }
            float density = column.getResources().getDisplayMetrics().density;
            List<Drawable> mine = new ArrayList<>();
            for (int i = 0; i < icons.size() && i < ORDER.length; i++) {
                Rect r = icons.get(i);
                String name = ORDER[i];
                boolean liked = i == 0 && isRed(bitmap, r);
                if (liked) name = PixelIcon.LIKED;
                IconButton button = new IconButton(name, liked, density);
                int side = Math.max(r.width(), r.height()) + Math.round(8 * density);
                int cx = r.centerX();
                int cy = r.centerY();
                button.setBounds(cx - side / 2, cy - side / 2, cx + side / 2, cy + side / 2);
                overlay.add(button);
                mine.add(button);
            }
            added.put(column, mine);
        } catch (Throwable ex) {
            Logger.printException(() -> "Win95 reels buttons failed: ", ex);
            note("Reels column failed: " + ex);
            if (previous != null) {
                for (Drawable d : previous) overlay.add(d);
                added.put(column, previous);
            }
        } finally {
            if (bitmap != null) bitmap.recycle();
        }
    }

    static String lastNote = "Reels column not seen yet";

    private static void note(String text) {
        lastNote = text;
    }

    /**
     * Bands of rows that have drawn pixels, top to bottom. Icons are the tall bands; the
     * counts under them are short lines of text.
     */
    private static List<Rect> findIcons(Bitmap bitmap, float density) {
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        int[] row = new int[w];
        int minIcon = Math.round(18 * density);
        int maxIcon = Math.round(48 * density);
        int gap = Math.max(1, Math.round(2 * density));

        List<Rect> icons = new ArrayList<>();
        int start = -1;
        int lastContent = -1;
        int left = w;
        int right = -1;
        for (int y = 0; y <= h; y++) {
            boolean content = false;
            if (y < h) {
                bitmap.getPixels(row, 0, w, 0, y, w, 1);
                for (int x = 0; x < w; x++) {
                    if ((row[x] >>> 24) > 96) {
                        content = true;
                        if (x < left) left = x;
                        if (x > right) right = x;
                    }
                }
            }
            if (content) {
                if (start < 0) {
                    start = y;
                }
                lastContent = y;
            } else if (start >= 0 && y - lastContent > gap) {
                int bandHeight = lastContent - start + 1;
                int bandWidth = right - left + 1;
                if (bandHeight >= minIcon && bandHeight <= maxIcon && bandWidth <= maxIcon) {
                    icons.add(new Rect(left, start, right + 1, lastContent + 1));
                }
                start = -1;
                left = w;
                right = -1;
            } else if (start < 0) {
                left = w;
                right = -1;
            }
        }
        return icons;
    }

    /** Instagram fills the heart red once liked. */
    private static boolean isRed(Bitmap bitmap, Rect r) {
        int red = 0;
        for (int y = r.top; y < r.bottom; y += 2) {
            for (int x = r.left; x < r.right; x += 2) {
                int c = bitmap.getPixel(x, y);
                if ((c >>> 24) > 128 && ((c >> 16) & 0xFF) > 180
                        && ((c >> 8) & 0xFF) < 110 && (c & 0xFF) < 140) red++;
            }
        }
        return red > 10;
    }

    /** A silver toolbar button with a pixel icon, sunk in once liked. */
    static final class IconButton extends Drawable {
        private final BevelDrawable bevel;
        private final PixelIcon icon;

        IconButton(String name, boolean latched, float density) {
            bevel = new BevelDrawable(latched ? BevelDrawable.LATCHED : BevelDrawable.RAISED,
                    Win95.SILVER, density);
            icon = new PixelIcon(name, density);
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            bevel.setBounds(bounds);
            icon.setBounds(bounds);
        }

        @Override
        public void draw(Canvas canvas) {
            bevel.draw(canvas);
            icon.draw(canvas);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }
}
