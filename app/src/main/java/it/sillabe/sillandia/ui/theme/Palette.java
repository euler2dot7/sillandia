// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.theme;

import android.graphics.Color;

/** The colours of Sillandia: warm pastels, strong contrast on text. */
public final class Palette {
    public static final int SKY_TOP = 0xFFFFE9C9;
    public static final int SKY_BOTTOM = 0xFFFFF8EC;
    public static final int HILL_FAR = 0xFFA9DB8E;
    public static final int HILL_NEAR = 0xFF7FC468;
    public static final int SUN = 0xFFFFC93C;
    public static final int INK = 0xFF4A3B5C;
    public static final int INK_SOFT = 0xFF7A6B8C;
    public static final int CLOUD = 0xFFFFFFFF;

    // Prehistory: volcano, ferns and the river of syllables.
    public static final int VOLCANO = 0xFF9C7A6B;
    public static final int VOLCANO_DARK = 0xFF7C5F53;
    public static final int LAVA = 0xFFFF8A5C;
    public static final int FERN = 0xFF5FAF6A;
    public static final int RIVER_WATER = 0xFFBFE3F5;
    public static final int RIVER_WATER_DEEP = 0xFFA8D6EE;

    public static final int GOOD = 0xFF7BD389;
    public static final int GOOD_BORDER = 0xFF4CAF66;
    /** Warm orange used for highlights: hints, the active slot, bubbles and pills. */
    public static final int ACCENT = 0xFFF7B267;

    /** "Candy" colours of the tiles: pairs of (fill, darker border). */
    public static final int[][] CANDY = {
        {0xFFFFD3DE, 0xFFE798AF}, // strawberry
        {0xFFC9E9FF, 0xFF8FC4E8}, // sky
        {0xFFFFE8B3, 0xFFE8C06E}, // honey
        {0xFFD6F5C9, 0xFF9BD584}, // mint
        {0xFFE8DAFF, 0xFFBFA3EC}, // lavender
        {0xFFFFDCC2, 0xFFF0B183}, // peach
    };

    private Palette() {
    }

    /** The colour with its opacity replaced; {@code alpha} is 0..1. */
    public static int alpha(int color, float alpha) {
        return Color.argb(Math.round(255 * Math.max(0f, Math.min(1f, alpha))),
                Color.red(color), Color.green(color), Color.blue(color));
    }
}
