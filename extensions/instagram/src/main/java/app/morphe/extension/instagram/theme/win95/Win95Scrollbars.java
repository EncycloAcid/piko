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
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import app.morphe.extension.shared.Logger;

/** Always-visible Windows 95 scrollbars on Instagram's vertical lists. */
final class Win95Scrollbars {
    private static final Set<View> skinned =
            Collections.newSetFromMap(new WeakHashMap<>());

    private Win95Scrollbars() {
    }

    /** Vertical lists that can scroll get an always-visible Win95 scrollbar, once. */
    static void skinIfScrollable(View view) {
        if (skinned.contains(view)) return;
        if (view.canScrollVertically(1) || view.canScrollVertically(-1)) skin(view);
    }

    private static void skin(View view) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return;
        try {
            float density = view.getResources().getDisplayMetrics().density;
            view.setVerticalScrollBarEnabled(true);
            // At the list's right edge, with the content moved aside to make room for it.
            // (Inside styles put it left of the list's own right padding, mid-screen in DMs.)
            view.setScrollBarStyle(View.SCROLLBARS_OUTSIDE_INSET);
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
