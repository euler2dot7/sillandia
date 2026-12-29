// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;
import it.sillabe.sillandia.ui.theme.Palette;

/**
 * The prehistoric landscape behind every screen, painted in layers like a
 * picture book: graded sky, radiant sun, drifting clouds, far mountains in
 * the haze, a smoking volcano, gliding pterosaurs, hills with palms and ferns.
 */
public final class SceneryView extends View {
    private static final long LOOP_MS = 60_000;
    private static final long FRAME_MS = 33;

    private static final float[][] RANGE_FAR = {
        {0.10f, 0.16f}, {0.28f, 0.10f}, {0.46f, 0.19f}, {0.62f, 0.12f}, {0.80f, 0.20f}, {0.95f, 0.13f},
    };
    private static final float[][] RANGE_NEAR = {
        {0.16f, 0.11f}, {0.38f, 0.15f}, {0.58f, 0.09f}, {0.76f, 0.14f}, {0.92f, 0.08f},
    };
    private static final float[][] PALM_FRONDS = {
        {-2.6f, 1.0f}, {-2.0f, 1.15f}, {-1.2f, 1.1f}, {-0.5f, 1.0f}, {0.1f, 0.85f},
    };
    private static final float[][] FERN_FRONDS = {{-1.0f, 0.75f}, {-0.45f, 1.0f}, {0.45f, 1.0f}, {1.0f, 0.75f}};
    private static final float[][] FLOWERS = {{0.42f, 0.975f}, {0.70f, 0.965f}, {0.16f, 0.985f}};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private Shader sky, sunHalo, craterGlow, farHill, nearHill;
    private float w, h, d;

    public SceneryView(Context context) {
        super(context);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        w = width;
        h = height;
        d = Math.min(w, h);
        sky = new LinearGradient(0, 0, 0, h,
                new int[]{Palette.SKY_TOP, Palette.SKY_BOTTOM, 0xFFF2F6E4, 0xFFE9F2DC},
                new float[]{0f, 0.55f, 0.8f, 1f}, Shader.TileMode.CLAMP);
        sunHalo = new RadialGradient(w * 0.80f, h * 0.30f, d * 0.07f * 2.6f,
                Palette.alpha(Palette.SUN, 0.28f), Palette.alpha(Palette.SUN, 0f), Shader.TileMode.CLAMP);
        craterGlow = new RadialGradient(w * 0.20f, h * 0.94f - d * 0.38f, d * 0.065f * 1.6f,
                Palette.alpha(Palette.LAVA, 0.5f), Palette.alpha(Palette.LAVA, 0f), Shader.TileMode.CLAMP);
        farHill = new LinearGradient(0, h * 0.75f, 0, h, Palette.HILL_FAR, 0xFF96CC7E, Shader.TileMode.CLAMP);
        nearHill = new LinearGradient(0, h * 0.86f, 0, h * 0.93f, 0xFF93D57C, Palette.HILL_NEAR,
                Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (sky == null) return;
        float t = (SystemClock.uptimeMillis() % LOOP_MS) / (float) LOOP_MS; // 0..1 over a minute

        fill(0);
        paint.setShader(sky);
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);

        sun(canvas, t);
        mountains(canvas);
        volcano(canvas, t);
        // Three drifting clouds at different heights and speeds.
        cloud(canvas, ((t * 1.0f) % 1.3f - 0.15f) * w, h * 0.10f, w * 0.055f, 0.92f);
        cloud(canvas, ((t * 0.6f + 0.5f) % 1.3f - 0.15f) * w, h * 0.22f, w * 0.04f, 0.85f);
        cloud(canvas, ((t * 0.8f + 0.25f) % 1.3f - 0.15f) * w, h * 0.16f, w * 0.03f, 0.65f);
        pterosaurs(canvas, t);
        hills(canvas);

        postInvalidateDelayed(FRAME_MS);
    }

    private void fill(int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
    }

