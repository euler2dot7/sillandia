// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.theme;

/**
 * The sizes a screen is laid out with. Everything is designed on a 400-unit
 * wide phone or a 720-unit tablet and scaled to the real screen, so tiles
 * keep their proportions on any device.
 */
public final class Metrics {
    /** Screen size in pixels. */
    public final int width, height;
    public final float density;
    /** Shorter side in pixels and in density-independent units. */
    public final float shortPx, shortDp;
    /** Large layout: tablets, and TVs whatever their size. */
    public final boolean tablet;
    public final boolean wide;
    public final boolean tv;
    private final float scale;

    public Metrics(int width, int height, float density, boolean tv) {
        this.width = width;
        this.height = height;
        this.density = density;
        this.tv = tv;
        shortPx = Math.min(width, height);
        shortDp = shortPx / density;
        tablet = tv || shortDp >= 600;
        wide = width > height;
        scale = shortDp / (tablet ? 720f : 400f);
    }

    /** Pixels for a fixed size given in density-independent units. */
    public float dp(float units) {
        return units * density;
    }

    /** Pixels for a design size that grows with the screen. */
    public float scaled(float designUnits) {
        return designUnits * scale * density;
    }

    /** Picks the design size for this kind of device and scales it. */
    public float scaled(float onTablet, float onPhone) {
        return scaled(tablet ? onTablet : onPhone);
    }
}
