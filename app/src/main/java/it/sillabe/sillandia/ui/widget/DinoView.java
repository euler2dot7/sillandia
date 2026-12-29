// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

/**
 * Dino, the baby dinosaur mascot: curved neck, coral plates on the back,
 * curled tail. It breathes while it waits. Touching it repeats the task.
 */
public final class DinoView extends View {
    private static final int BODY = 0xFF8FCE7B;
    private static final int BODY_DARK = 0xFF5FA24E;
    private static final int BELLY = 0xFFD6F5C9;
    // The plates stay coral: it is Sillandia's signature colour.
    private static final int PLATE = 0xFFF25C78;
    private static final int PLATE_DARK = 0xFFC93A5B;
    private static final int EYE = 0xFF4A3B5C;
    private static final float[][] PLATES = {
        {0.36f, 0.24f, 0.050f}, {0.50f, 0.40f, 0.055f}, {0.63f, 0.40f, 0.055f}, {0.76f, 0.48f, 0.048f},
    };

    private final int w, h;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path silhouette = new Path();
    private final Path smile = new Path();
    private final RectF belly = new RectF();
    private float breath;
    private ValueAnimator breathing;

    /** @param size width of the mascot; its height is 0.78 of that */
    public DinoView(Context context, float size) {
        super(context);
        w = Math.round(size);
        h = Math.round(size * 0.78f);
        buildShapes();
        setContentDescription("Dino");
        setFocusable(true);
    }

    private void buildShapes() {
        // Body, neck, head, tail and legs joined into one outline, so a single
        // stroke goes all the way round.
        Path body = new Path();
        body.addOval(new RectF(w * 0.60f - w * 0.31f, h * 0.70f - h * 0.24f, w * 0.60f + w * 0.31f,
                h * 0.70f + h * 0.24f), Path.Direction.CW);
        Path neck = new Path();
        neck.moveTo(w * 0.30f, h * 0.80f);
        neck.quadTo(w * 0.22f, h * 0.50f, w * 0.15f, h * 0.28f);
        neck.lineTo(w * 0.30f, h * 0.14f);
        neck.quadTo(w * 0.42f, h * 0.44f, w * 0.50f, h * 0.64f);
        neck.close();
        Path head = new Path();
        head.addCircle(w * 0.235f, h * 0.255f, w * 0.115f, Path.Direction.CW);
        Path tail = new Path();
        tail.moveTo(w * 0.74f, h * 0.86f);
        tail.quadTo(w * 0.99f, h * 0.84f, w * 0.965f, h * 0.54f);
        tail.quadTo(w * 0.92f, h * 0.72f, w * 0.70f, h * 0.66f);
        tail.close();
        Path legs = new Path();
        float r = w * 0.04f;
        legs.addRoundRect(new RectF(w * 0.44f, h * 0.80f, w * 0.54f, h * 0.98f), r, r, Path.Direction.CW);
        legs.addRoundRect(new RectF(w * 0.66f, h * 0.80f, w * 0.76f, h * 0.98f), r, r, Path.Direction.CW);

        silhouette.set(body);
        silhouette.op(neck, Path.Op.UNION);
        silhouette.op(head, Path.Op.UNION);
        silhouette.op(tail, Path.Op.UNION);
        silhouette.op(legs, Path.Op.UNION);

        belly.set(w * 0.57f - w * 0.21f, h * 0.82f - h * 0.15f, w * 0.57f + w * 0.21f, h * 0.82f + h * 0.15f);
        smile.moveTo(w * 0.185f, h * 0.315f);
        smile.quadTo(w * 0.235f, h * 0.375f, w * 0.29f, h * 0.30f);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        breathing = ValueAnimator.ofFloat(0f, 1f).setDuration(2600);
        breathing.setRepeatCount(ValueAnimator.INFINITE);
        breathing.setRepeatMode(ValueAnimator.REVERSE);
        breathing.setInterpolator(new AccelerateDecelerateInterpolator());
        breathing.addUpdateListener(a -> {
            breath = (float) a.getAnimatedValue();
            invalidate();
        });
        breathing.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (breathing != null) breathing.cancel();
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.save();
        canvas.scale(1.015f - breath * 0.025f, 0.97f + breath * 0.05f, w / 2f, h);

        // Plates first: the body covers their base.
        for (float[] plate : PLATES) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(PLATE);
            canvas.drawCircle(w * plate[0], h * plate[1], w * plate[2], paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(w * 0.012f);
            paint.setColor(PLATE_DARK);
            canvas.drawCircle(w * plate[0], h * plate[1], w * plate[2], paint);
        }

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(BODY);
        canvas.drawPath(silhouette, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(w * (isFocused() ? 0.036f : 0.018f));
        paint.setColor(isFocused() ? EYE : BODY_DARK);
        canvas.drawPath(silhouette, paint);

        // Pale belly, kept inside the outline.
        canvas.save();
        canvas.clipPath(silhouette);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(BELLY);
        canvas.drawOval(belly, paint);
        canvas.restore();

        // Big happy eyes.
        float[][] eyes = {{w * 0.195f, h * 0.225f}, {w * 0.28f, h * 0.215f}};
        for (float[] eye : eyes) {
            paint.setColor(0xFFFFFFFF);
            canvas.drawCircle(eye[0], eye[1], w * 0.045f, paint);
            paint.setColor(EYE);
            canvas.drawCircle(eye[0] + w * 0.008f, eye[1] + h * 0.008f, w * 0.024f, paint);
            paint.setColor(0xFFFFFFFF);
            canvas.drawCircle(eye[0] - w * 0.006f, eye[1] - h * 0.01f, w * 0.008f, paint);
        }

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(w * 0.018f);
        paint.setColor(BODY_DARK);
        canvas.drawPath(smile, paint);
        paint.setStrokeCap(Paint.Cap.BUTT);

        // Nostril and rosy cheek.
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(w * 0.148f, h * 0.245f, w * 0.009f, paint);
        paint.setColor(0x8CFF9BAF);
        canvas.drawCircle(w * 0.315f, h * 0.29f, w * 0.024f, paint);
        canvas.restore();
    }
}
