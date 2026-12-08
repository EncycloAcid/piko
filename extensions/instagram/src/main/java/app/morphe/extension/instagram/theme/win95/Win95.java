/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.theme.win95;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.TypedArray;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowInsetsController;

import app.morphe.extension.shared.Logger;

/**
 * Windows 95 skin: wraps every Instagram activity in an "Instagram.exe" window with a
 * title bar and a menu bar, paints the system bars as the desktop, and gives the bottom
 * tab bar beveled buttons. Colors come from the resource half of the patch.
 */
@SuppressWarnings("unused")
public final class Win95 {
    public static final int SILVER = 0xFFC0C0C0;
    public static final int LIGHT = 0xFFDFDFDF;
    public static final int DARK = 0xFF808080;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int BLACK = 0xFF000000;
    public static final int NAVY = 0xFF000080;
    public static final int TITLE_GRADIENT_END = 0xFF1084D0;

    static final String[] DESKTOP_NAMES = {"Teal", "Navy", "Black", "Maroon", "Olive", "Plum"};
    static final int[] DESKTOP_COLORS = {
            0xFF008080, 0xFF000080, 0xFF000000, 0xFF800000, 0xFF808000, 0xFF5B3A6B,
    };

    private static final String PREFS = "piko_win95";
    private static final String KEY_DESKTOP = "desktop";
    private static final String KEY_FULLSCREEN = "fullscreen";
    private static final String KEY_TITLE_BAR = "title_bar";
    private static final String KEY_SCROLLBARS = "scrollbars";
    private static final String KEY_RESTYLE = "restyle_views";
    private static final String[] TAB_BAR_IDS = {"tab_bar", "bottom_tab_bar"};

    private static boolean installed;

    private Win95() {
    }

    /** Called from InstagramAppShell.onCreate. */
    public static void install(Context context) {
        try {
            if (installed) return;
            Context app = context.getApplicationContext();
            if (!(app instanceof Application)) {
                if (context instanceof Application) app = context;
                else return;
            }
            ((Application) app).registerActivityLifecycleCallbacks(CALLBACKS);
            installed = true;
            squareCorners = restylesViews(app);
            installPixelFont(app);
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 install failed: ", ex);
        }
    }

    /**
     * Replaces Instagram's cached system night mask, so "System default" always means light:
     * the silver Windows 95 palette is a light theme.
     */
    public static int forceLightNightMask(int ignored) {
        return android.content.res.Configuration.UI_MODE_NIGHT_NO;
    }

    /** Square corners everywhere, like the controls of the time; off with "Restyle views". */
    private static volatile boolean squareCorners = true;

    /**
     * Replaces {@code canvas.drawOval} in Instagram's round photo drawable (profile pictures in
     * DMs, the share sheet, story tray and comments), so the photo is drawn square.
     */
    public static void drawRoundPhoto(android.graphics.Canvas canvas, android.graphics.RectF bounds,
                                      android.graphics.Paint paint) {
        if (squareCorners) canvas.drawRect(bounds, paint);
        else canvas.drawOval(bounds, paint);
    }

    /**
     * Each corner radius of Compose's rounded shapes (circles, pills, rounded cards and sheets)
     * passes through here before the outline is built: zero makes them plain rectangles.
     */
    public static float squareCorner(float radius) {
        return squareCorners ? 0f : radius;
    }

    private static final String KEY_FONT_INSTALLED = "font_installed";
    /** Same file piko's custom font feature reads; see FontStorage. */
    private static final String CUSTOM_FONT_FILE = "custom_font.ttf";

    /**
     * Puts the bundled pixel font in place as piko's custom font, once. A font the user picked
     * is never replaced, and if they remove this one it is not added back. Takes effect from
     * the next start if the font was already settled for this run.
     */
    private static void installPixelFont(Context context) {
        try {
            SharedPreferences prefs = prefs(context);
            if (prefs.getBoolean(KEY_FONT_INSTALLED, false)) return;
            java.io.File target = new java.io.File(context.getFilesDir(), CUSTOM_FONT_FILE);
            if (!target.exists()) {
                int id = context.getResources().getIdentifier(
                        "piko_win95_font", "raw", context.getPackageName());
                if (id == 0) return;
                java.io.File temp = new java.io.File(context.getFilesDir(), CUSTOM_FONT_FILE + ".tmp");
                try (java.io.InputStream in = context.getResources().openRawResource(id);
                     java.io.OutputStream out = new java.io.FileOutputStream(temp)) {
                    byte[] buffer = new byte[16 * 1024];
                    int read;
                    while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
                }
                if (!temp.renameTo(target)) {
                    temp.delete();
                    return;
                }
            }
            prefs.edit().putBoolean(KEY_FONT_INSTALLED, true).apply();
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 font install failed: ", ex);
        }
    }

