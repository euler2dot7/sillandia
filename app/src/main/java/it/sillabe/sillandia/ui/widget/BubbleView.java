// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import it.sillabe.sillandia.ui.theme.Palette;

/** The big round bubble holding the picture of the round; touching it repeats the task. */
public final class BubbleView extends View {
    private final int size;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emojiPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String emoji = "";
    private float emojiScale = 1f;
    private ValueAnimator popAnimator;

    public BubbleView(Context context, float size) {
        super(context);
        this.size = Math.round(size);
        emojiPaint.setTextAlign(Paint.Align.CENTER);
        emojiPaint.setTextSize(size * 0.55f);
        setFocusable(true);
    }

    /** Shows a picture; a new one pops in with a springy bounce. */
    public void setEmoji(String emoji) {
        if (emoji.equals(this.emoji)) return;
        boolean first = this.emoji.isEmpty();
        this.emoji = emoji;
        setContentDescription(emoji);
        if (popAnimator != null) popAnimator.cancel();
        if (first) {
            emojiScale = 1f;
        } else {
            popAnimator = ValueAnimator.ofFloat(0f, 1f).setDuration(350);
            popAnimator.setInterpolator(new OvershootInterpolator(2.5f));
            popAnimator.addUpdateListener(a -> {
                emojiScale = (float) a.getAnimatedValue();
                invalidate();
            });
            popAnimator.start();
        }
        invalidate();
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
        float c = size / 2f, stroke = size * 0.045f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x33DE8F3F);
        canvas.drawCircle(c, c + size * 0.04f, c, paint);
        paint.setColor(Palette.alpha(0xFFFFFFFF, 0.85f));
        canvas.drawCircle(c, c, c, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setColor(isFocused() ? Palette.INK : Palette.ACCENT);
        canvas.drawCircle(c, c, c - stroke / 2, paint);

        canvas.save();
        canvas.scale(emojiScale, emojiScale, c, c);
        canvas.drawText(emoji, c, c - (emojiPaint.ascent() + emojiPaint.descent()) / 2, emojiPaint);
        canvas.restore();
    }
}
