/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.theme.win95;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.morphe.extension.shared.Logger;

/** Message box with a navy title bar, a close glyph and beveled buttons. */
public final class Win95Dialog {
    public interface OnButton {
        void onButton(int which);
    }

    private Win95Dialog() {
    }

    public static void show(Activity activity, String title, String message,
                            String[] buttons, OnButton onButton) {
        try {
            if (activity.isFinishing()) return;
            float density = activity.getResources().getDisplayMetrics().density;
            Dialog dialog = new Dialog(activity);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

            LinearLayout box = new LinearLayout(activity);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setBackground(new BevelDrawable(BevelDrawable.RAISED, Win95.SILVER, density));
            int border = dp(3, density);
            box.setPadding(border, border, border, border);

            LinearLayout titleBar = new LinearLayout(activity);
            titleBar.setOrientation(LinearLayout.HORIZONTAL);
            titleBar.setGravity(Gravity.CENTER_VERTICAL);
            titleBar.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{Win95.NAVY, Win95.TITLE_GRADIENT_END}));
            titleBar.setPadding(dp(5, density), 0, dp(2, density), 0);
            TextView titleText = new TextView(activity);
            titleText.setText(title);
            titleText.setTextColor(Win95.WHITE);
            titleText.setTypeface(Win95Frame.FONT_BOLD);
            titleText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            titleText.setSingleLine(true);
            titleBar.addView(titleText, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            Win95Frame.GlyphView close = new Win95Frame.GlyphView(activity, Win95Frame.Glyph.CLOSE);
            close.setBackground(BevelDrawable.button(density));
            close.setOnClickListener(v -> dialog.cancel());
            titleBar.addView(close, new LinearLayout.LayoutParams(dp(22, density), dp(20, density)));
            box.addView(titleBar, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(26, density)));

            TextView body = new TextView(activity);
            body.setText(message);
            body.setTextColor(Win95.BLACK);
            body.setTypeface(Win95Frame.FONT);
            body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            body.setGravity(Gravity.CENTER);
            int pad = dp(18, density);
            body.setPadding(pad, pad, pad, dp(10, density));
            box.addView(body, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            row.setPadding(0, 0, 0, dp(12, density));
            for (int i = 0; i < buttons.length; i++) {
                int which = i;
                TextView button = new TextView(activity);
                button.setText(buttons[i]);
                button.setTextColor(Win95.BLACK);
                button.setTypeface(Win95Frame.FONT);
                button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                button.setGravity(Gravity.CENTER);
                button.setBackground(BevelDrawable.button(density));
                button.setMinWidth(dp(88, density));
                button.setPadding(dp(14, density), 0, dp(14, density), 0);
                button.setOnClickListener(v -> {
                    dialog.dismiss();
                    if (onButton != null) onButton.onButton(which);
                });
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, dp(38, density));
                params.setMargins(dp(5, density), 0, dp(5, density), 0);
                row.addView(button, params);
            }
            box.addView(row);

            dialog.setContentView(box);
            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                window.setDimAmount(0f);
                window.setLayout(Math.min(dp(330, density),
                                activity.getResources().getDisplayMetrics().widthPixels - dp(32, density)),
                        LinearLayout.LayoutParams.WRAP_CONTENT);
            }
            dialog.show();
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 dialog failed: ", ex);
        }
    }

    private static int dp(float value, float density) {
        return Math.round(value * density);
    }
}
