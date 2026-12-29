// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import it.sillabe.sillandia.ui.theme.Fonts;
import it.sillabe.sillandia.ui.theme.Palette;

/** A small white capsule: the star total, the button of the parents' page, a language (yellow when selected). */
public final class PillView extends View {
    private final String text;
    private final float density;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint;
    private final RectF rect = new RectF();

    public PillView(Context context, String text, float fontSize) {
        super(context);
        this.text = text;
        density = getResources().getDisplayMetrics().density;
        textPaint = Fonts.paint(context, Fonts.EXTRA_BOLD, fontSize, Palette.INK);
        setContentDescription(text);
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        float width = textPaint.measureText(text) + 2 * 14 * density + 2 * 3 * density;
        float height = textPaint.getTextSize() + 2 * 8 * density + 2 * 3 * density;
        setMeasuredDimension(Math.round(width), Math.round(height));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float radius = 22 * density, border = 3 * density;
        rect.set(0, 0, getWidth(), getHeight());
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(isSelected() ? Palette.CANDY[2][0] : Palette.alpha(0xFFFFFFFF, 0.85f));
        canvas.drawRoundRect(rect, radius, radius, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(border);
        paint.setColor(isFocused() ? Palette.INK : Palette.ACCENT);
        rect.inset(border / 2, border / 2);
        canvas.drawRoundRect(rect, radius, radius, paint);
        Fonts.drawCentered(canvas, text, getWidth() / 2f, getHeight() / 2f, textPaint);
    }
}
