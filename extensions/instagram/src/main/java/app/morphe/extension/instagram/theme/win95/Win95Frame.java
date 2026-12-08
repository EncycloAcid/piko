/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.theme.win95;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.SpannableString;
import android.text.style.UnderlineSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import app.morphe.extension.shared.Logger;

/**
 * The "Instagram.exe" window: desktop strip under the status bar, a navy title bar with
 * minimize, maximize and close, and a File/Edit/View/Options/Help menu bar. Instagram's
 * own content view sits below it and receives window insets with the top already used.
 */
@SuppressLint("ViewConstructor")
public final class Win95Frame extends LinearLayout {
    static final Typeface FONT = Typeface.create("sans-serif", Typeface.NORMAL);
    static final Typeface FONT_BOLD = Typeface.create("sans-serif", Typeface.BOLD);

    private final Activity activity;
    private final float density;
    private final LinearLayout header;
    private View content;
    private final View window;
    private final BevelDrawable edgeBevel;
    private PopupWindow openMenu;
    /** Status bar height that Instagram pads its content by; hidden under the header. */
    private int overlap;

    public Win95Frame(Activity activity) {
        super(activity);
        this.activity = activity;
        this.density = getResources().getDisplayMetrics().density;
        setOrientation(VERTICAL);
        setClipChildren(false);

        header = new LinearLayout(activity);
        header.setOrientation(VERTICAL);

        LinearLayout window = new LinearLayout(activity);
        this.window = window;
        window.setOrientation(VERTICAL);
        window.setBackground(new BevelDrawable(BevelDrawable.RAISED, Win95.SILVER, density));
        int border = dp(3);
        window.setPadding(border, border, border, dp(1));
        window.addView(buildTitleBar(), new LayoutParams(LayoutParams.MATCH_PARENT, dp(26)));
        window.addView(buildMenuBar(), new LayoutParams(LayoutParams.MATCH_PARENT, dp(30)));
        header.addView(window, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        addView(header, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        // Draw above the content, which overlaps the header by the status bar height.
        header.setOutlineProvider(null);
        header.setTranslationZ(1f);
        // Holding the desktop strip shows or hides the classic title and menu bars.
        header.setOnLongClickListener(v -> {
            Win95.setTitleBar(activity, !Win95.hasTitleBar(activity));
            return true;
        });

        edgeBevel = BevelDrawable.frame(BevelDrawable.RAISED, density);
        setBackgroundColor(Win95.SILVER);
        setWillNotDraw(false);
        refresh();
    }

    /** Width of the window's raised outer edge around Instagram's content. */
    private int borderWidth() {
        return window.getVisibility() == VISIBLE ? 0 : dp(3);
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if (borderWidth() == 0) return;
        // Over everything, so the frame stays crisp above Instagram's content edges.
        edgeBevel.setBounds(0, header.getMeasuredHeight(), getWidth(), getHeight());
        edgeBevel.draw(canvas);
    }

    void setContent(View view) {
        content = view;
        addView(view, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
    }

    void refresh() {
        header.setBackgroundColor(Win95.desktopColor(activity));
        int visibility = Win95.hasTitleBar(activity) ? VISIBLE : GONE;
        if (window.getVisibility() != visibility) {
            window.setVisibility(visibility);
            requestLayout();
            invalidate();
        }
    }

    int dp(float value) {
        return Math.round(value * density);
    }

    // region insets

    /**
     * Instagram pads its own content by the status bar height, reading the root insets rather
     * than the ones it is handed. So the header takes the status bar area, and the content is
     * pulled up by the same amount to tuck that padding under the header.
     */
    @Override
    @SuppressWarnings("deprecation")
    public WindowInsets dispatchApplyWindowInsets(WindowInsets insets) {
        int top;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            top = insets.getInsets(WindowInsets.Type.statusBars()
                    | WindowInsets.Type.displayCutout()).top;
        } else {
            top = insets.getSystemWindowInsetTop();
        }
        header.setPadding(0, top, 0, 0);
        if (top != overlap) {
            overlap = top;
            requestLayout();
        }
        if (content != null) content.dispatchApplyWindowInsets(insets);
        return insets;
    }

    /**
     * Header on top; content starts {@link #overlap} pixels above the header's bottom edge and
     * runs to the bottom. Done by hand because LinearLayout ignores negative margins when it
     * sizes a weighted child, which left a gap at the bottom.
     */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        header.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.AT_MOST));
        if (content != null) {
            int edge = borderWidth();
            int contentHeight = Math.max(0, height - contentTop() - 2 * edge);
            content.measure(MeasureSpec.makeMeasureSpec(Math.max(0, width - 2 * edge),
                            MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(contentHeight, MeasureSpec.EXACTLY));
        }
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int width = r - l;
        header.layout(0, 0, width, header.getMeasuredHeight());
        if (content != null) {
            int edge = borderWidth();
            int top = contentTop() + edge;
            content.layout(edge, top, width - edge, top + content.getMeasuredHeight());
        }
    }

