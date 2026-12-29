// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import it.sillabe.sillandia.ui.theme.Fonts;

/** One line of text in the app's typeface. */
public final class LabelView extends View {
    private final String text;
    private final Paint paint;
    private final float lineHeight;

    public LabelView(Context context, String text, int weight, float fontSize, int color, float lineHeight) {
        super(context);
        this.text = text;
        this.lineHeight = fontSize * lineHeight;
        paint = Fonts.paint(context, weight, fontSize, color);
        setContentDescription(text);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension((int) Math.ceil(paint.measureText(text)) + 2, Math.round(lineHeight));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        Fonts.drawCentered(canvas, text, getWidth() / 2f, getHeight() / 2f, paint);
    }
}
