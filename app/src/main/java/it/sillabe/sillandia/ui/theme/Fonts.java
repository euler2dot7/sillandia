// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.theme;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Build;
import android.util.SparseArray;

/**
 * The rounded Baloo 2 typeface at the weights the app uses. Letters it does
 * not contain (Cyrillic, emoji) fall back to the system fonts by themselves.
 */
public final class Fonts {
    public static final int SEMI_BOLD = 600;
    public static final int BOLD = 700;
    public static final int EXTRA_BOLD = 800;

    private static final String FILE = "fonts/Baloo2.ttf";
    private static final SparseArray<Typeface> CACHE = new SparseArray<>();

    private Fonts() {
    }

    /** A paint ready to draw centred text of this weight, size and colour. */
    public static Paint paint(Context context, int weight, float sizePx, int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        paint.setTypeface(typeface(context, weight));
        // Before Android 8 the weight axis cannot be chosen: thicken the regular cut instead.
        paint.setFakeBoldText(Build.VERSION.SDK_INT < Build.VERSION_CODES.O && weight >= BOLD);
        paint.setTextSize(sizePx);
        paint.setColor(color);
        paint.setTextAlign(Paint.Align.CENTER);
        return paint;
    }

    private static Typeface typeface(Context context, int weight) {
        Typeface cached = CACHE.get(weight);
        if (cached != null) return cached;
        Typeface typeface;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                typeface = new Typeface.Builder(context.getAssets(), FILE)
                        .setFontVariationSettings("'wght' " + weight)
                        .build();
            } else {
                typeface = Typeface.createFromAsset(context.getAssets(), FILE);
            }
        } catch (RuntimeException unreadable) {
            typeface = Typeface.DEFAULT_BOLD;
        }
        CACHE.put(weight, typeface);
        return typeface;
    }

    /** Draws text centred on a point, both ways. */
    public static void drawCentered(Canvas canvas, String text, float cx, float cy, Paint paint) {
        canvas.drawText(text, cx, cy - (paint.ascent() + paint.descent()) / 2, paint);
    }
}
