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
            "action_bar", "action_bar_container"));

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
                            scan(content, 0, TOP);
                        }
                    });
            scan(content, 0, TOP);
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 skinner failed: ", ex);
        }
    }

    /** Where in the screen the scan currently is. */
    private static final class Where {
        final String actionBar;
        final boolean inTabs;
        final boolean inProfileActions;
        final boolean centered;

        Where(String actionBar, boolean inTabs, boolean inProfileActions, boolean centered) {
            this.actionBar = actionBar;
            this.inTabs = inTabs;
            this.inProfileActions = inProfileActions;
            this.centered = centered;
        }
    }

    private static final Where TOP = new Where(null, false, false, false);

    /** Title views of the profile top bar, outermost first: the first one met is centered. */
    private static final Set<String> TITLE_IDS = new HashSet<>(Arrays.asList(
            "action_bar_title_and_icons", "action_bar_title_layout", "action_bar_new_title_container",
            "action_bar_textview_title_container", "action_bar_large_title", "action_bar_title",
            "action_bar_textview_title", "action_bar_title_textview"));

    private static final Set<String> FOLLOW_BUTTON_IDS = new HashSet<>(Arrays.asList(
            "profile_header_follow_button", "profile_header_user_action_follow_button"));

    private static void scan(View view, int depth, Where where) {
        if (depth > MAX_DEPTH || view.getVisibility() == View.GONE) return;
        try {
            String id = idName(view);
            String cls = view.getClass().getName();
            String actionBar = where.actionBar;
            boolean inTabs = where.inTabs;
            boolean inProfileActions = where.inProfileActions;
            boolean centered = where.centered;

            // Only the outermost bar gets the panel and its etched bottom rule.
            if (id != null && ACTION_BAR_IDS.contains(id) && actionBar == null) {
                actionBar = id;
                if (view instanceof ViewGroup && !(view.getBackground() instanceof EtchedDrawable)) {
                    view.setBackground(new EtchedDrawable(density(view), false));
                }
            }
            boolean tabs = cls.endsWith("TabLayout") || (id != null && id.contains("tab_layout"));
            if (tabs) inTabs = true;
            if ("profile_tabs_container".equals(id)
                    && !(view.getBackground() instanceof EtchedDrawable)) {
                view.setBackground(new EtchedDrawable(density(view), true));
            }
            if ("profile_header_actions_top_row".equals(id)) inProfileActions = true;

            if (view instanceof TextView) {
                pixelText((TextView) view);
            }

            // Titles sit centered in the top bar, in bold, like "Video" and the username in the mockup.
            if (!centered && id != null && TITLE_IDS.contains(id) && actionBar != null) {
                centerInBar(view);
                centered = true;
            }

            if ("action_bar_button_back".equals(id) && view instanceof ImageView) {
                backButton((ImageView) view);
            } else if (id != null && POST_BUTTON_IDS.contains(id)) {
                bevelButton(view, 3);
            } else if (id != null && FOLLOW_BUTTON_IDS.contains(id)) {
                bevelButton(view, 0);
                if (view instanceof TextView) {
                    TextView label = (TextView) view;
                    label.setTextColor(Win95.BLACK);
                    CharSequence text = label.getText();
                    if (text != null && text.length() > 0 && text.charAt(0) != '+'
                            && "follow".equalsIgnoreCase(text.toString().trim())) {
                        label.setText("+ " + text);
                    }
                }
            } else if (isButton(cls) || looksLikeButton(view)) {
                bevelButton(view, 0);
                if (view instanceof TextView) ((TextView) view).setTextColor(Win95.BLACK);
            } else if (view instanceof EditText) {
                sunkenField(view);
            } else if ((actionBar != null || inProfileActions)
                    && view instanceof ImageView && view.isClickable()) {
                bevelButton(view, inProfileActions ? 0 : 6);
            } else if (inTabs && !tabs && view.isClickable()) {
                bevelButton(view, 2);
            } else if (isVerticalList(cls)) {
                Win95Scrollbars.skinIfScrollable(view);
            }

            if (view instanceof ViewGroup && !(view instanceof Win95Frame.GlyphView)) {
                Where inner = new Where(actionBar, inTabs, inProfileActions, centered);
                ViewGroup group = (ViewGroup) view;
                for (int i = 0; i < group.getChildCount(); i++) {
                    scan(group.getChildAt(i), depth + 1, inner);
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 skin view failed: ", ex);
        }
    }

    private static float density(View view) {
        return view.getResources().getDisplayMetrics().density;
    }

    /** Shifts a title so it is centered in its top bar, without touching the layout. */
    private static void centerInBar(View title) {
        View bar = title;
        while (bar.getParent() instanceof View) {
            bar = (View) bar.getParent();
            String name = idName(bar);
            if (name != null && ACTION_BAR_IDS.contains(name)) break;
        }
        if (bar == title || bar.getWidth() == 0 || title.getWidth() == 0) return;
        // A wide title would run into the bar's buttons once centered; leave it where it is.
        if (title.getWidth() > bar.getWidth() * 0.6f) return;
        int[] barPos = new int[2];
        int[] titlePos = new int[2];
        bar.getLocationInWindow(barPos);
        title.getLocationInWindow(titlePos);
        float layoutLeft = titlePos[0] - title.getTranslationX();
        float shift = barPos[0] + bar.getWidth() / 2f - (layoutLeft + title.getWidth() / 2f);
        if (Math.abs(title.getTranslationX() - shift) > 1f) title.setTranslationX(shift);
        if (title instanceof TextView) {
            TextView text = (TextView) title;
            android.graphics.Typeface face = text.getTypeface();
            if (face == null || !face.isBold()) {
                text.setTypeface(face, android.graphics.Typeface.BOLD);
            }
        }
    }

    /** The back arrow becomes a beveled "Back" button, like the mockup's toolbar. */
    private static void backButton(ImageView view) {
        if (view.getDrawable() instanceof LabelDrawable) return;
        view.setImageDrawable(new LabelDrawable("Back", density(view)));
        view.setScaleType(ImageView.ScaleType.CENTER);
        bevelButton(view, 4);
        view.setImageTintList(null);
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
