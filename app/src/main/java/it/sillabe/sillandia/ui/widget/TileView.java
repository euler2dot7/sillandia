// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.LinearInterpolator;
import it.sillabe.sillandia.presentation.TileMood;
import it.sillabe.sillandia.ui.theme.Fonts;
import it.sillabe.sillandia.ui.theme.Palette;
import it.sillabe.sillandia.ui.theme.Wonky;

/**
 * A "biscuit" tile: slightly crooked shape, solid drop shadow, and little
 * animations for being pressed, being right (bounce), being wrong (head
 * shake) and being the hint (soft pulse).
 */
public final class TileView extends View {
    private static final int MOOD_ANIMATION_MS = 500;
    private static final int FADE_MS = 250;
    /** How much of a tile's width its text may fill. */
    private static final float MAX_TEXT_WIDTH = 0.80f;

    private final String label;
    private final String seed;
    private final int tileWidth, tileHeight;
    private final float density;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint;
    private final Path outline = new Path();
    private final Path border = new Path();
    private final float tiltDegrees;

    private TileMood mood = TileMood.IDLE;
    private boolean active = true;
    private boolean held;
    private boolean ghost;
    private float opacity = 1f;
    private float moodProgress;
    private boolean moodRunning;
    private ValueAnimator moodAnimator;
    private ValueAnimator fadeAnimator;
    private boolean shownOnce;

    public TileView(Context context, String label, String seed, float width, float height, float fontSize) {
        super(context);
        this.label = label;
        this.seed = seed;
        this.tileWidth = Math.round(width);
        this.tileHeight = Math.round(height);
        density = getResources().getDisplayMetrics().density;
        textPaint = Fonts.paint(context, Fonts.EXTRA_BOLD, fontSize, Palette.INK);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(4 * density);
        tiltDegrees = Wonky.tiltDegrees(seed);

        float[] radii = Wonky.radii(seed, tileHeight * 0.30f);
        outline.addRoundRect(new RectF(0, 0, tileWidth, tileHeight), radii, Path.Direction.CW);
        // The border is drawn inside the shape, like a frame.
        float half = strokePaint.getStrokeWidth() / 2;
        float[] inner = new float[8];
        for (int i = 0; i < 8; i++) inner[i] = Math.max(0, radii[i] - half);
        border.addRoundRect(new RectF(half, half, tileWidth - half, tileHeight - half), inner, Path.Direction.CW);

        setContentDescription(label);
        setFocusable(true);
    }

    /**
     * The font size at which every one of these labels fits a tile of this
     * width. Tiles shown together share one size, so a long syllable (English
     * has four-letter ones) makes its whole row a little smaller.
     */
    public static float fittedFont(Context context, Iterable<String> labels, float tileWidth, float fontSize) {
        Paint paint = Fonts.paint(context, Fonts.EXTRA_BOLD, fontSize, Palette.INK);
        float widest = 0;
        for (String label : labels) widest = Math.max(widest, paint.measureText(label));
        float room = tileWidth * MAX_TEXT_WIDTH;
        return widest > room ? fontSize * room / widest : fontSize;
    }

    /** Whether touching does anything right now (false while the task is being spoken). */
    public boolean isActive() {
        return active;
    }

    /** Updates the look; starts the matching animation when the mood changes. */
    public void show(TileMood newMood, boolean nowActive) {
        active = nowActive;
        if (newMood != mood) {
            TileMood old = mood;
            mood = newMood;
            if (newMood == TileMood.GOOD || newMood == TileMood.WOBBLE) {
                animateMood(false);
            } else if (newMood == TileMood.HINT) {
                animateMood(true); // soft, continuous pulse for as long as it is the hint
            } else if (old == TileMood.HINT) {
                stopMoodAnimation();
            }
        }
        fadeTo(targetOpacity());
        invalidate();
    }

    /** Lifted, as a piece picked up with the TV remote. */
    public void setHeld(boolean held) {
        if (this.held == held) return;
        this.held = held;
        invalidate();
    }

