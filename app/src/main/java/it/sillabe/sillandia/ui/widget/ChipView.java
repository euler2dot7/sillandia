// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import it.sillabe.sillandia.ui.theme.Fonts;
import it.sillabe.sillandia.ui.theme.Palette;

/** One syllable of the target word; it lights up as the word is read again. */
public final class ChipView extends View {
    private final String text;
    private final float fontSize, border;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint;
    private final RectF rect = new RectF();
    private boolean lit;

    public ChipView(Context context, String text, float fontSize) {
        super(context);
        this.text = text;
        this.fontSize = fontSize;
        border = 3 * getResources().getDisplayMetrics().density;
        textPaint = Fonts.paint(context, Fonts.EXTRA_BOLD, fontSize, Palette.INK);
        setContentDescription(text);
    }

    public void setLit(boolean lit) {
        if (this.lit == lit) return;
        this.lit = lit;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        float width = textPaint.measureText(text) + 2 * fontSize * 0.55f + 2 * border;
        float height = fontSize + 2 * fontSize * 0.25f + 2 * border;
        setMeasuredDimension(Math.round(width), Math.round(height));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float radius = fontSize * 0.8f;
        rect.set(0, 0, getWidth(), getHeight());
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(lit ? Palette.alpha(Palette.GOOD, 0.55f) : Palette.alpha(0xFFFFFFFF, 0.7f));
        canvas.drawRoundRect(rect, radius, radius, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(border);
        paint.setColor(lit ? Palette.GOOD_BORDER : Palette.alpha(Palette.INK_SOFT, 0.5f));
        rect.inset(border / 2, border / 2);
        canvas.drawRoundRect(rect, radius, radius, paint);
        Fonts.drawCentered(canvas, text, getWidth() / 2f, getHeight() / 2f, textPaint);
    }
}