    private void stroke(int color, float width) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(width);
        paint.setColor(color);
    }

    private void sun(Canvas canvas, float t) {
        float cx = w * 0.80f, cy = h * 0.30f, r = d * 0.07f;
        fill(0xFFFFFFFF);
        paint.setShader(sunHalo);
        canvas.drawCircle(cx, cy, r * 2.6f, paint);
        paint.setShader(null);
        stroke(Palette.alpha(Palette.SUN, 0.55f), r * 0.22f);
        for (int i = 0; i < 12; i++) {
            double a = t * 2 * Math.PI / 6 + i * Math.PI / 6;
            float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
            canvas.drawLine(cx + cos * r * 1.35f, cy + sin * r * 1.35f, cx + cos * r * 1.9f, cy + sin * r * 1.9f, paint);
        }
        fill(Palette.SUN);
        canvas.drawCircle(cx, cy, r, paint);
        fill(0xFFFFDD75);
        canvas.drawCircle(cx, cy, r * 0.75f, paint);
    }

    /** Two ranges of mountains, paler towards the horizon. */
    private void mountains(Canvas canvas) {
        range(canvas, h * 0.86f, RANGE_FAR, Palette.alpha(0xFFB9C9D8, 0.55f));
        range(canvas, h * 0.88f, RANGE_NEAR, Palette.alpha(0xFFA6BFA9, 0.6f));
    }

    private void range(Canvas canvas, float base, float[][] peaks, int color) {
        path.reset();
        path.moveTo(0, base);
        for (float[] peak : peaks) path.lineTo(w * peak[0], base - d * peak[1]);
        path.lineTo(w, base);
        path.close();
        fill(color);
        canvas.drawPath(path, paint);
    }

    private void volcano(Canvas canvas, float t) {
        float cx = w * 0.20f, baseY = h * 0.94f, tipY = baseY - d * 0.38f;
        float craterHalf = d * 0.065f, baseHalf = d * 0.22f;

        // A cone with a lit side and a shaded side (the sun is on the right).
        path.reset();
        path.moveTo(cx - baseHalf, baseY);
        path.lineTo(cx - craterHalf, tipY);
        path.lineTo(cx, tipY);
        path.lineTo(cx, baseY);
        path.close();
        fill(Palette.VOLCANO_DARK);
        canvas.drawPath(path, paint);
        path.reset();
        path.moveTo(cx + baseHalf, baseY);
        path.lineTo(cx + craterHalf, tipY);
        path.lineTo(cx, tipY);
        path.lineTo(cx, baseY);
        path.close();
        fill(Palette.VOLCANO);
        canvas.drawPath(path, paint);

        fill(0xFFFFFFFF);
        paint.setShader(craterGlow);
        canvas.drawCircle(cx, tipY, craterHalf * 1.6f, paint);
        paint.setShader(null);
        fill(0xFF5E463C);
        rect.set(cx - craterHalf * 1.15f, tipY - d * 0.011f, cx + craterHalf * 1.15f, tipY + d * 0.011f);
        canvas.drawOval(rect, paint);

        // Lava running down the shaded side.
        path.reset();
        path.moveTo(cx - craterHalf * 0.5f, tipY + d * 0.008f);
        path.quadTo(cx - craterHalf * 0.9f, tipY + d * 0.05f, cx - craterHalf * 1.5f, tipY + d * 0.10f);
        stroke(Palette.LAVA, d * 0.016f);
        canvas.drawPath(path, paint);

        // Puffs of smoke that rise and fade.
        for (int k = 0; k < 3; k++) {
            float p = (t * 3 + k / 3f) % 1f;
            float px = cx + (float) Math.sin((p * 2 + k) * Math.PI) * d * 0.018f + p * d * 0.03f;
            float py = tipY - d * 0.012f - p * d * 0.13f;
            fill(Palette.alpha(Palette.CLOUD, (1 - p) * 0.55f));
            canvas.drawCircle(px, py, d * (0.012f + p * 0.02f), paint);
        }
    }

    /** They glide slowly from right to left, at different heights. */
    private void pterosaurs(Canvas canvas, float t) {
        stroke(Palette.alpha(0xFF8A7A9B, 0.7f), d * 0.006f);
        for (int k = 0; k < 2; k++) {
            float px = (1.2f - ((t * (k == 0 ? 1.0f : 0.7f) + k * 0.4f) % 1.4f)) * w;
            float py = h * (0.12f + 0.07f * k) + (float) Math.sin((t * 8 + k) * Math.PI) * d * 0.01f;
            float s = d * (0.022f - 0.006f * k);
            float flap = (float) Math.sin((t * 30 + k * 2) * Math.PI) * s * 0.35f;
            path.reset();
            path.moveTo(px - s, py + flap * 0.4f);
            path.quadTo(px - s * 0.5f, py - s * 0.5f - flap, px, py);
            path.quadTo(px + s * 0.5f, py - s * 0.5f - flap, px + s, py + flap * 0.4f);
            canvas.drawPath(path, paint);
        }
    }

    private void hills(Canvas canvas) {
        // Far hill. Solid colour: with transparency the mountains would show through as grey triangles.
        path.reset();
        path.moveTo(0, h);
        path.lineTo(0, h * 0.88f);
        path.quadTo(w * 0.25f, h * 0.78f, w * 0.5f, h * 0.87f);
        path.quadTo(w * 0.75f, h * 0.95f, w, h * 0.85f);
        path.lineTo(w, h);
        path.close();
        fill(0xFFFFFFFF);
        paint.setShader(farHill);
        canvas.drawPath(path, paint);
        paint.setShader(null);

        palm(canvas, w * 0.47f, h * 0.862f, d * 0.052f, false);
        palm(canvas, w * 0.56f, h * 0.882f, d * 0.040f, true);

        // Near hill, with light on its edge.
        path.reset();
        path.moveTo(0, h);
        path.lineTo(0, h * 0.94f);
        path.quadTo(w * 0.35f, h * 1.02f, w * 0.6f, h * 0.94f);
        path.quadTo(w * 0.85f, h * 0.88f, w, h * 0.94f);
        path.lineTo(w, h);
        path.close();
        fill(0xFFFFFFFF);
        paint.setShader(nearHill);
        canvas.drawPath(path, paint);
        paint.setShader(null);

        fern(canvas, w * 0.30f, h * 0.97f, d * 0.035f);
        fern(canvas, w * 0.56f, h * 0.965f, d * 0.028f);
        fern(canvas, w * 0.87f, h * 0.96f, d * 0.032f);

        for (float[] flower : FLOWERS) {
            float cx = w * flower[0], cy = h * flower[1];
            fill(0xFFF7A6B8);
            for (int i = 0; i < 5; i++) {
                double a = i * 2 * Math.PI / 5;
                canvas.drawCircle(cx + (float) Math.cos(a) * d * 0.007f, cy + (float) Math.sin(a) * d * 0.007f,
                        d * 0.005f, paint);
            }
            fill(0xFFFFE08A);
            canvas.drawCircle(cx, cy, d * 0.004f, paint);
        }
    }

    private void palm(Canvas canvas, float baseX, float baseY, float s, boolean flip) {
        float dir = flip ? -1f : 1f;
        float topX = baseX + dir * s * 0.35f, topY = baseY - s * 1.5f;
        path.reset();
        path.moveTo(baseX, baseY);
        path.quadTo(baseX + dir * s * 0.05f, baseY - s * 0.9f, topX, topY);
        stroke(0xFF8A6D5C, s * 0.18f);
        canvas.drawPath(path, paint);
        stroke(0xFF6FB86A, s * 0.14f);
        for (float[] frond : PALM_FRONDS) {
            double a = frond[0] + (flip ? Math.PI - 2 * frond[0] : 0);
            float cos = (float) Math.cos(a), sin = (float) Math.sin(a), len = frond[1];
            path.reset();
            path.moveTo(topX, topY);
            path.quadTo(topX + cos * s * len * 0.55f, topY + (sin - 0.35f) * s * len * 0.55f,
                    topX + cos * s * len, topY + sin * s * len);
            canvas.drawPath(path, paint);
        }
    }

    private void fern(Canvas canvas, float baseX, float baseY, float r) {
        stroke(Palette.FERN, r * 0.22f);
        for (float[] frond : FERN_FRONDS) {
            path.reset();
            path.moveTo(baseX, baseY);
            path.quadTo(baseX + frond[0] * r * 1.1f, baseY - r * frond[1] * 1.6f,
                    baseX + frond[0] * r * 2.0f, baseY - r * frond[1] * 2.1f);
            canvas.drawPath(path, paint);
        }
    }

    private void cloud(Canvas canvas, float cx, float cy, float r, float alpha) {
        fill(Palette.alpha(Palette.CLOUD, alpha));
        canvas.drawCircle(cx, cy, r, paint);
        canvas.drawCircle(cx + r * 1.1f, cy + r * 0.25f, r * 0.75f, paint);
        canvas.drawCircle(cx - r * 1.05f, cy + r * 0.3f, r * 0.65f, paint);
        canvas.drawCircle(cx + r * 0.2f, cy + r * 0.45f, r * 0.8f, paint);
    }
}