    private int contentTop() {
        return Math.max(0, header.getMeasuredHeight() - overlap);
    }

    // endregion

    // region title bar

    private View buildTitleBar() {
        LinearLayout bar = new LinearLayout(activity);
        bar.setOrientation(HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Win95.NAVY, Win95.TITLE_GRADIENT_END}));
        bar.setPadding(dp(3), 0, dp(2), 0);

        try {
            ImageView icon = new ImageView(activity);
            Drawable appIcon = activity.getApplicationInfo().loadIcon(activity.getPackageManager());
            icon.setImageDrawable(appIcon);
            bar.addView(icon, new LayoutParams(dp(18), dp(18)));
        } catch (Exception ignored) {
        }

        TextView title = new TextView(activity);
        title.setText(windowTitle(activity));
        title.setTextColor(Win95.WHITE);
        title.setTypeface(FONT_BOLD);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setSingleLine(true);
        title.setPadding(dp(5), 0, 0, 0);
        bar.addView(title, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        bar.addView(captionButton(Glyph.MINIMIZE, v -> activity.moveTaskToBack(true)));
        bar.addView(captionButton(Glyph.MAXIMIZE,
                v -> Win95.setFullscreen(activity, !Win95.isFullscreen(activity))));
        View close = captionButton(Glyph.CLOSE, v -> confirmExit());
        ((LayoutParams) close.getLayoutParams()).leftMargin = dp(2);
        bar.addView(close);
        return bar;
    }

    static String windowTitle(Context context) {
        CharSequence label = context.getApplicationInfo().loadLabel(context.getPackageManager());
        return (label == null ? "Instagram" : label.toString()) + ".exe";
    }

    private View captionButton(int glyph, OnClickListener click) {
        GlyphView button = new GlyphView(activity, glyph);
        button.setBackground(BevelDrawable.button(density));
        button.setOnClickListener(click);
        button.setLayoutParams(new LayoutParams(dp(22), dp(20)));
        return button;
    }

    private void confirmExit() {
        Win95Dialog.show(activity, windowTitle(activity),
                "Are you sure you want to close " + windowTitle(activity) + "?",
                new String[]{"Yes", "No"},
                which -> {
                    if (which == 0) activity.finishAffinity();
                });
    }

    // endregion

    // region menu bar

    private View buildMenuBar() {
        LinearLayout bar = new LinearLayout(activity);
        bar.setOrientation(HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Win95.SILVER);
        bar.setPadding(dp(2), 0, 0, 0);
        String[] names = {"File", "Edit", "View", "Options", "Help"};
        for (String name : names) {
            TextView label = menuLabel(name);
            label.setOnClickListener(v -> showMenu(name, label));
            bar.addView(label, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));
        }
        return bar;
    }

    private TextView menuLabel(String name) {
        TextView label = new TextView(activity);
        SpannableString text = new SpannableString(name);
        text.setSpan(new UnderlineSpan(), 0, 1, 0);
        label.setText(text);
        label.setTextColor(Win95.BLACK);
        label.setTypeface(FONT);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        label.setGravity(Gravity.CENTER_VERTICAL);
        label.setPadding(dp(8), 0, dp(8), 0);
        return label;
    }

    private void showMenu(String name, TextView anchor) {
        try {
            if (openMenu != null) openMenu.dismiss();
            Win95Menu menu = new Win95Menu(activity);
            switch (name) {
                case "File":
                    menu.item("Refresh", true, false, activity::recreate);
                    menu.item("Minimize", true, false, () -> activity.moveTaskToBack(true));
                    menu.separator();
                    menu.item("Exit", true, false, this::confirmExit);
                    break;
                case "Edit":
                    menu.item("Undo", false, false, null);
                    menu.separator();
                    menu.item("Cut", false, false, null);
                    menu.item("Copy", false, false, null);
                    menu.item("Paste", false, false, null);
                    menu.separator();
                    menu.item("Select All", false, false, null);
                    break;
                case "View":
                    menu.item("Status Bar", true, !Win95.isFullscreen(activity),
                            () -> Win95.setFullscreen(activity, !Win95.isFullscreen(activity)));
                    menu.item("Refresh", true, false, activity::recreate);
                    break;
                case "Options":
                    menu.item("Restyle views", true, Win95.restylesViews(activity),
                            () -> Win95.setRestyleViews(activity, !Win95.restylesViews(activity)));
                    menu.item("Scrollbars", true, Win95.hasScrollbars(activity),
                            () -> Win95.setScrollbars(activity, !Win95.hasScrollbars(activity)));
                    menu.separator();
                    int current = Win95.desktopIndex(activity);
                    for (int i = 0; i < Win95.DESKTOP_NAMES.length; i++) {
                        int index = i;
                        menu.item("Desktop: " + Win95.DESKTOP_NAMES[i], true, i == current,
                                () -> Win95.setDesktop(activity, index));
                    }
                    break;
                default:
                    menu.item("Help Topics", true, false, () -> Win95Dialog.show(activity,
                            "Help", "Help is not available for this program.",
                            new String[]{"OK"}, null));
                    menu.item("Save screen layout", true, false, () ->
                            // After the menu closes, so the saved layout is the screen itself.
                            postDelayed(() -> LayoutReport.save(activity), 300));
                    menu.item("Skin report", true, false, () -> Win95Dialog.show(activity,
                            "Skin report",
                            "Scans: " + Win95Skinner.scanCount() + "\n" + ReelsUfi.lastNote
                                    + "\nAvatars:\n" + String.join("\n", SquareAvatar.notes),
                            new String[]{"OK"}, null));
                    menu.separator();
                    menu.item("About " + windowTitle(activity), true, false, this::showAbout);
                    break;
            }

            anchor.setBackgroundColor(Win95.NAVY);
            anchor.setTextColor(Win95.WHITE);
            PopupWindow popup = new PopupWindow(menu, ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, true);
            popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            popup.setOutsideTouchable(true);
            popup.setElevation(0);
            popup.setOnDismissListener(() -> {
                anchor.setBackgroundColor(Color.TRANSPARENT);
                anchor.setTextColor(Win95.BLACK);
                openMenu = null;
            });
            menu.setOnItemPicked(popup::dismiss);
            openMenu = popup;
            popup.showAsDropDown(anchor, 0, 0);
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 menu failed: ", ex);
        }
    }

    private void showAbout() {
        String version = "";
        try {
            version = activity.getPackageManager()
                    .getPackageInfo(activity.getPackageName(), 0).versionName;
        } catch (Exception ignored) {
        }
        Win95Dialog.show(activity, "About " + windowTitle(activity),
                windowTitle(activity) + "\nVersion " + version
                        + "\n\nWindows 95 skin by Piko.\nIt is now safe to scroll your feed.",
                new String[]{"OK"}, null);
    }

    // endregion

    // region glyphs

    static final class Glyph {
        static final int MINIMIZE = 0;
        static final int MAXIMIZE = 1;
        static final int CLOSE = 2;
    }

    /** Pixel-style caption glyphs, drawn so they stay crisp at any density. */
    static final class GlyphView extends View {
        private final int glyph;
        private final Paint paint = new Paint();
        private final float unit;

        GlyphView(Context context, int glyph) {
            super(context);
            this.glyph = glyph;
            this.unit = Math.max(1f, Math.round(context.getResources().getDisplayMetrics().density));
            paint.setColor(Win95.BLACK);
            setClickable(true);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            boolean handled = super.onTouchEvent(event);
            invalidate();
            return handled;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float shift = isPressed() ? unit : 0;
            float cx = getWidth() / 2f + shift;
            float cy = getHeight() / 2f + shift;
            float u = unit;
            switch (glyph) {
                case Glyph.MINIMIZE:
                    canvas.drawRect(cx - 3 * u, cy + 2 * u, cx + 3 * u, cy + 4 * u, paint);
                    break;
                case Glyph.MAXIMIZE:
                    paint.setStyle(Paint.Style.FILL);
                    canvas.drawRect(cx - 5 * u, cy - 5 * u, cx + 5 * u, cy - 3 * u, paint);
                    canvas.drawRect(cx - 5 * u, cy - 5 * u, cx - 4 * u, cy + 4 * u, paint);
                    canvas.drawRect(cx + 4 * u, cy - 5 * u, cx + 5 * u, cy + 4 * u, paint);
                    canvas.drawRect(cx - 5 * u, cy + 3 * u, cx + 5 * u, cy + 4 * u, paint);
                    break;
                default:
                    for (int i = -4; i <= 3; i++) {
                        canvas.drawRect(cx + i * u - u / 2, cy + i * u, cx + i * u + u * 1.5f,
                                cy + (i + 1) * u, paint);
                        canvas.drawRect(cx - (i + 1) * u - u / 2, cy + i * u, cx - (i + 1) * u + u * 1.5f,
                                cy + (i + 1) * u, paint);
                    }
                    break;
            }
        }
    }

    // endregion
}
