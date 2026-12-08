/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.theme.win95;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.res.Resources;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Help > Save screen layout: writes the current screen's view tree to Downloads, so the skin
 * can be matched to Instagram's real views. Lists ids, classes, sizes and what the skin did;
 * text is left out except short labels, so messages and captions are not saved.
 */
final class LayoutReport {
    private static final int MAX_LABEL = 14;

    private LayoutReport() {
    }

    static void save(Activity activity) {
        try {
            View root = activity.getWindow().getDecorView();
            StringBuilder out = new StringBuilder();
            out.append("Instagram.exe layout report\n");
            out.append("Screen: ").append(activity.getClass().getName()).append('\n');
            out.append("Density: ").append(root.getResources().getDisplayMetrics().density).append('\n');
            out.append("Skin scans: ").append(Win95Skinner.scanCount()).append('\n');
            out.append(ReelsUfi.lastNote).append('\n');
            out.append("Avatars: ").append(String.join(" | ", SquareAvatar.notes)).append("\n\n");
            dump(root, 0, out);

            String name = "instagram-layout-" + System.currentTimeMillis() + ".txt";
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                Win95Dialog.show(activity, "Save screen layout",
                        "Saving needs Android 10 or later.", new String[]{"OK"}, null);
                return;
            }
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, name);
            values.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
            ContentResolver resolver = activity.getContentResolver();
            Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new IllegalStateException("Downloads refused the file");
            try (OutputStream stream = resolver.openOutputStream(uri)) {
                if (stream == null) throw new IllegalStateException("Could not open the file");
                stream.write(out.toString().getBytes(StandardCharsets.UTF_8));
            }
            Win95Dialog.show(activity, "Save screen layout",
                    "Saved " + name + " to your Downloads folder.", new String[]{"OK"}, null);
        } catch (Exception ex) {
            Win95Dialog.show(activity, "Save screen layout",
                    "Could not save the layout:\n" + ex, new String[]{"OK"}, null);
        }
    }

    private static void dump(View view, int depth, StringBuilder out) {
        if (depth > 80 || view.getVisibility() == View.GONE) return;
        for (int i = 0; i < depth; i++) out.append(' ');
        String cls = view.getClass().getName();
        out.append(cls.substring(cls.lastIndexOf('.') + 1));
        Class<?> parent = view.getClass().getSuperclass();
        if (cls.startsWith("X.") && parent != null) {
            out.append('<').append(parent.getSimpleName()).append('>');
        }
        String id = idName(view);
        if (id != null) out.append(" #").append(id);
        int[] pos = new int[2];
        view.getLocationInWindow(pos);
        out.append(" [").append(pos[0]).append(',').append(pos[1]).append(' ')
                .append(view.getWidth()).append('x').append(view.getHeight()).append(']');
        if (view.getVisibility() == View.INVISIBLE) out.append(" invisible");
        if (view.getAlpha() < 1f) out.append(" alpha=").append(view.getAlpha());
        if (view.isClickable()) out.append(" clickable");
        CharSequence description = view.getContentDescription();
        if (description != null && description.length() > 0 && description.length() <= 40) {
            out.append(" desc=\"").append(description).append('"');
        }
        if (view.getBackground() != null) {
            out.append(" bg=").append(view.getBackground().getClass().getSimpleName());
        }
        if (view.getForeground() != null) {
            out.append(" fg=").append(view.getForeground().getClass().getSimpleName());
        }
        if (view instanceof ImageView && ((ImageView) view).getDrawable() != null) {
            out.append(" img=").append(((ImageView) view).getDrawable().getClass().getName());
        }
        if (view instanceof TextView) {
            CharSequence text = ((TextView) view).getText();
            if (text != null && text.length() > 0 && text.length() <= MAX_LABEL) {
                out.append(" text=\"").append(text).append('"');
            } else if (text != null) {
                out.append(" textLength=").append(text.length());
            }
            out.append(String.format(" textSize=%.0f color=#%08x",
                    ((TextView) view).getTextSize(), ((TextView) view).getCurrentTextColor()));
        }
        if (view.getAccessibilityNodeProvider() != null) out.append(" compose-or-virtual");
        out.append('\n');
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) dump(group.getChildAt(i), depth + 1, out);
        }
    }

    private static String idName(View view) {
        int id = view.getId();
        if (id == View.NO_ID) return null;
        try {
            return view.getResources().getResourceEntryName(id);
        } catch (Resources.NotFoundException ex) {
            return null;
        }
    }
}
