/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.theme.win95;

import android.app.Activity;
import android.content.res.Resources;
import android.graphics.drawable.StateListDrawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import app.morphe.extension.shared.Logger;

/**
 * Restyles Instagram's own views while it runs, picking them by resource id name and class
 * name. Nothing here needs to match Instagram's code: a view that is not recognized is left
 * as it is, so a renamed view only loses its Windows 95 look.
 */
final class Win95Skinner {
    private static final long MIN_SCAN_INTERVAL_MS = 400;
    private static final int MAX_DEPTH = 60;

    /** Post buttons under each photo: beveled like "Like | Comment | Share". */
    private static final Set<String> POST_BUTTON_IDS = new HashSet<>(Arrays.asList(
            "row_feed_button_like", "row_feed_button_comment", "row_feed_button_share",
            "row_feed_button_save", "row_feed_button_send", "row_feed_button_repost"));

    /** Top bars whose icon buttons become beveled "Back" / "Reload" style buttons. */
    private static final Set<String> ACTION_BAR_IDS = new HashSet<>(Arrays.asList(
            "action_bar", "action_bar_container", "action_bar_main_feed",
            "action_bar_user_profile", "action_bar_inbox", "action_bar_chat_buttons",
            "action_bar_buttons_container_right", "action_bar_buttons_container_left"));

    private static final Set<View> watchedRoots = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<View, Long> lastScan = new WeakHashMap<>();
    private static final Map<Integer, String> idNames = new java.util.HashMap<>();

    private Win95Skinner() {
    }

    static void watch(Activity activity) {
        try {
            View content = activity.findViewById(android.R.id.content);
            if (content == null || watchedRoots.contains(content)) return;
            watchedRoots.add(content);
            content.getViewTreeObserver().addOnGlobalLayoutListener(
                    new ViewTreeObserver.OnGlobalLayoutListener() {
                        @Override
                        public void onGlobalLayout() {
                            if (!content.isAttachedToWindow()) {
                                content.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                                return;
                            }
                            long now = SystemClock.uptimeMillis();
                            Long last = lastScan.get(content);
                            if (last != null && now - last < MIN_SCAN_INTERVAL_MS) return;
                            lastScan.put(content, now);
                            scan(content, 0, false, false);
                        }
                    });
            scan(content, 0, false, false);
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 skinner failed: ", ex);
        }
    }

    private static void scan(View view, int depth, boolean inActionBar, boolean inTabs) {
        if (depth > MAX_DEPTH || view.getVisibility() == View.GONE) return;
        try {
            String id = idName(view);
            String cls = view.getClass().getName();

            if (id != null && ACTION_BAR_IDS.contains(id)) {
                inActionBar = true;
                if (view instanceof ViewGroup && !(view.getBackground() instanceof BevelDrawable)) {
                    view.setBackgroundColor(Win95.SILVER);
                }
            }
            boolean tabs = cls.endsWith("TabLayout") || (id != null && id.contains("tab_layout"));
            if (tabs) inTabs = true;

            if (view instanceof TextView) {
                pixelText((TextView) view);
            }

            if (id != null && POST_BUTTON_IDS.contains(id)) {
                bevelButton(view, 3);
            } else if (isButton(cls) || looksLikeButton(view)) {
                bevelButton(view, 0);
                if (view instanceof TextView) ((TextView) view).setTextColor(Win95.BLACK);
            } else if (view instanceof EditText) {
                sunkenField(view);
            } else if (inActionBar && view instanceof ImageView && view.isClickable()) {
                bevelButton(view, 6);
            } else if (inTabs && !tabs && view.isClickable()) {
                bevelButton(view, 2);
            } else if (isVerticalList(cls)) {
                Win95Scrollbars.skinIfScrollable(view);
            }

            if (view instanceof ViewGroup && !(view instanceof Win95Frame.GlyphView)) {
                ViewGroup group = (ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) {
                    scan(group.getChildAt(i), depth + 1, inActionBar, inTabs);
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 skin view failed: ", ex);
        }
    }

    private static String idName(View view) {
        int id = view.getId();
        if (id == View.NO_ID || (id >>> 24) == 0x01) return null;
        if (idNames.containsKey(id)) return idNames.get(id);
        String name = null;
        try {
            name = view.getResources().getResourceEntryName(id);
        } catch (Resources.NotFoundException ignored) {
        }
        idNames.put(id, name);
        return name;
    }

    private static boolean isButton(String cls) {
        String simple = cls.substring(cls.lastIndexOf('.') + 1);
        return simple.equals("Button") || simple.endsWith("IgdsButton")
                || simple.endsWith("IgButton") || simple.equals("AppCompatButton")
                || simple.equals("MaterialButton") || simple.endsWith("PrimaryButton")
                || simple.endsWith("SecondaryButton");
    }

    /**
     * Instagram draws "Edit profile", "Share profile", "Follow" and similar as clickable text
     * with a rounded background rather than a Button: a short, clickable label with a
     * background and a button-like height.
     */
    private static boolean looksLikeButton(View view) {
        if (!(view instanceof TextView) || view instanceof EditText) return false;
        if (!view.isClickable() || view.getBackground() == null) return false;
        CharSequence text = ((TextView) view).getText();
        if (text == null || text.length() == 0 || text.length() > 32) return false;
        float density = view.getResources().getDisplayMetrics().density;
        int height = view.getHeight();
        return height >= 26 * density && height <= 64 * density && view.getWidth() > height;
    }

    private static boolean isVerticalList(String cls) {
        return cls.endsWith("RecyclerView") || cls.endsWith("ListView") || cls.endsWith("ScrollView");
    }

    /** Jagged, unsmoothed text: reads like the bitmap system font. */
    private static void pixelText(TextView text) {
        if (!text.getPaint().isAntiAlias()) return;
        text.getPaint().setAntiAlias(false);
        text.invalidate();
    }

    private static void bevelButton(View view, int insetDp) {
        if (view.getBackground() instanceof ButtonBackground) return;
        float density = view.getResources().getDisplayMetrics().density;
        view.setBackground(new ButtonBackground(density, Math.round(insetDp * density)));
    }

    private static void sunkenField(View view) {
        if (view.getBackground() instanceof FieldBackground) return;
        float density = view.getResources().getDisplayMetrics().density;
        view.setBackground(new FieldBackground(density));
    }

    static final class ButtonBackground extends StateListDrawable {
        ButtonBackground(float density, float inset) {
            BevelDrawable.addButtonStates(this, density, inset);
        }
    }

    static final class FieldBackground extends BevelDrawable {
        FieldBackground(float density) {
            super(BevelDrawable.SUNKEN, Win95.WHITE, density);
        }
    }
}
