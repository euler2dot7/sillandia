// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.LinearInterpolator;
import it.sillabe.sillandia.ui.theme.Palette;

/**
 * The river of syllables: bands of water on which tiles drift slowly on
 * leaves, in alternating directions, and come back in from the other side.
 * No timer and no pressure: what passes, passes again.
 */
public final class RiverView extends ViewGroup {

    /** Told when a leaf (the area around a tile) is touched. */
    public interface LeafListener {
        void onLeafTapped(int index);
    }

    private static final int BANDS = 3;
    /** Crossings of the screen per minute, per band. Whole numbers, so the one-minute loop restarts unseen. */
    private static final float[] CYCLES_PER_BAND = {4f, 3f, 5f};
    private static final long LOOP_MS = 60_000;

    private final float tileWidth, tileHeight;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF leaf = new RectF();
    private float[] tileX = new float[0], tileY = new float[0];
    private ValueAnimator flow;
    private LeafListener leafListener;

    /** Debug builds only: write where the tiles are to the log, for tests that drive a device. */
    public static boolean trace;
    private static final long TRACE_EVERY_MS = 300;
    private long tracedAt;
    private float[] tracedX = new float[0];
    private final int[] onScreen = new int[2];

    public RiverView(Context context, float tileWidth, float tileHeight) {
        super(context);
        this.tileWidth = tileWidth;
        this.tileHeight = tileHeight;
        setWillNotDraw(false);
        final float radius = 28 * getResources().getDisplayMetrics().density;
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        setClipToOutline(true);
    }

    public void setLeafListener(LeafListener listener) {
        leafListener = listener;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        flow = ValueAnimator.ofFloat(0f, 1f).setDuration(LOOP_MS);
        flow.setRepeatCount(ValueAnimator.INFINITE);
        flow.setInterpolator(new LinearInterpolator());
        flow.addUpdateListener(a -> place((float) a.getAnimatedValue()));
        flow.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (flow != null) flow.cancel();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED);
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), MeasureSpec.getSize(heightSpec));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            child.layout(0, 0, child.getMeasuredWidth(), child.getMeasuredHeight());
        }
        place(flow == null ? 0 : (float) flow.getAnimatedValue());
    }

    /** Moves every tile to where it is at time {@code t} (0..1 over a minute). */
    private void place(float t) {
        int count = getChildCount();
        if (tileX.length != count) {
            tileX = new float[count];
            tileY = new float[count];
        }
        float width = getWidth(), bandHeight = getHeight() / (float) BANDS;
        float travel = width + tileWidth;
        for (int i = 0; i < count; i++) {
            int band = i % BANDS, slot = i / BANDS;
            int slotsInBand = (count - band - 1) / BANDS + 1;
            // Evenly spread along the band to begin with, then drifting with time.
            float position = (slot / (float) slotsInBand + t * CYCLES_PER_BAND[band]) % 1f;
            if (band % 2 == 1) position = 1f - position; // alternating directions
            // A gentle bob, like a leaf on water.
            float bob = (float) Math.sin((t * 40 + i) * Math.PI) * bandHeight * 0.04f;
            tileX[i] = position * travel - tileWidth;
            tileY[i] = band * bandHeight + (bandHeight - tileHeight) / 2 + bob;
            View child = getChildAt(i);
            child.setTranslationX(tileX[i]);
            child.setTranslationY(tileY[i]);
        }
        invalidate();
        if (trace) trace();
    }

    private void trace() {
        long now = android.os.SystemClock.uptimeMillis();
        if (now - tracedAt < TRACE_EVERY_MS || getWidth() == 0) return;
        getLocationOnScreen(onScreen);
        StringBuilder line = new StringBuilder("river");
        boolean known = tracedX.length == tileX.length;
        for (int i = 0; i < tileX.length; i++) {
            float speed = known ? (tileX[i] - tracedX[i]) * 1000f / (now - tracedAt) : 0;
            line.append(' ').append(getChildAt(i).getContentDescription())
                    .append(':').append(Math.round(onScreen[0] + tileX[i] + tileWidth / 2))
                    .append(':').append(Math.round(onScreen[1] + tileY[i] + tileHeight / 2))
                    .append(':').append(Math.round(speed))
                    .append(getChildAt(i).isFocused() ? ":focus" : "");
        }
        line.append(" span:").append(onScreen[0]).append(':').append(onScreen[0] + getWidth());
        tracedX = tileX.clone();
        tracedAt = now;
        android.util.Log.d("Sillandia", line.toString());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float bandHeight = getHeight() / (float) BANDS;
        paint.setStyle(Paint.Style.FILL);
        for (int band = 0; band < BANDS; band++) {
            paint.setColor(band % 2 == 0 ? Palette.RIVER_WATER : Palette.RIVER_WATER_DEEP);
            canvas.drawRect(0, band * bandHeight, getWidth(), (band + 1) * bandHeight, paint);
        }
        // The leaf each tile rests on.
        paint.setColor(Palette.FERN);
        for (int i = 0; i < tileX.length; i++) {
            leaf.set(tileX[i] - tileWidth * 0.025f, tileY[i] + tileHeight * 0.84f,
                    tileX[i] + tileWidth * 1.025f, tileY[i] + tileHeight * 1.22f);
            canvas.drawOval(leaf, paint);
        }
    }

    /**
     * Remote keys. Android looks for the next view by where views were laid out, and every
     * tile is laid out in the same corner and only then moved, so it cannot tell them apart.
     * Here left and right go to the neighbour on the same band (round the bend at the ends),
     * up and down to the nearest tile on the next band.
     */
    @Override
    public View focusSearch(View focused, int direction) {
        int from = indexOfChild(focused);
        if (from < 0 || tileX.length != getChildCount()) return super.focusSearch(focused, direction);
        int band = from % BANDS, best = -1;
        float bestDistance = Float.MAX_VALUE;
        if (direction == FOCUS_LEFT || direction == FOCUS_RIGHT) {
            float travel = getWidth() + tileWidth;
            for (int i = band; i < tileX.length; i += BANDS) {
                if (i == from) continue;
                float distance = (tileX[i] - tileX[from]) * (direction == FOCUS_RIGHT ? 1 : -1);
                if (distance <= 0) distance += travel;
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = i;
                }
            }
            return best >= 0 ? getChildAt(best) : focused;
        }
        if (direction == FOCUS_UP || direction == FOCUS_DOWN) {
            int target = band + (direction == FOCUS_DOWN ? 1 : -1);
            if (target >= BANDS) return focused;
            if (target < 0) return super.focusSearch(focused, direction);
            for (int i = target; i < tileX.length; i += BANDS) {
                float distance = Math.abs(tileX[i] - tileX[from]);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = i;
                }
            }
            return best >= 0 ? getChildAt(best) : focused;
        }
        return super.focusSearch(focused, direction);
    }

    /** For a small finger, leaf and tile are the same thing: a touch just below a tile counts. */
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_UP && leafListener != null) {
            for (int i = tileX.length - 1; i >= 0; i--) {
                if (event.getX() >= tileX[i] && event.getX() <= tileX[i] + tileWidth
                        && event.getY() >= tileY[i] && event.getY() <= tileY[i] + tileHeight * 1.22f) {
                    leafListener.onLeafTapped(i);
                    break;
                }
            }
        }
        return true;
    }
}
