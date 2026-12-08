/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.morphe.extension.instagram.theme.win95;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import java.util.HashMap;
import java.util.Map;

/**
 * Small 16 by 16 pixel-art icons in the style of early-2000s desktop software, drawn here
 * from character grids and scaled by whole pixels so they stay sharp.
 */
public final class PixelIcon extends Drawable {
    static final String HOME = "home";
    static final String REELS = "reels";
    static final String MESSAGES = "messages";
    static final String SEARCH = "search";
    static final String CREATE = "create";
    static final String ACTIVITY = "activity";
    static final String LIKE = "like";
    static final String LIKED = "liked";
    static final String COMMENT = "comment";
    static final String SHARE = "share";
    static final String REPOST = "repost";
    static final String MORE = "more";
    static final String CLOSE = "close";
    static final String SAVE = "save";
    static final String SAVED = "saved";
    static final String DOWNLOAD = "download";

    private static final int SIZE = 16;

    /** A sheet of paper with a folded corner; most icons are drawn on one. */
    private static final String[] PAGE = {
            "..KKKKKKKK......",
            "..KWWWWWWKK.....",
            "..KWWWWWWKWK....",
            "..KWWWWWWKKKK...",
            "..KWWWWWWWWWK...",
            "..KWGGGGGWWWK...",
            "..KWWWWWWWWWK...",
            "..KWGGGGWWWWK...",
            "..KWWWWWWWWWK...",
            "..KWGGGGGWWWK...",
            "..KWWWWWWWWWK...",
            "..KWWWWWWWWWK...",
            "..KWWWWWWWWWK...",
            "..KWWWWWWWWWK...",
            "..KWWWWWWWWWK...",
            "..KKKKKKKKKKK...",
    };

    private static final String[] HOUSE = {
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "...........K....",
            "..........KRK...",
            ".........KRRRK..",
            "........KRRRRRK.",
            ".......KRRRRRRRK",
            "........KYYYYYK.",
            "........KYCYKYK.",
            "........KYYYKYK.",
            "........KKKKKKK.",
    };

    private static final String[] THUMB = {
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "..........K.....",
            ".........KPK....",
            ".........KPK....",
            "......KKKKPPKKK.",
            "......KNKPPPPPPK",
            "......KNKPPPPPK.",
            "......KNKPPPPPPK",
            "......KNKPPPPPK.",
            "......KNKPPPPPK.",
            "......KKKKKKKKK.",
    };

    private static final String[] THUMB_RED = {
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "..........K.....",
            ".........KRK....",
            ".........KRK....",
            "......KKKKRRKKK.",
            "......KNKRRRRRRK",
            "......KNKRRRRRK.",
            "......KNKRRRRRRK",
            "......KNKRRRRRK.",
            "......KNKRRRRRK.",
            "......KKKKKKKKK.",
    };

    private static final String[] BUBBLE = {
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            ".....KKKKKKKKKK.",
            "....KYYYYYYYYYYK",
            "....KYKKYKKKYYYK",
            "....KYYYYYYYYYYK",
            "....KYKKKYKKYYYK",
            "....KYYYYYYYYYYK",
            ".....KKKYKKKKKK.",
            ".......KYK......",
            "......KYK.......",
            "......KK........",
    };

    private static final String[] PENCIL = {
            "................",
            "................",
            "................",
            "..............KK",
            ".............KRK",
            "............KYYK",
            "...........KYOK.",
            "..........KYOK..",
            ".........KYOK...",
            "........KYOK....",
            ".......KYOK.....",
            "......KYOK......",
            ".....KPPK.......",
            ".....KPK........",
            ".....KK.........",
            "................",
    };

    private static final String[] ARROW = {
            "................",
            "................",
            "................",
            "................",
            "................",
            "...........K....",
            "...........KK...",
            "......KKKKKKRK..",
            ".....KRRRRRRRRK.",
            "....KRRRRRRRRRRK",
            "....KRRKKKKKRRK.",
            "....KRRK...KRK..",
            "....KRRK...KK...",
            "....KRRK...K....",
            "....KKKK........",
            "................",
    };