    // region preferences

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static int desktopIndex(Context context) {
        int index = prefs(context).getInt(KEY_DESKTOP, 0);
        return index >= 0 && index < DESKTOP_COLORS.length ? index : 0;
    }

    static int desktopColor(Context context) {
        return DESKTOP_COLORS[desktopIndex(context)];
    }

    static void setDesktop(Activity activity, int index) {
        prefs(activity).edit().putInt(KEY_DESKTOP, index).apply();
        refresh(activity);
    }

    /** The navy "Instagram.exe" title bar and menu bar; off by default, like the 2000s mockups. */
    static boolean hasTitleBar(Context context) {
        return prefs(context).getBoolean(KEY_TITLE_BAR, false);
    }

    static void setTitleBar(Activity activity, boolean shown) {
        prefs(activity).edit().putBoolean(KEY_TITLE_BAR, shown).apply();
        refresh(activity);
    }

    /** Windows-style list scrollbars: off by default, as in the 2000s mockups. */
    static boolean hasScrollbars(Context context) {
        return prefs(context).getBoolean(KEY_SCROLLBARS, false);
    }

    static void setScrollbars(Activity activity, boolean shown) {
        prefs(activity).edit().putBoolean(KEY_SCROLLBARS, shown).apply();
        // Lists already skinned keep their bar until Instagram is restarted.
        activity.recreate();
    }

    /** Whether Instagram's own views are restyled; off leaves only the window and colors. */
    static boolean restylesViews(Context context) {
        return prefs(context).getBoolean(KEY_RESTYLE, true);
    }

    static void setRestyleViews(Activity activity, boolean on) {
        prefs(activity).edit().putBoolean(KEY_RESTYLE, on).apply();
        // Restyled views keep their look until Instagram is restarted.
        activity.finishAffinity();
        android.os.Process.killProcess(android.os.Process.myPid());
    }

    static boolean isFullscreen(Context context) {
        return prefs(context).getBoolean(KEY_FULLSCREEN, false);
    }

    static void setFullscreen(Activity activity, boolean fullscreen) {
        prefs(activity).edit().putBoolean(KEY_FULLSCREEN, fullscreen).apply();
        applySystemBars(activity);
    }

    // endregion

    // region lifecycle

    private static final Application.ActivityLifecycleCallbacks CALLBACKS =
            new Application.ActivityLifecycleCallbacks() {
                @Override
                public void onActivityCreated(Activity activity, Bundle state) {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                        new Handler(Looper.getMainLooper()).post(() -> attach(activity));
                    }
                }

                @Override
                public void onActivityPostCreated(Activity activity, Bundle state) {
                    attach(activity);
                }

                @Override
                public void onActivityStarted(Activity activity) {
                }

                @Override
                public void onActivityResumed(Activity activity) {
                    attach(activity);
                    applySystemBars(activity);
                    styleTabBar(activity);
                    if (restylesViews(activity)) Win95Skinner.watch(activity);
                    maybeGreet(activity);
                }

                @Override
                public void onActivityPaused(Activity activity) {
                }

                @Override
                public void onActivityStopped(Activity activity) {
                }

                @Override
                public void onActivitySaveInstanceState(Activity activity, Bundle state) {
                }

