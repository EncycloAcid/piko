/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.theme.win95;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Drop-down menu panel: raised border, navy highlight, greyed-out disabled items. */
@SuppressLint("ViewConstructor")
final class Win95Menu extends LinearLayout {
    private final float density;
    private Runnable onItemPicked;

    Win95Menu(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        setOrientation(VERTICAL);
        setBackground(new BevelDrawable(BevelDrawable.RAISED, Win95.SILVER, density));
        int pad = dp(3);
        setPadding(pad, pad, pad, pad);
        setMinimumWidth(dp(170));
    }

    void setOnItemPicked(Runnable onItemPicked) {
        this.onItemPicked = onItemPicked;
    }

    private int dp(float value) {
        return Math.round(value * density);
    }

    @SuppressLint("ClickableViewAccessibility")
    void item(String text, boolean enabled, boolean checked, Runnable action) {
        TextView row = new TextView(getContext());
        row.setText((checked ? "✓  " : "    ") + text);
        row.setTypeface(Win95Frame.FONT);
        row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(6), 0, dp(28), 0);
        row.setMinHeight(dp(34));
        if (enabled) {
            row.setTextColor(Win95.BLACK);
            row.setOnTouchListener((v, event) -> {
                int a = event.getActionMasked();
                boolean hot = a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE;
                v.setBackgroundColor(hot ? Win95.NAVY : Color.TRANSPARENT);
                ((TextView) v).setTextColor(hot ? Win95.WHITE : Win95.BLACK);
                return false;
            });
            row.setOnClickListener(v -> {
                if (onItemPicked != null) onItemPicked.run();
                if (action != null) v.post(action);
            });
        } else {
            // Etched look of a disabled item.
            row.setTextColor(Win95.DARK);
            row.setShadowLayer(0.01f, density, density, Win95.WHITE);
        }
        addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    void separator() {
        // Etched rule: a grey line over a white one.
        int px = Math.max(1, Math.round(density));
        LinearLayout rule = new LinearLayout(getContext());
        rule.setOrientation(VERTICAL);
        View shadow = new View(getContext());
        shadow.setBackgroundColor(Win95.DARK);
        View highlight = new View(getContext());
        highlight.setBackgroundColor(Win95.WHITE);
        rule.addView(shadow, new LayoutParams(LayoutParams.MATCH_PARENT, px));
        rule.addView(highlight, new LayoutParams(LayoutParams.MATCH_PARENT, px));
        LayoutParams params = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        params.setMargins(dp(2), dp(4), dp(2), dp(4));
        addView(rule, params);
    }
}
