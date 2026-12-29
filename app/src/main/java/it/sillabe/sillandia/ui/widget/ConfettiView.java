// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.LinearInterpolator;
import it.sillabe.sillandia.ui.theme.Palette;
import java.util.Random;

/** Confetti over the whole screen for the five-star party. Touches pass through it. */
public final class ConfettiView extends View {
    private static final int PETALS = 70;
    private static final int[] COLORS = {
        0xFFF25C78, 0xFFFFC93C, 0xFF7BD389, 0xFF8FC4E8, 0xFFBFA3EC, 0xFFF7B267,
    };

    private final float[] x = new float[PETALS], speed = new float[PETALS], phase = new float[PETALS];
    private final float[] size = new float[PETALS], sway = new float[PETALS];
    private final int[] color = new int[PETALS];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float density;
    private float t = -1;
    private int bursts;
    private ValueAnimator animator;

    public ConfettiView(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
    }

    public void burst() {
        Random random = new Random(++bursts);
        for (int i = 0; i < PETALS; i++) {
            x[i] = random.nextFloat();
            speed[i] = 0.6f + random.nextFloat() * 0.7f;
            phase[i] = (float) (random.nextFloat() * Math.PI * 2);
            size[i] = (5 + random.nextFloat() * 8) * density;
            color[i] = COLORS[random.nextInt(COLORS.length)];
            sway[i] = 0.02f + random.nextFloat() * 0.05f;
        }
        if (animator != null) animator.cancel();
        animator = ValueAnimator.ofFloat(0f, 1f).setDuration(2400);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            t = a.getAnimatedFraction() >= 1f ? -1 : (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) animator.cancel();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (t < 0) return;
        int w = getWidth(), h = getHeight();
        for (int i = 0; i < PETALS; i++) {
            float y = (t * speed[i] * 1.4f - 0.15f) * h;
            if (y < -20 * density || y > h + 20 * density) continue;
            float px = x[i] * w + (float) Math.sin(t * 10 * speed[i] + phase[i]) * w * sway[i];
            paint.setColor(Palette.alpha(color[i], 1.2f - t));
            canvas.save();
            canvas.translate(px, y);
            canvas.rotate((float) Math.toDegrees(t * 6 * speed[i] + phase[i]));
            rect.set(-size[i] / 2, -size[i] * 0.325f, size[i] / 2, size[i] * 0.325f);
            canvas.drawRoundRect(rect, 2 * density, 2 * density, paint);
            canvas.restore();
        }
    }
}
