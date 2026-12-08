/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.theme.win95;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import app.morphe.extension.shared.Logger;

/** Always-visible Windows 95 scrollbars on Instagram's vertical lists. */
final class Win95Scrollbars {
    private static final long MIN_SCAN_INTERVAL_MS = 500;
    private static final int MAX_DEPTH = 40;

    private static final Set<View> watchedRoots =
            Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<View> skinned =
            Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<View, Long> lastScan = new WeakHashMap<>();

    private Win95Scrollbars() {
    }

    static void watch(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return;
        try {
            View decor = activity.getWindow() == null ? null : activity.getWindow().getDecorView();
            if (decor == null || watchedRoots.contains(decor)) return;
            watchedRoots.add(decor);
            decor.getViewTreeObserver().addOnGlobalLayoutListener(
                    new ViewTreeObserver.OnGlobalLayoutListener() {
                        @Override
                        public void onGlobalLayout() {
                            if (!decor.isAttachedToWindow()) {
                                decor.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                                return;
                            }
                            long now = SystemClock.uptimeMillis();
                            Long last = lastScan.get(decor);
                            if (last != null && now - last < MIN_SCAN_INTERVAL_MS) return;
                            lastScan.put(decor, now);
                            scan(decor, 0);
                        }
                    });
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 scrollbars failed: ", ex);
        }
    }

    private static void scan(View view, int depth) {
        if (depth > MAX_DEPTH || view.getVisibility() != View.VISIBLE) return;
        if (view instanceof Win95Frame.GlyphView) return;
        if (view instanceof ViewGroup) {
            if (isVerticalList(view) && !skinned.contains(view)) {
                skin(view);
            }
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                scan(group.getChildAt(i), depth + 1);
            }
        }
    }

    private static boolean isVerticalList(View view) {
        String name = view.getClass().getName();
        boolean list = name.endsWith("RecyclerView") || name.endsWith("ListView")
                || name.endsWith("ScrollView");
        return list && (view.canScrollVertically(1) || view.canScrollVertically(-1));
    }

    private static void skin(View view) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return;
        try {
            float density = view.getResources().getDisplayMetrics().density;
            view.setVerticalScrollBarEnabled(true);
            view.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
            view.setScrollbarFadingEnabled(false);
            view.setScrollBarSize(Math.round(14 * density));
            view.setVerticalScrollbarThumbDrawable(
                    new BevelDrawable(BevelDrawable.RAISED, Win95.SILVER, density));
            view.setVerticalScrollbarTrackDrawable(new TrackDrawable(density));
            skinned.add(view);
            view.invalidate();
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 scrollbar skin failed: ", ex);
        }
    }

    /** Dithered silver-and-white track behind the thumb. */
    static final class TrackDrawable extends Drawable {
        private final Paint paint;

        TrackDrawable(float density) {
            paint = BevelDrawable.ditherPaint(density);
        }

        @Override
        public void draw(Canvas canvas) {
            canvas.drawRect(getBounds(), paint);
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
}
