// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import it.sillabe.sillandia.ui.theme.Palette;

/** The trail of stars collected in this game: up to five, then it starts again after the party. */
public final class StarTrailView extends View {
    private static final int SLOTS = 5;
    private final float size;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int stars;

    public StarTrailView(Context context, float size) {
        super(context);
        this.size = size;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(size);
        paint.setColor(Palette.INK_SOFT);
    }

    public void setStars(int stars) {
        if (this.stars == stars) return;
        this.stars = stars;
        setContentDescription("⭐" + filled());
        invalidate();
    }

    private int filled() {
        int n = stars % SLOTS;
        return (n == 0 && stars > 0) ? SLOTS : n;
    }

    private float slotWidth() {
        return size * 1.3f;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(Math.round(slotWidth() * SLOTS), Math.round(size * 1.4f));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int full = filled();
        float cy = getHeight() / 2f;
        for (int i = 0; i < SLOTS; i++) {
            float cx = slotWidth() * (i + 0.5f);
            float scale = i < full ? 1f : 0.8f;
            canvas.save();
            canvas.scale(scale, scale, cx, cy);
            canvas.drawText(i < full ? "⭐" : "☆", cx, cy - (paint.ascent() + paint.descent()) / 2, paint);
            canvas.restore();
        }
    }
}
