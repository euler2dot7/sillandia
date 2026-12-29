// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import it.sillabe.sillandia.ui.theme.Fonts;
import it.sillabe.sillandia.ui.theme.Palette;

/** The dashed-looking box where a syllable of the word being built lands. */
public final class SlotView extends View {
    private final int slotWidth, slotHeight;
    private final float density;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint;
    private final RectF rect = new RectF();
    private String text;
    private boolean highlighted, hovering, lit;

    public SlotView(Context context, float width, float height, float fontSize) {
        super(context);
        slotWidth = Math.round(width);
        slotHeight = Math.round(height);
        density = getResources().getDisplayMetrics().density;
        textPaint = Fonts.paint(context, Fonts.EXTRA_BOLD, fontSize, Palette.INK);
        strokePaint.setStyle(Paint.Style.STROKE);
    }

    /**
     * @param text        the syllable placed here, or null while empty
     * @param highlighted this is the slot the next piece goes into
     * @param hovering    a dragged piece is over it
     * @param lit         lit during the closing sing-along
     */
    public void show(String text, boolean highlighted, boolean hovering, boolean lit) {
        this.text = text;
        this.highlighted = highlighted;
        this.hovering = hovering;
        this.lit = lit;
        setContentDescription(text == null ? "·" : text);
        float scale = lit ? 1.15f : hovering ? 1.08f : 1f;
        if (Math.abs(getScaleX() - scale) > 0.001f) {
            animate().scaleX(scale).scaleY(scale).setDuration(200).start();
        }
        invalidate();
    }

    public boolean isEmpty() {
        return text == null;
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(slotWidth, slotHeight);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        boolean filled = text != null;
        float stroke = (filled ? (lit ? 5 : 4) : 3) * density;
        float radius = slotHeight * 0.28f;
        rect.set(0, 0, slotWidth, slotHeight);
        fillPaint.setColor(filled ? Palette.alpha(Palette.GOOD, lit ? 0.6f : 0.35f) : Palette.alpha(0xFFFFFFFF, 0.65f));
        canvas.drawRoundRect(rect, radius, radius, fillPaint);

        strokePaint.setStrokeWidth(stroke);
        strokePaint.setColor(filled
                ? (lit ? Palette.ACCENT : Palette.GOOD_BORDER)
                : Palette.alpha(highlighted ? Palette.ACCENT : Palette.INK_SOFT, 0.8f));
        rect.inset(stroke / 2, stroke / 2);
        canvas.drawRoundRect(rect, radius - stroke / 2, radius - stroke / 2, strokePaint);
        if (filled) Fonts.drawCentered(canvas, text, slotWidth / 2f, slotHeight / 2f, textPaint);
        rect.set(0, 0, slotWidth, slotHeight);
        FocusRing.around(canvas, this, rect, radius);
    }
}