    /** Faded in place while its copy is being dragged. */
    public void setGhost(boolean ghost) {
        this.ghost = ghost;
        fadeTo(targetOpacity());
    }

    private float targetOpacity() {
        if (ghost) return 0.3f;
        if (mood == TileMood.USED) return 0.25f;
        if (mood == TileMood.DIM) return 0.35f;
        return active ? 1f : 0.55f;
    }

    private void fadeTo(float target) {
        if (!shownOnce) { // first appearance: no fade from a wrong starting value
            shownOnce = true;
            opacity = target;
            return;
        }
        if (fadeAnimator != null) fadeAnimator.cancel();
        if (Math.abs(target - opacity) < 0.01f) {
            opacity = target;
            return;
        }
        fadeAnimator = ValueAnimator.ofFloat(opacity, target).setDuration(FADE_MS);
        fadeAnimator.addUpdateListener(a -> {
            opacity = (float) a.getAnimatedValue();
            invalidate();
        });
        fadeAnimator.start();
    }

    private void animateMood(boolean pulse) {
        stopMoodAnimation();
        moodAnimator = ValueAnimator.ofFloat(0f, 1f).setDuration(MOOD_ANIMATION_MS);
        moodAnimator.setInterpolator(new LinearInterpolator());
        if (pulse) {
            moodAnimator.setRepeatCount(ValueAnimator.INFINITE);
            moodAnimator.setRepeatMode(ValueAnimator.REVERSE);
        }
        moodAnimator.addUpdateListener(a -> {
            moodProgress = (float) a.getAnimatedValue();
            moodRunning = a.getAnimatedFraction() < 1f || pulse;
            invalidate();
        });
        moodRunning = true;
        moodAnimator.start();
    }

    private void stopMoodAnimation() {
        if (moodAnimator != null) moodAnimator.cancel();
        moodAnimator = null;
        moodProgress = 0;
        moodRunning = false;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopMoodAnimation();
        if (fadeAnimator != null) fadeAnimator.cancel();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (mood == TileMood.HINT) animateMood(true);
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate(); // pressed and focused looks are drawn by hand
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(tileWidth, tileHeight);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float dx = 0, scale = 1;
        float v = moodProgress;
        if (mood == TileMood.WOBBLE && moodRunning) {
            dx = (float) Math.sin(v * Math.PI * 5) * 7 * density * (1 - v);
        } else if (mood == TileMood.GOOD) {
            scale = 1 + (float) Math.sin(Math.min(v, 1f) * Math.PI) * 0.14f;
        } else if (mood == TileMood.HINT) {
            scale = 1 + v * 0.08f;
        }
        if (held) scale *= 1.12f;
        if (isPressed() && active) scale *= 0.93f;

        int[] candy = Wonky.candy(seed);
        int fill = mood == TileMood.GOOD ? Palette.GOOD : candy[0];
        int edge = mood == TileMood.GOOD ? Palette.GOOD_BORDER
                : (mood == TileMood.HINT || held) ? Palette.ACCENT : candy[1];

        float cx = tileWidth / 2f, cy = tileHeight / 2f;
        float shadow = 6 * density;
        canvas.save();
        canvas.translate(dx, 0);
        canvas.rotate(tiltDegrees, cx, cy);
        canvas.scale(scale, scale, cx, cy);
        boolean faded = opacity < 0.995f;
        if (faded) {
            canvas.saveLayerAlpha(-shadow, -shadow, tileWidth + shadow, tileHeight + 2 * shadow,
                    Math.round(opacity * 255));
        }
        // Solid shadow: the same shape, a little lower.
        canvas.save();
        canvas.translate(0, shadow);
        fillPaint.setColor(Palette.alpha(edge, 0.55f));
        canvas.drawPath(outline, fillPaint);
        canvas.restore();

        fillPaint.setColor(fill);
        canvas.drawPath(outline, fillPaint);
        strokePaint.setColor(edge);
        canvas.drawPath(border, strokePaint);
        Fonts.drawCentered(canvas, label, cx, cy, textPaint);
        if (faded) canvas.restore();
        FocusRing.around(canvas, this, outline);
        canvas.restore();
    }
}
