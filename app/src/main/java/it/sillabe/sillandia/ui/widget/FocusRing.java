// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import it.sillabe.sillandia.ui.theme.Palette;

/** The outline that shows where a TV remote's focus is. */
final class FocusRing {
    private static final Paint PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);

    static {
        PAINT.setStyle(Paint.Style.STROKE);
        PAINT.setColor(Palette.INK);
    }

    private FocusRing() {
    }

    private static float width(View view) {
        return 4 * view.getResources().getDisplayMetrics().density;
    }

    static void around(Canvas canvas, View view, Path shape) {
        if (!view.isFocused()) return;
        PAINT.setStrokeWidth(width(view));
        canvas.drawPath(shape, PAINT);
    }

    static void around(Canvas canvas, View view, RectF rect, float radius) {
        if (!view.isFocused()) return;
        PAINT.setStrokeWidth(width(view));
        canvas.drawRoundRect(rect, radius, radius, PAINT);
    }
}