    private static final String[] CYCLE = {
            "................",
            "................",
            "................",
            "................",
            "................",
            "..........K.....",
            "....KKKKKKEK....",
            "...KEEEEEEEEK...",
            "...KEKKKKKEK....",
            "...KEK....K..K..",
            "...KK..K....KEK.",
            "......KEKKKKKEK.",
            ".....KEEEEEEEEK.",
            "......KEKKKKKK..",
            ".......K........",
            "................",
    };

    private static final String[] LENS = {
            "................",
            "................",
            "................",
            "................",
            "......KKKK......",
            ".....KCCCCK.....",
            "....KCWCCCCK....",
            "....KCWCCCCK....",
            "....KCCCCCCK....",
            "....KCCCCCCK....",
            ".....KCCCCK.....",
            "......KKKKOK....",
            "..........OOK...",
            "...........OOK..",
            "............OOK.",
            ".............KK.",
    };

    private static final String[] CAMERA = {
            "................",
            "................",
            "...KKK...KKK....",
            "..KGGGK.KGGGK...",
            "..KGKGK.KGKGK...",
            "..KGGGK.KGGGK...",
            "...KKK...KKK....",
            "KKKKKKKKKKKK....",
            "KYYYYYYYYYYK.KK.",
            "KYKKKYYYYYYKKGK.",
            "KYKCKYYYYYYKGGK.",
            "KYKKKYYYYYYKGGK.",
            "KYYYYYYYYYYKKGK.",
            "KYYYYYYYYYYK.KK.",
            "KKKKKKKKKKKK....",
            "................",
    };

    private static final String[] PLUS = {
            "................",
            "................",
            "................",
            "......KKK.......",
            "......KKK.......",
            "......KKK.......",
            "......KKK.......",
            "..KKKKKKKKKKK...",
            "..KKKKKKKKKKK...",
            "..KKKKKKKKKKK...",
            "......KKK.......",
            "......KKK.......",
            "......KKK.......",
            "......KKK.......",
            "................",
            "................",
    };

    private static final String[] CUP = {
            "................",
            "......K....K....",
            ".....KRK..KBK.K.",
            ".....KRK..KBKKYK",
            ".....KRK..KBKYK.",
            ".....KRK..KBKYK.",
            ".....KRK..KBKYK.",
            "...KKKKKKKKKKKK.",
            "...KWWWWWWWWWLK.",
            "...KWNNNNNNNWLK.",
            "...KWWWWWWWWWLK.",
            "...KWWWWWWWWWLK.",
            "...KWWWWWWWWWLK.",
            "...KWWWWWWWWWLK.",
            "...KLLLLLLLLLLK.",
            "....KKKKKKKKKK..",
    };

    private static final String[] BOOKMARK = {
            "................",
            "...KKKKKKKKKK...",
            "...KWWWWWWWWK...",
            "...KWNNNNNNWK...",
            "...KWWWWWWWWK...",
            "...KWWWWWWWWK...",
            "...KWWWWWWWWK...",
            "...KWWWWWWWWK...",
            "...KWWWWWWWWK...",
            "...KWWWWWWWWK...",
            "...KWWWWWWWWK...",
            "...KWWWKKWWWK...",
            "...KWWK..KWWK...",
            "...KWK....KWK...",
            "...KK......KK...",
            "................",
    };

    /** The bookmark filled in, for a saved post. */
    private static final String[] BOOKMARK_FULL = filled(BOOKMARK);

    /** A floppy disk: "save to disk" for piko's download button. */
    private static final String[] FLOPPY = {
            "................",
            ".KKKKKKKKKKKKKK.",
            ".KNNKLLLLLKGKNK.",
            ".KNNKLLLLLKGKNK.",
            ".KNNKLLLLLLLKNK.",
            ".KNNKKKKKKKKKNK.",
            ".KNNNNNNNNNNNNK.",
            ".KNNWWWWWWWWNNK.",
            ".KNNWGGGGGGWNNK.",
            ".KNNWWWWWWWWNNK.",
            ".KNNWGGGGGGWNNK.",
            ".KNNWWWWWWWWNNK.",
            ".KNNWWWWWWWWNNK.",
            ".KNNWWWWWWWWNNK.",
            ".KKKKKKKKKKKKKK.",
            "................",
    };