                @Override
                public void onActivityDestroyed(Activity activity) {
                }
            };

    // endregion

    // region window chrome

    private static void attach(Activity activity) {
        try {
            if (activity.isFinishing() || shouldSkip(activity)) return;

            View contentView = activity.findViewById(android.R.id.content);
            if (!(contentView instanceof ViewGroup)) return;
            ViewParent parent = contentView.getParent();
            if (parent instanceof Win95Frame || !(parent instanceof ViewGroup)) return;

            ViewGroup host = (ViewGroup) parent;
            int index = host.indexOfChild(contentView);
            ViewGroup.LayoutParams params = contentView.getLayoutParams();

            Win95Frame frame = new Win95Frame(activity);
            host.removeViewAt(index);
            frame.setContent(contentView);
            host.addView(frame, index, params);
            frame.requestApplyInsets();

            applySystemBars(activity);
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 attach failed: ", ex);
        }
    }

    /** Dialog-like and see-through activities keep their own look. */
    private static boolean shouldSkip(Activity activity) {
        Window window = activity.getWindow();
        if (window == null || window.isFloating()) return true;
        TypedArray a = activity.getTheme().obtainStyledAttributes(
                new int[]{android.R.attr.windowIsTranslucent});
        try {
            return a.getBoolean(0, false);
        } finally {
            a.recycle();
        }
    }

    static void refresh(Activity activity) {
        View contentView = activity.findViewById(android.R.id.content);
        if (contentView != null && contentView.getParent() instanceof Win95Frame) {
            ((Win95Frame) contentView.getParent()).refresh();
        }
        applySystemBars(activity);
    }

    @SuppressLint("WrongConstant")
    @SuppressWarnings("deprecation")
    static void applySystemBars(Activity activity) {
        try {
            Window window = activity.getWindow();
            if (window == null || shouldSkip(activity)) return;
            window.setStatusBarColor(desktopColor(activity));
            window.setNavigationBarColor(SILVER);

            boolean fullscreen = isFullscreen(activity);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowInsetsController controller = window.getInsetsController();
                if (controller == null) return;
                controller.setSystemBarsAppearance(
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                        WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
                if (fullscreen) {
                    controller.setSystemBarsBehavior(
                            WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    controller.hide(android.view.WindowInsets.Type.statusBars());
                } else {
                    controller.show(android.view.WindowInsets.Type.statusBars());
                }
            } else {
                View decor = window.getDecorView();
                int flags = decor.getSystemUiVisibility();
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (fullscreen) flags |= View.SYSTEM_UI_FLAG_FULLSCREEN;
                else flags &= ~View.SYSTEM_UI_FLAG_FULLSCREEN;
                decor.setSystemUiVisibility(flags);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 system bars failed: ", ex);
        }
    }

    // endregion

    // region welcome box

    private static final String KEY_LAST_GREETING_DAY = "last_greeting_day";

    /** The mockup's "Congratulation!" box, once a day on the first screen with the window. */
    private static void maybeGreet(Activity activity) {
        try {
            View content = activity.findViewById(android.R.id.content);
            if (content == null || !(content.getParent() instanceof Win95Frame)) return;
            long today = System.currentTimeMillis() / 86_400_000L;
            SharedPreferences prefs = prefs(activity);
            if (prefs.getLong(KEY_LAST_GREETING_DAY, -1) == today) return;
            prefs.edit().putLong(KEY_LAST_GREETING_DAY, today).apply();
            content.postDelayed(() -> Win95Dialog.show(activity, "Congratulation!",
                    "Welcome back to " + Win95Frame.windowTitle(activity) + "!\nYour feed is ready.",
                    new String[]{"OK", "Cancel"}, null), 1200);
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 greeting failed: ", ex);
        }
    }

    // endregion

    // region bottom tab bar

    private static void styleTabBar(Activity activity) {
        try {
            for (String name : TAB_BAR_IDS) {
                int id = activity.getResources().getIdentifier(name, "id", activity.getPackageName());
                if (id == 0) continue;
                View view = activity.findViewById(id);
                if (view instanceof ViewGroup) {
                    skinTabBar((ViewGroup) view);
                    return;
                }
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Win95 tab bar failed: ", ex);
        }
    }

    private static void skinTabBar(ViewGroup bar) {
        if (bar.getBackground() instanceof TabBarBackground) {
            skinTabs(bar);
            return;
        }
        float density = bar.getResources().getDisplayMetrics().density;
        bar.setBackground(new TabBarBackground(density));
        skinTabs(bar);
        // Instagram rebinds tab backgrounds when tabs change; keep reapplying cheaply.
        bar.getViewTreeObserver().addOnGlobalLayoutListener(
                new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        if (!bar.isAttachedToWindow()) {
                            bar.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                            return;
                        }
                        skinTabs(bar);
                    }
                });
    }

    private static void skinTabs(ViewGroup bar) {
        float density = bar.getResources().getDisplayMetrics().density;
        for (int i = 0; i < bar.getChildCount(); i++) {
            View tab = bar.getChildAt(i);
            if (tab.getVisibility() != View.VISIBLE) continue;
            if (!(tab.getBackground() instanceof TabButtonBackground)) {
                tab.setBackground(new TabButtonBackground(density));
            }
        }
    }

    static final class TabBarBackground extends BevelDrawable {
        TabBarBackground(float density) {
            super(BevelDrawable.RAISED, SILVER, density);
        }
    }

    static final class TabButtonBackground extends android.graphics.drawable.StateListDrawable {
        TabButtonBackground(float density) {
            BevelDrawable.addButtonStates(this, density, Math.round(3 * density));
        }
    }

    // endregion
}
