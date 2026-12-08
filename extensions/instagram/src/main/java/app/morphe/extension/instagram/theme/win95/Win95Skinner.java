/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.theme.win95;

import android.app.Activity;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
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
            "action_bar", "action_bar_container", "main_feed_action_bar", "profile_action_bar",
            "direct_thread_header", "direct_inbox_action_bar", "explore_action_bar"));

    /** Instagram's wordmark in the home top bar: becomes "Instagram" in the pixel font. */
    private static final Set<String> LOGO_IDS = new HashSet<>(Arrays.asList(
            "title_logo", "action_bar_nav_logo", "wordmark_logo", "logo"));

    /** Buttons that get a pixel icon, by view id. */
    private static final Map<String, String> ICONS = new java.util.HashMap<>();

    static {
        ICONS.put("row_feed_button_comment", PixelIcon.COMMENT);
        ICONS.put("row_feed_button_share", PixelIcon.SHARE);
        ICONS.put("row_feed_button_repost", PixelIcon.REPOST);
        ICONS.put("row_feed_button_options", PixelIcon.MORE);
        ICONS.put("clips_ufi_comments_button", PixelIcon.COMMENT);
        ICONS.put("clips_ufi_share_button", PixelIcon.SHARE);
        ICONS.put("clips_ufi_more_button", PixelIcon.MORE);
        ICONS.put("clips_repost_button", PixelIcon.REPOST);
        ICONS.put("creation_button", PixelIcon.CREATE);
        ICONS.put("action_bar_left_button", PixelIcon.CREATE);
        ICONS.put("action_bar_inbox_button", PixelIcon.MESSAGES);
        ICONS.put("close_button", PixelIcon.CLOSE);
        ICONS.put("more_button", PixelIcon.MORE);
        ICONS.put("overflow_button", PixelIcon.MORE);
        ICONS.put("feed_more_button", PixelIcon.MORE);
        ICONS.put("story_interstitial_reel_item_exit_button", PixelIcon.CLOSE);
        ICONS.put("feed_tab", PixelIcon.HOME);
        ICONS.put("clips_tab", PixelIcon.REELS);
        ICONS.put("direct_tab", PixelIcon.MESSAGES);
        ICONS.put("search_tab", PixelIcon.SEARCH);
        ICONS.put("creation_tab", PixelIcon.CREATE);
        ICONS.put("news_tab", PixelIcon.ACTIVITY);
    }

    /** Like buttons: a thumbs-up that turns red once liked. */
    private static final Set<String> LIKE_IDS = new HashSet<>(Arrays.asList(
            "row_feed_button_like", "clips_ufi_like_button"));

    /** Photos and videos framed by a sunken edge. */
    private static final Set<String> MEDIA_IDS = new HashSet<>(Arrays.asList(
            "media_group", "carousel_media_group", "row_feed_photo_imageview",
            "clips_viewer_video_layout", "clips_video_container", "reel_viewer_media_layout",
            // Search and profile grid tiles
            "explore_image_view_item", "image_button", "media_image_button",
            "grid_image_1", "grid_image_2", "grid_image_3"));

    /** Message and comment boxes that become white sunken fields. */
    private static final Set<String> FIELD_IDS = new HashSet<>(Arrays.asList(
            "reel_viewer_message_composer", "comment_composer_text_parent",
            "row_thread_composer_edittext", "action_bar_search_edit_text", "row_search_edit_text",
            "search_bar_container", "direct_search_bar_container"));

    private static final Set<View> watchedRoots = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<View, Long> lastScan = new WeakHashMap<>();
    private static final Map<Integer, String> idNames = new java.util.HashMap<>();

    private Win95Skinner() {
    }

    /** What the skin found on screen, for Help > Skin report. */
    static final StringBuilder report = new StringBuilder();
    private static int scans;

    static void watch(Activity activity) {
        try {
            View content = activity.findViewById(android.R.id.content);
            if (content == null || watchedRoots.contains(content)) return;
            watchedRoots.add(content);
            ViewTreeObserver observer = content.getViewTreeObserver();
            observer.addOnGlobalLayoutListener(() -> requestScan(content));
            // Paging between reels and scrolling the feed bind new rows without a layout pass
            // of the root, so scrolls ask for a scan too.
            observer.addOnScrollChangedListener(() -> requestScan(content));
            scan(content, 0, TOP);
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 skinner failed: ", ex);
        }
    }

    private static final Set<View> pending = Collections.newSetFromMap(new WeakHashMap<>());

    /**
     * Scans at most every {@link #MIN_SCAN_INTERVAL_MS}. A request inside that window is not
     * dropped: one scan is queued for the end of the window, so the last change is always
     * picked up.
     */
    private static void requestScan(View content) {
        if (!content.isAttachedToWindow()) return;
        long now = SystemClock.uptimeMillis();
        Long last = lastScan.get(content);
        long wait = last == null ? 0 : MIN_SCAN_INTERVAL_MS - (now - last);
        if (wait <= 0) {
            runScan(content);
        } else if (pending.add(content)) {
            content.postDelayed(() -> {
                pending.remove(content);
                if (content.isAttachedToWindow()) runScan(content);
            }, wait);
        }
    }

    private static void runScan(View content) {
        lastScan.put(content, SystemClock.uptimeMillis());
        scans++;
        scan(content, 0, TOP);
    }

    static String scanCount() {
        return String.valueOf(scans);
    }

    /** Where in the screen the scan currently is. */
    private static final class Where {
        final String actionBar;
        final boolean inTabs;
        final boolean inProfileActions;
        final boolean centered;
        /** Inside the story viewer: "story", its "header", or its message "composer". */
        String story;
        /** Inside the story thumbnails at the top of the feed. */
        boolean tray;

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
            "action_bar_textview_title", "action_bar_title_textview", "action_bar_title_view",
            "igds_action_bar_title", "title_logo", "action_bar_nav_logo", "wordmark_logo"));

    /** Bottom sheets and action sheets: raised silver windows. */
    private static final Set<String> SHEET_IDS = new HashSet<>(Arrays.asList(
            "bottom_sheet_container_view", "action_sheet_container"));

    /** Sheet titles shown as navy title bars. */
    private static final Set<String> SHEET_TITLE_IDS = new HashSet<>(Arrays.asList(
            "bottom_sheet_header_title", "action_sheet_header_text_view"));

    /** Magnifying glasses in search fields. */
    private static final Set<String> SEARCH_GLYPH_IDS = new HashSet<>(Arrays.asList(
            "search_bar_glyph", "search_icon", "search_mag_icon", "row_search_icon"));

    private static final Set<String> TAB_IDS = new HashSet<>(Arrays.asList(
            "feed_tab", "clips_tab", "direct_tab", "search_tab", "profile_tab", "creation_tab",
            "news_tab"));

    private static final Set<String> FOLLOW_BUTTON_IDS = new HashSet<>(Arrays.asList(
            "profile_header_follow_button", "profile_header_user_action_follow_button",
            "follow_button", "row_profile_header_button_chaining"));

    private static void scan(View view, int depth, Where where) {
        if (depth > MAX_DEPTH || view.getVisibility() == View.GONE) return;
        try {
            String id = idName(view);
            String cls = view.getClass().getName();
            String actionBar = where.actionBar;
            boolean inTabs = where.inTabs;
            boolean inProfileActions = where.inProfileActions;
            boolean centered = where.centered;
            String story = where.story;
            boolean tray = where.tray || "reels_tray_container".equals(id);
            if (id != null && SHEET_IDS.contains(id) && !(view.getBackground() instanceof BevelDrawable)
                    && isPanelSized(view)) {
                // Sheets and menus become raised windows.
                view.setBackgroundTintList(null);
                view.setBackground(new BevelDrawable(BevelDrawable.RAISED, Win95.SILVER, density(view)));
            }
            if (id != null && SHEET_TITLE_IDS.contains(id) && view instanceof TextView) {
                titleBar((TextView) view);
            }
            if (id != null && SEARCH_GLYPH_IDS.contains(id) && view instanceof ImageView) {
                icon((ImageView) view, PixelIcon.SEARCH);
            }
            if ("reel_viewer_media_container".equals(id) || "reel_viewer_content_layout".equals(id)) {
                if (story == null) story = "story";
            } else if ("reel_viewer_header_container".equals(id)) {
                story = "header";
                // The mockup's story window: a silver title row above the photo.
                if (!(view.getBackground() instanceof EtchedDrawable)) {
                    view.setBackground(new EtchedDrawable(density(view), false));
                }
            } else if ("reel_viewer_message_composer_container".equals(id)) {
                story = "composer";
                if (!(view.getBackground() instanceof EtchedDrawable)) {
                    view.setBackground(new EtchedDrawable(density(view), true));
                }
            }
            if ("reel_viewer_progress_bar".equals(id)) blackProgress(view);
            if ("reels_tray_container".equals(id)
                    && !(view.getBackground() instanceof EtchedDrawable)) {
                // Etched rule under the story thumbnails.
                view.setBackground(new EtchedDrawable(density(view), false));
            }
            if ("row_divider".equals(id)) view.setBackgroundColor(Win95.DARK);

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
                if (id != null && id.startsWith("profile_header_familiar_") && id.endsWith("_value")) {
                    bold((TextView) view);
                }
                if ("row_feed_photo_profile_name".equals(id)) bold((TextView) view);
                if ("header".equals(story) || "composer".equals(story)) {
                    // White-on-photo text now sits on silver.
                    TextView text = (TextView) view;
                    if (text.getCurrentTextColor() != Win95.BLACK) {
                        text.setTextColor(Win95.BLACK);
                        text.setHintTextColor(Win95.DARK);
                        text.setShadowLayer(0, 0, 0, 0);
                    }
                }
            }

            // Titles sit centered in the top bar, in bold, like "Video" and the username in the mockup.
            if (!centered && id != null && TITLE_IDS.contains(id) && actionBar != null) {
                centerInBar(view);
                centered = true;
            }

            if (SquareAvatar.isAvatar(view) || SquareAvatar.isRoundPicture(view)) {
                squareAvatar((ImageView) view, tray);
            } else if (isRoundButton(view)) {
                // Round share-sheet buttons ("Copy link", "SMS") become square buttons.
                bevelButton(view, 4, true);
                if (view instanceof ImageView) ((ImageView) view).setImageTintList(
                        android.content.res.ColorStateList.valueOf(Win95.BLACK));
            }
            if ("gradient_spinner".equals(id) || cls.endsWith(".GradientSpinner")) {
                hideRing(view);
            }
            whitePanelToSilver(view);
            if ("igds_prism_chip_label".equals(id) && view.getParent() instanceof View) {
                // Search's topic chips ("For you", "NBA"): square buttons, the chosen one pressed in.
                chip((View) view.getParent());
            } else if ("settings_background".equals(id)) {
                chip(view);
            } else if ("action_bar_search_edit_text".equals(id) && view instanceof TextView) {
                searchGlyph((TextView) view);
            } else if ("explore_action_bar_secondary_button_stub".equals(id) && view instanceof ImageView) {
                icon((ImageView) view, PixelIcon.SAVE);
            } else if ("button".equals(id) && "button_container".equals(parentId(view))) {
                // The share sheet's "Add to story", "Copy link", "SMS" row.
                shareButton(view);
            }
            if (isGridTile(view, id, cls)) {
                tileFrame(view);
            }
            if ("clips_ufi_component".equals(id)) {
                ReelsUfi.update(view);
            }
            if ("main_feed_action_bar".equals(actionBar) && view instanceof TextView
                    && "Home".contentEquals(((TextView) view).getText())) {
                // The mockup's home window is titled "Instagram".
                ((TextView) view).setText("Instagram");
            }
            if (id != null && MEDIA_IDS.contains(id)) {
                frame(view, BevelDrawable.SUNKEN);
            }
            if (id != null && LOGO_IDS.contains(id) && view instanceof ImageView) {
                wordmark((ImageView) view);
            }

            String tab = tabOf(view, id);
            if (tab != null) {
                if (ICONS.containsKey(tab) && view instanceof ImageView) {
                    icon((ImageView) view, ICONS.get(tab));
                }
            } else if ("action_bar_button_back".equals(id) && view instanceof ImageView) {
                backButton((ImageView) view, actionBar);
            } else if (story != null && view instanceof ImageView && view.isClickable()
                    && !SquareAvatar.isAvatar(view) && storyIcon(id) != null) {
                ImageView image = (ImageView) view;
                String name = storyIcon(id);
                if (PixelIcon.LIKE.equals(name)) likeIcon(image);
                else icon(image, name);
                if ("header".equals(story)) bevelButton(view, 4, true);
            } else if (id != null && LIKE_IDS.contains(id)) {
                ImageView target = iconView(view);
                if (target != null) likeIcon(target);
                // Small square buttons under the photo, like the mockup.
                if (id.startsWith("row_feed")) bevelButton(view, 0, true);
            } else if (id != null && ICONS.containsKey(id)) {
                ImageView target = iconView(view);
                if (target != null) icon(target, ICONS.get(id));
                if (id.startsWith("row_feed_button_options")) {
                    bevelButton(view, 4);
                } else if (id.startsWith("row_feed")) {
                    bevelButton(view, 0, true);
                } else if (actionBar != null) {
                    bevelButton(view, 2);
                }
            } else if ("row_feed_button_save".equals(id)) {
                // Plain bookmark, no button edge, like the mockup.
                if (view.getBackground() instanceof ButtonBackground) view.setBackground(null);
                ImageView target = iconView(view);
                if (target != null) stateIcon(target, StateIcon.FILLED, PixelIcon.SAVE, PixelIcon.SAVED);
                downloadIcon(view);
            } else if (id != null && FIELD_IDS.contains(id)) {
                sunkenField(view);
            } else if (id != null && POST_BUTTON_IDS.contains(id)) {
                bevelButton(view, 3);
            } else if (id != null && FOLLOW_BUTTON_IDS.contains(id)) {
                bevelButton(view, 0);
                IgdsButtons.clearFill(view);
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
                IgdsButtons.clearFill(view);
                if (view instanceof TextView) ((TextView) view).setTextColor(Win95.BLACK);
            } else if (view instanceof EditText) {
                View host = fieldHost(view);
                if (host != view && view.getBackground() instanceof FieldBackground) {
                    view.setBackground(null);
                }
                sunkenField(host);
            } else if ((actionBar != null || inProfileActions)
                    && view instanceof ImageView && view.isClickable()) {
                if ("main_feed_action_bar".equals(actionBar)) homeBarIcon((ImageView) view);
                String holder = parentId(view);
                if ("direct_inbox_action_bar".equals(actionBar) && holder != null
                        && holder.endsWith("end_action_buttons")) {
                    // The DM inbox's only end button writes a new message.
                    icon((ImageView) view, PixelIcon.MESSAGES);
                }
                // Small square buttons, like the mockup's "+" box, not full-height slabs.
                bevelButton(view, inProfileActions ? 0 : 4, !inProfileActions);
            } else if (inTabs && !tabs && view.isClickable()) {
                bevelButton(view, 2);
            } else if (isVerticalList(cls) && Win95.hasScrollbars(view.getContext())) {
                Win95Scrollbars.skinIfScrollable(view);
            }

            if (view instanceof ViewGroup && !(view instanceof Win95Frame.GlyphView)) {
                Where inner = new Where(actionBar, inTabs, inProfileActions, centered);
                inner.story = story;
                inner.tray = tray;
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
            bold(text);
        }
    }

    /**
     * Some screens (the DM inbox, sheets) paint large white panels with a fixed color rather
     * than a theme color; those become silver like the rest of the window.
     */
    private static final Map<Drawable, Boolean> whiteChecked = new WeakHashMap<>();

    private static void whitePanelToSilver(View view) {
        if (view instanceof EditText) return;
        Drawable background = view.getBackground();
        if (background == null || background instanceof BevelDrawable
                || background instanceof EtchedDrawable || background instanceof ButtonBackground) return;
        int screen = view.getResources().getDisplayMetrics().widthPixels;
        if (view.getWidth() < screen / 2 || view.getHeight() < 40 * density(view)) return;
        boolean white;
        if (background instanceof android.graphics.drawable.ColorDrawable) {
            white = ((android.graphics.drawable.ColorDrawable) background).getColor() == Win95.WHITE;
        } else {
            Boolean known = whiteChecked.get(background);
            if (known == null) {
                known = isSolidWhite(background);
                whiteChecked.put(background, known);
            }
            white = known;
        }
        if (white) view.setBackgroundColor(Win95.SILVER);
    }

    /** Whether a drawable paints plain opaque white, checked by drawing it small. */
    private static boolean isSolidWhite(Drawable drawable) {
        try {
            int size = 8;
            android.graphics.Bitmap probe = android.graphics.Bitmap.createBitmap(
                    size, size, android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Rect saved = new android.graphics.Rect(drawable.getBounds());
            drawable.setBounds(0, 0, size, size);
            drawable.draw(new android.graphics.Canvas(probe));
            drawable.setBounds(saved);
            // Center pixels only: rounded corners stay see-through.
            boolean white = true;
            for (int y = 2; y < 6 && white; y++) {
                for (int x = 2; x < 6; x++) {
                    if (probe.getPixel(x, y) != Win95.WHITE) {
                        white = false;
                        break;
                    }
                }
            }
            probe.recycle();
            return white;
        } catch (Exception ex) {
            return false;
        }
    }

    /** A small clickable circle, like the share sheet's "Copy link" and "SMS" buttons. */
    private static boolean isRoundButton(View view) {
        if (!view.isClickable() || view.getBackground() instanceof ButtonBackground) return false;
        float density = density(view);
        int w = view.getWidth();
        int h = view.getHeight();
        if (w < 32 * density || w > 80 * density || Math.abs(w - h) > 2 * density) return false;
        Drawable background = view.getBackground();
        if (background instanceof android.graphics.drawable.GradientDrawable) {
            android.graphics.drawable.GradientDrawable g = (android.graphics.drawable.GradientDrawable) background;
            if (android.os.Build.VERSION.SDK_INT >= 24
                    && g.getShape() == android.graphics.drawable.GradientDrawable.OVAL) return true;
            if (android.os.Build.VERSION.SDK_INT >= 24 && g.getCornerRadius() >= w / 2f - density) return true;
        }
        return SquareAvatar.hasRoundOutline(view);
    }

    private static String parentId(View view) {
        return view.getParent() instanceof View ? idName((View) view.getParent()) : null;
    }

    /**
     * A cell of the Search grid: photo tiles, video tiles, and anything else the grid lays out
     * narrower than a row (the tall reel tiles).
     */
    private static boolean isGridTile(View view, String id, String cls) {
        if ("grid_card_layout_container".equals(id) || cls.endsWith(".FixedAspectRatioVideoLayout")) {
            return true;
        }
        if (!(view.getParent() instanceof View)) return false;
        View parent = (View) view.getParent();
        return parent.getClass().getName().endsWith(".DiscoveryRecyclerView")
                && parent.getWidth() > 0 && view.getWidth() < parent.getWidth() * 0.7f
                && view.getHeight() > 60 * density(view);
    }

    /** The mockup's photo frame, drawn over the tile so the grid's layout is untouched. */
    private static void tileFrame(View tile) {
        if (tile.getForeground() instanceof TileFrame) return;
        tile.setForeground(new TileFrame(density(tile)));
    }

    /** A topic chip: square raised button, sunk with the dotted fill while it is the chosen one. */
    private static void chip(View chip) {
        if (chip.getBackground() instanceof ButtonBackground) return;
        if (chip.getClipToOutline()) chip.setClipToOutline(false);
        bevelButton(chip, 0);
    }

    /** The magnifier inside Search's field becomes the pixel one from the tab bar. */
    private static void searchGlyph(TextView field) {
        Drawable[] relative = field.getCompoundDrawablesRelative();
        Drawable[] absolute = field.getCompoundDrawables();
        boolean isRelative = relative[0] != null;
        Drawable start = isRelative ? relative[0] : absolute[0];
        if (start == null || start instanceof PixelIcon) return;
        PixelIcon glyph = new PixelIcon(PixelIcon.SEARCH, density(field));
        int size = Math.max(start.getBounds().width(), start.getBounds().height());
        if (size <= 0) size = glyph.getIntrinsicWidth();
        glyph.setBounds(0, 0, size, size);
        if (isRelative) {
            field.setCompoundDrawablesRelative(glyph, relative[1], relative[2], relative[3]);
        } else {
            field.setCompoundDrawables(glyph, absolute[1], absolute[2], absolute[3]);
        }
    }

    /**
     * The share sheet's round "Add to story", "Copy link", "SMS" and app buttons. Their circles
     * become squares, keeping their colors, with a raised edge; plain white ones turn silver.
     */
    private static void shareButton(View view) {
        if (view.getClipToOutline()) view.setClipToOutline(false);
        if (view.getOutlineProvider() != android.view.ViewOutlineProvider.BOUNDS) {
            view.setOutlineProvider(android.view.ViewOutlineProvider.BOUNDS);
        }
        // Instagram binds these again as the sheet scrolls, so this runs on every scan.
        boolean shaped = !(view.getBackground() instanceof ButtonBackground)
                && squareShapes(view.getBackground());
        if (view instanceof ImageView) shaped |= squareShapes(((ImageView) view).getDrawable());
        if (shaped) {
            if (!(view.getForeground() instanceof BevelDrawable)) {
                view.setForeground(BevelDrawable.frame(BevelDrawable.RAISED, density(view)));
            }
        } else {
            // Not a shape Android can square: a plain silver button behind the icon instead.
            bevelButton(view, 0, true);
        }
    }

    /**
     * Turns round shape drawables (circles, pills) into plain rectangles, looking inside layers
     * and wrappers. White fills become silver. Returns whether any shape was found, squared now
     * or before.
     */
    private static boolean squareShapes(Drawable drawable) {
        return squareShapes(drawable, 0);
    }

    private static boolean squareShapes(Drawable drawable, int depth) {
        if (drawable == null || depth > 4) return false;
        boolean found = false;
        if (drawable instanceof android.graphics.drawable.GradientDrawable) {
            android.graphics.drawable.GradientDrawable shape = (android.graphics.drawable.GradientDrawable) drawable;
            found = true;
            boolean round = android.os.Build.VERSION.SDK_INT < 24
                    || shape.getShape() != android.graphics.drawable.GradientDrawable.RECTANGLE
                    || shape.getCornerRadius() != 0f || shape.getCornerRadii() != null;
            boolean white = android.os.Build.VERSION.SDK_INT >= 24 && shape.getColor() != null
                    && shape.getColor().getDefaultColor() == Win95.WHITE;
            if (round || white) {
                shape.mutate();
                shape.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
                shape.setCornerRadius(0f);
                if (white) shape.setColor(Win95.SILVER);
                shape.invalidateSelf();
            }
        } else if (drawable instanceof android.graphics.drawable.ShapeDrawable) {
            android.graphics.drawable.ShapeDrawable shape = (android.graphics.drawable.ShapeDrawable) drawable;
            found = true;
            // Ovals and rounded rectangles are both RectShape subclasses.
            if (shape.getShape() != null
                    && shape.getShape().getClass() != android.graphics.drawable.shapes.RectShape.class) {
                shape.setShape(new android.graphics.drawable.shapes.RectShape());
                shape.invalidateSelf();
            }
        } else if (drawable instanceof android.graphics.drawable.LayerDrawable) {
            android.graphics.drawable.LayerDrawable layers = (android.graphics.drawable.LayerDrawable) drawable;
            for (int i = 0; i < layers.getNumberOfLayers(); i++) {
                found |= squareShapes(layers.getDrawable(i), depth + 1);
            }
        } else if (android.os.Build.VERSION.SDK_INT >= 23
                && drawable instanceof android.graphics.drawable.DrawableWrapper) {
            found = squareShapes(((android.graphics.drawable.DrawableWrapper) drawable).getDrawable(), depth + 1);
        } else if (drawable instanceof android.graphics.drawable.DrawableContainer
                && drawable.getCurrent() != drawable) {
            found = squareShapes(drawable.getCurrent(), depth + 1);
        }
        return found;
    }

    private static void bold(TextView text) {
        android.graphics.Typeface face = text.getTypeface();
        if (face == null || !face.isBold()) {
            text.setTypeface(face, android.graphics.Typeface.BOLD);
        }
    }

    private static final Map<View, Drawable> originalBack = new WeakHashMap<>();

    /**
     * The back arrow becomes a beveled "Back" button, like the mockup's toolbar. Some top bars
     * place their title from the arrow's width; if the button ends up away from the left
     * edge, the arrow comes back.
     */
    private static void backButton(ImageView view, String actionBar) {
        if (view.getDrawable() instanceof LabelDrawable) {
            View bar = barOf(view);
            if (bar != null && bar.getWidth() > 0 && view.getWidth() > 0) {
                int[] barPos = new int[2];
                int[] pos = new int[2];
                bar.getLocationInWindow(barPos);
                view.getLocationInWindow(pos);
                if (pos[0] - barPos[0] > bar.getWidth() / 4) {
                    Drawable original = originalBack.get(view);
                    view.setImageDrawable(original);
                    view.setTag(TAG_NO_LABEL);
                }
            }
            return;
        }
        if (TAG_NO_LABEL.equals(view.getTag()) || "direct_thread_header".equals(actionBar)) {
            bevelButton(view, 4);
            return;
        }
        originalBack.put(view, view.getDrawable());
        view.setImageDrawable(new LabelDrawable("Back", density(view)));
        view.setScaleType(ImageView.ScaleType.CENTER);
        bevelButton(view, 4);
        view.setImageTintList(null);
    }

    private static final String TAG_NO_LABEL = "piko_win95_no_label";

    private static View barOf(View view) {
        View bar = view;
        while (bar.getParent() instanceof View) {
            bar = (View) bar.getParent();
            String name = idName(bar);
            if (name != null && ACTION_BAR_IDS.contains(name)) return bar;
        }
        return null;
    }

    /** The tab a bottom-bar icon belongs to, or null if the view is not a tab icon. */
    private static String tabOf(View view, String id) {
        if (!(view instanceof ImageView)) return null;
        if (id != null && !"tab_icon".equals(id) && !"tab_icon_in_new".equals(id)) {
            return TAB_IDS.contains(id) ? id : null;
        }
        View parent = view;
        for (int i = 0; i < 4 && parent.getParent() instanceof View; i++) {
            parent = (View) parent.getParent();
            String name = idName(parent);
            if (name != null && TAB_IDS.contains(name)) return name;
        }
        return null;
    }

    /** The image inside a button, or the button itself if it is an image. */
    private static ImageView iconView(View view) {
        if (view instanceof ImageView) return (ImageView) view;
        if (!(view instanceof ViewGroup)) return null;
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof ImageView && child.getVisibility() == View.VISIBLE) {
                return (ImageView) child;
            }
        }
        for (int i = 0; i < group.getChildCount(); i++) {
            ImageView inner = iconView(group.getChildAt(i));
            if (inner != null) return inner;
        }
        return null;
    }

    /**
     * Shows a pixel icon on a view. Instagram sets its icons again whenever it binds a post,
     * so the pixel icon goes on top as the view's foreground and Instagram's own icon is
     * faded out underneath, where its re-binding no longer shows.
     */
    private static void icon(ImageView view, String name) {
        Drawable current = view.getForeground();
        if (!(current instanceof PixelIcon && ((PixelIcon) current).name.equals(name))) {
            view.setForeground(new PixelIcon(name, density(view)));
        }
        hideImage(view);
    }

    /** The thumbs-up, red once Instagram shows the post as liked. */
    private static void likeIcon(ImageView view) {
        stateIcon(view, StateIcon.RED, PixelIcon.LIKE, PixelIcon.LIKED);
    }

    private static void stateIcon(ImageView view, int mode, String off, String on) {
        Drawable current = view.getForeground();
        if (!(current instanceof StateIcon && ((StateIcon) current).isMode(mode))) {
            view.setForeground(new StateIcon(view, mode, off, on, density(view)));
        }
        hideImage(view);
    }

    private static void hideImage(ImageView view) {
        if (view.getImageAlpha() != 0) view.setImageAlpha(0);
    }

    /** piko's download button sits beside the bookmark, with no id of its own. */
    private static void downloadIcon(View save) {
        if (!(save.getParent() instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) save.getParent();
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child != save && child instanceof ImageView && child.getId() == View.NO_ID
                    && child.isClickable()) {
                icon((ImageView) child, PixelIcon.DOWNLOAD);
            }
        }
    }

    /**
     * The home top bar's buttons have no telling ids: the one left of center creates a post,
     * the one right of it opens notifications.
     */
    private static void homeBarIcon(ImageView view) {
        if (view.getForeground() instanceof PixelIcon || view.getWidth() == 0) return;
        View bar = barOf(view);
        if (bar == null || bar.getWidth() == 0) return;
        int[] barPos = new int[2];
        int[] pos = new int[2];
        bar.getLocationInWindow(barPos);
        view.getLocationInWindow(pos);
        boolean left = pos[0] + view.getWidth() / 2 < barPos[0] + bar.getWidth() / 2;
        icon(view, left ? PixelIcon.CREATE : PixelIcon.ACTIVITY);
    }

    /** "Instagram" in bold pixel type in place of the wordmark. */
    private static void wordmark(ImageView view) {
        if (view.getDrawable() instanceof LabelDrawable) return;
        view.setImageDrawable(new LabelDrawable("Instagram", density(view), 22, true));
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setImageTintList(null);
    }

    /** Square, framed: raised like a photo card in the story tray, sunken elsewhere. */
    private static void squareAvatar(ImageView view, boolean raised) {
        SquareAvatar.apply(view);
        float density = density(view);
        if (view.getWidth() >= 28 * density && !(view.getForeground() instanceof BevelDrawable)) {
            view.setForeground(BevelDrawable.frame(
                    raised ? BevelDrawable.RAISED : BevelDrawable.SUNKEN, density));
        }
    }

    private static final Object TAG_HIDDEN_RING = new Object();

    /**
     * The colorful story ring. Instagram animates its alpha and visibility, so it is drawn
     * through a fully transparent layer instead, which Instagram never touches.
     */
    private static void hideRing(View ring) {
        if (ring.getTag() == TAG_HIDDEN_RING && ring.getLayerType() == View.LAYER_TYPE_HARDWARE) return;
        android.graphics.Paint clear = new android.graphics.Paint();
        clear.setAlpha(0);
        ring.setLayerType(View.LAYER_TYPE_HARDWARE, clear);
        ring.setTag(TAG_HIDDEN_RING);
        ring.invalidate();
    }

    /**
     * A sheet's outer container can span the whole screen, see-through above the sheet so
     * the post shows behind it; painting that would hide the post. Only panels shorter than
     * the screen are painted.
     */
    private static boolean isPanelSized(View view) {
        int screen = view.getResources().getDisplayMetrics().heightPixels;
        return view.getHeight() > 0 && view.getHeight() < screen * 0.8f;
    }

    /** A sheet's title as a navy title bar with white bold text. */
    private static void titleBar(TextView title) {
        if (title.getBackground() instanceof android.graphics.drawable.GradientDrawable) return;
        title.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Win95.NAVY, Win95.TITLE_GRADIENT_END}));
        title.setTextColor(Win95.WHITE);
        bold(title);
        int pad = Math.round(6 * density(title));
        title.setPadding(pad, pad / 2, pad, pad / 2);
    }

    /** A bevel drawn over the view's edges, without changing its size. */
    private static void frame(View view, int style) {
        if (view.getForeground() instanceof BevelDrawable) return;
        view.setForeground(BevelDrawable.frame(style, density(view)));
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
        return height >= 20 * density && height <= 64 * density && view.getWidth() > height;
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
        bevelButton(view, insetDp, false);
    }

    private static void bevelButton(View view, int insetDp, boolean square) {
        if (view.getBackground() instanceof ButtonBackground) return;
        float density = view.getResources().getDisplayMetrics().density;
        // Instagram tints its button backgrounds, which would wash out the bevel.
        view.setBackgroundTintList(null);
        view.setBackground(new ButtonBackground(density, Math.round(insetDp * density), square));
    }

    /**
     * The box a text field sits in. Login and form fields put the edit text inside a rounded
     * box that also holds a floating label; the sunken edge goes on that box so it does not
     * run through the label.
     */
    private static View fieldHost(View edit) {
        View host = edit;
        for (int i = 0; i < 2 && host.getParent() instanceof ViewGroup; i++) {
            View parent = (View) host.getParent();
            if (parent.getHeight() > edit.getHeight() * 3 || parent.getWidth() > edit.getWidth() * 1.4f) break;
            host = parent;
            if (parent.getBackground() != null) return parent;
        }
        return edit;
    }

    /** Pixel icon for a story viewer button, or null to leave it as it is. */
    private static String storyIcon(String id) {
        if (id == null) return null;
        if (id.contains("overflow") || id.contains("more")) return PixelIcon.MORE;
        if (id.contains("close") || id.contains("dismiss") || id.contains("exit")) return PixelIcon.CLOSE;
        if (id.contains("like")) return PixelIcon.LIKE;
        if (id.contains("send") || id.contains("share")) return PixelIcon.SHARE;
        return null;
    }

    /** The story progress bar is white for photos; inverted, it reads black on silver. */
    private static void blackProgress(View view) {
        if (view.getLayerType() == View.LAYER_TYPE_HARDWARE && view.getTag() == TAG_INVERTED) return;
        android.graphics.Paint paint = new android.graphics.Paint();
        paint.setColorFilter(new android.graphics.ColorMatrixColorFilter(new float[]{
                -1, 0, 0, 0, 255,
                0, -1, 0, 0, 255,
                0, 0, -1, 0, 255,
                0, 0, 0, 1, 0}));
        view.setLayerType(View.LAYER_TYPE_HARDWARE, paint);
        view.setTag(TAG_INVERTED);
    }

    private static final Object TAG_INVERTED = new Object();

    private static void sunkenField(View view) {
        if (view.getBackground() instanceof FieldBackground) return;
        float density = view.getResources().getDisplayMetrics().density;
        view.setBackgroundTintList(null);
        view.setBackground(new FieldBackground(density));
    }

    static final class ButtonBackground extends StateListDrawable {
        ButtonBackground(float density, float inset) {
            this(density, inset, false);
        }

        ButtonBackground(float density, float inset, boolean square) {
            BevelDrawable.addButtonStates(this, density, inset, square);
        }

        // Instagram re-tints its buttons after binding them, which washed the bevel out white.
        @Override
        public void setTintList(android.content.res.ColorStateList tint) {
        }

        @Override
        public void setTintMode(android.graphics.PorterDuff.Mode tintMode) {
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) {
        }
    }

    static final class FieldBackground extends BevelDrawable {
        FieldBackground(float density) {
            super(BevelDrawable.SUNKEN, Win95.WHITE, density);
        }
    }
}
