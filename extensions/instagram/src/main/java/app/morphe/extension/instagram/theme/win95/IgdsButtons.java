/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.theme.win95;

import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.view.View;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Instagram's design-system button ("Edit profile", "Follow", "Log in") does not use its
 * background for its look: a style object it holds paints a rounded fill in onDraw, over the
 * background. That fill is made to draw nothing, so the Windows bevel behind it shows.
 */
final class IgdsButtons {
    private static final PorterDuffXfermode KEEP_BEHIND = new PorterDuffXfermode(PorterDuff.Mode.DST);

    private IgdsButtons() {
    }

    static void clearFill(View view) {
        if (!isIgdsButton(view)) return;
        try {
            for (Class<?> c = view.getClass(); c != null && c != View.class; c = c.getSuperclass()) {
                if (c.getName().startsWith("android.")) break;
                for (Field field : c.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers())) continue;
                    Class<?> type = field.getType();
                    if (type.isPrimitive() || type.getName().startsWith("java.")) continue;
                    field.setAccessible(true);
                    Object value = field.get(view);
                    if (value instanceof Paint) {
                        keepBehind((Paint) value);
                    } else if (value != null && !(value instanceof View)
                            && !type.getName().startsWith("android.")) {
                        // The style object that paints the fill.
                        clearPaints(value);
                    }
                }
            }
            // Its label was white on blue for primary buttons; on silver it is black.
            if (view instanceof android.view.ViewGroup) {
                android.view.ViewGroup group = (android.view.ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) {
                    View child = group.getChildAt(i);
                    if (child instanceof android.widget.TextView
                            && ((android.widget.TextView) child).getCurrentTextColor() != Win95.BLACK) {
                        ((android.widget.TextView) child).setTextColor(Win95.BLACK);
                    }
                }
            }
            view.invalidate();
        } catch (Throwable ignored) {
        }
    }

    private static void clearPaints(Object style) throws IllegalAccessException {
        for (Class<?> c = style.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.getType() != Paint.class) continue;
                field.setAccessible(true);
                Object paint = field.get(style);
                if (paint != null) keepBehind((Paint) paint);
            }
        }
    }

    /** Drawing with this paint leaves what is behind untouched. */
    private static void keepBehind(Paint paint) {
        if (paint.getXfermode() != KEEP_BEHIND) paint.setXfermode(KEEP_BEHIND);
    }

    private static boolean isIgdsButton(View view) {
        for (Class<?> c = view.getClass(); c != null && c != View.class; c = c.getSuperclass()) {
            if (c.getName().endsWith("IgdsButton")) return true;
        }
        return false;
    }
}