    private static String[] filled(String[] grid) {
        String[] out = new String[grid.length];
        for (int i = 0; i < grid.length; i++) out[i] = grid[i].replace('W', 'N');
        return out;
    }

    private static final String[] CROSS = {
            "................",
            "................",
            "..KK.......KK...",
            "..KKK.....KKK...",
            "...KKK...KKK....",
            "....KKK.KKK.....",
            ".....KKKKK......",
            "......KKK.......",
            ".....KKKKK......",
            "....KKK.KKK.....",
            "...KKK...KKK....",
            "..KKK.....KKK...",
            "..KK.......KK...",
            "................",
            "................",
            "................",
    };

    private static final Map<String, Bitmap> CACHE = new HashMap<>();

    private final Bitmap bitmap;
    private final int size;
    private final Paint paint = new Paint();
    private final Rect dst = new Rect();
    final String name;

    PixelIcon(String name, float density) {
        this.name = name;
        this.bitmap = bitmap(name);
        this.size = Math.round(26 * density);
        paint.setFilterBitmap(false);
        paint.setAntiAlias(false);
    }

    private static synchronized Bitmap bitmap(String name) {
        Bitmap cached = CACHE.get(name);
        if (cached != null) return cached;
        Bitmap bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        for (String[] layer : layers(name)) {
            for (int y = 0; y < SIZE; y++) {
                String row = layer[y];
                for (int x = 0; x < SIZE && x < row.length(); x++) {
                    int color = color(row.charAt(x));
                    if (color != 0) bitmap.setPixel(x, y, color);
                }
            }
        }
        CACHE.put(name, bitmap);
        return bitmap;
    }

    private static String[][] layers(String name) {
        switch (name) {
            case HOME:
                return new String[][]{PAGE, HOUSE};
            case REELS:
                return new String[][]{CAMERA};
            case MESSAGES:
                return new String[][]{PAGE, PENCIL};
            case SEARCH:
                return new String[][]{PAGE, LENS};
            case CREATE:
                return new String[][]{PLUS};
            case ACTIVITY:
            case LIKE:
                return new String[][]{PAGE, THUMB};
            case LIKED:
                return new String[][]{PAGE, THUMB_RED};
            case COMMENT:
                return new String[][]{PAGE, BUBBLE};
            case SHARE:
                return new String[][]{PAGE, ARROW};
            case REPOST:
                return new String[][]{PAGE, CYCLE};
            case MORE:
                return new String[][]{CUP};
            case SAVE:
                return new String[][]{BOOKMARK};
            case SAVED:
                return new String[][]{BOOKMARK_FULL};
            case DOWNLOAD:
                return new String[][]{FLOPPY};
            default:
                return new String[][]{CROSS};
        }
    }

    private static int color(char c) {
        switch (c) {
            case 'K': return 0xFF000000;
            case 'W': return 0xFFFFFFFF;
            case 'G': return 0xFF808080;
            case 'L': return 0xFFC0C0C0;
            case 'R': return 0xFFE00000;
            case 'B': return 0xFF0000E0;
            case 'N': return 0xFF000080;
            case 'Y': return 0xFFFFE060;
            case 'O': return 0xFFB06020;
            case 'C': return 0xFF40C0E0;
            case 'E': return 0xFF00A000;
            case 'P': return 0xFFFFC890;
            default: return 0;
        }
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        int available = Math.min(bounds.width(), bounds.height());
        // Whole-pixel scale keeps every pixel the same size.
        int scale = Math.max(1, Math.min(size, available) / SIZE);
        int side = scale * SIZE;
        int left = bounds.centerX() - side / 2;
        int top = bounds.centerY() - side / 2;
        dst.set(left, top, left + side, top + side);
        canvas.drawBitmap(bitmap, null, dst, paint);
    }

    @Override
    public int getIntrinsicWidth() {
        return size;
    }

    @Override
    public int getIntrinsicHeight() {
        return size;
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        // Icons keep their own colors: Instagram's icon tints are ignored.
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
