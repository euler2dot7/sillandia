// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import it.sillabe.sillandia.ui.theme.Fonts;
import it.sillabe.sillandia.ui.theme.Palette;
import it.sillabe.sillandia.ui.theme.Wonky;

/**
 * A big sign on the home screen that leads to one game: a picture and a word,
 * one above the other ("stacked") or side by side.
 */
public final class CardView extends View {
    private static final float BORDER_DP = 5, GAP = 0.05f;

    private final String emoji, label;
    private final boolean stacked;
    private final int cardWidth, cardHeight;
    private final float density;
    private final int[] candy;
    private final Path outline = new Path();
    private final float tiltDegrees;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emojiPaint, labelPaint;

    public CardView(Context context, String emoji, String label, int candyIndex, float width, float height,
            boolean stacked, float labelSize) {
        super(context);
        this.emoji = emoji;
        this.label = label;
        this.stacked = stacked;
        cardWidth = Math.round(width);
        cardHeight = Math.round(height);
        density = getResources().getDisplayMetrics().density;
        candy = Palette.CANDY[candyIndex % Palette.CANDY.length];
        outline.addRoundRect(new RectF(0, 0, cardWidth, cardHeight), Wonky.radii(label, height * 0.3f),
                Path.Direction.CW);
        tiltDegrees = Wonky.tiltDegrees(label);
        emojiPaint = emojiPaint(height, stacked);
        labelPaint = Fonts.paint(context, Fonts.EXTRA_BOLD, labelSize, Palette.INK);
        labelPaint.setTextAlign(Paint.Align.LEFT);
        setContentDescription(label);
        setFocusable(true);
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(cardWidth, cardHeight);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cx = cardWidth / 2f, cy = cardHeight / 2f, border = BORDER_DP * density;
        canvas.save();
        canvas.rotate(tiltDegrees, cx, cy);
        if (isPressed()) canvas.scale(0.96f, 0.96f, cx, cy);

        canvas.save();
        canvas.translate(0, 7 * density);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Palette.alpha(candy[1], 0.6f));
        canvas.drawPath(outline, paint);
        canvas.restore();
        paint.setColor(candy[0]);
        canvas.drawPath(outline, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(border);
        paint.setColor(candy[1]);
        canvas.drawPath(outline, paint);

        float emojiWidth = emojiPaint.measureText(emoji);
        if (stacked) {
            drawFrom(canvas, emoji, cx - emojiWidth / 2, cardHeight * 0.39f, emojiPaint);
            drawFrom(canvas, label, cx - labelPaint.measureText(label) / 2, cardHeight * 0.75f, labelPaint);
        } else {
            float gap = cardWidth * GAP;
            float x = cx - (emojiWidth + gap + labelPaint.measureText(label)) / 2;
            drawFrom(canvas, emoji, x, cy, emojiPaint);
            drawFrom(canvas, label, x + emojiWidth + gap, cy, labelPaint);
        }

        FocusRing.around(canvas, this, outline);
        canvas.restore();
    }

    /**
     * The text size at which every one of these words fits its card. All the
     * cards of a screen share it, so that long and short names look alike.
     */
    public static float labelSize(Context context, String[] emoji, String[] labels, float width, float height,
            boolean stacked) {
        float size = height * (stacked ? 0.2f : 0.28f);
        float border = BORDER_DP * context.getResources().getDisplayMetrics().density;
        Paint word = Fonts.paint(context, Fonts.EXTRA_BOLD, size, Palette.INK);
        Paint picture = emojiPaint(height, stacked);
        float shrink = 1f;
        for (int i = 0; i < labels.length; i++) {
            // Under the picture the word sits between the round lower corners.
            float room = stacked ? width - 2 * border - height * 0.2f
                    : width - 2 * border - height * 0.2f - picture.measureText(emoji[i]) - width * GAP;
            shrink = Math.min(shrink, room / word.measureText(labels[i]));
        }
        return size * shrink;
    }

    private static Paint emojiPaint(float height, boolean stacked) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextSize(height * (stacked ? 0.42f : 0.45f));
        return paint;
    }

    /** Draws text from its left end, centred on a height. */
    private static void drawFrom(Canvas canvas, String text, float left, float cy, Paint paint) {
        canvas.drawText(text, left, cy - (paint.ascent() + paint.descent()) / 2, paint);
    }
}
