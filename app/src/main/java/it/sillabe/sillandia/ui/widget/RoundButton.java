// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import it.sillabe.sillandia.ui.theme.Palette;
import it.sillabe.sillandia.ui.theme.Wonky;

/** A small candy-coloured button with a picture: "home" and "say it again". */
public final class RoundButton extends View {
    private final String emoji;
    private final int size;
    private final float density;
    private final int[] candy;
    private final Path outline = new Path();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emojiPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    /** @param candyIndex which candy colour pair to paint it with */
    public RoundButton(Context context, String emoji, String seed, int candyIndex, float size) {
        super(context);
        this.emoji = emoji;
        this.size = Math.round(size);
        density = getResources().getDisplayMetrics().density;
        candy = Palette.CANDY[candyIndex];
        outline.addRoundRect(new RectF(0, 0, this.size, this.size), Wonky.radii(seed, size * 0.38f),
                Path.Direction.CW);
        emojiPaint.setTextAlign(Paint.Align.CENTER);
        emojiPaint.setTextSize(size * 0.5f);
        setContentDescription(emoji);
        setFocusable(true);
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float c = size / 2f;
        canvas.save();
        if (isPressed()) canvas.scale(0.93f, 0.93f, c, c);
        canvas.save();
        canvas.translate(0, 4 * density);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Palette.alpha(candy[1], 0.55f));
        canvas.drawPath(outline, paint);
        canvas.restore();
        paint.setColor(candy[0]);
        canvas.drawPath(outline, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3.5f * density);
        paint.setColor(candy[1]);
        canvas.drawPath(outline, paint);
        canvas.drawText(emoji, c, c - (emojiPaint.ascent() + emojiPaint.descent()) / 2, emojiPaint);
        FocusRing.around(canvas, this, outline);
        canvas.restore();
    }
}
