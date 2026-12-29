// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.theme;

import java.util.Random;

/**
 * The hand-made look: every tile gets its own slightly crooked shape, tilt
 * and colour, always the same for the same seed text, like home-made biscuits.
 */
public final class Wonky {
    private Wonky() {
    }

    /** Corner radii for Path.addRoundRect: top-left, top-right, bottom-right, bottom-left (x and y each). */
    public static float[] radii(String seed, float base) {
        Random random = new Random(seed.hashCode());
        float topLeft = corner(random, base), topRight = corner(random, base);
        float bottomLeft = corner(random, base), bottomRight = corner(random, base);
        return new float[]{topLeft, topLeft, topRight, topRight, bottomRight, bottomRight, bottomLeft, bottomLeft};
    }

    private static float corner(Random random, float base) {
        return base * (0.75f + random.nextFloat() * 0.7f);
    }

    /** A small rotation, at most about two degrees. */
    public static float tiltDegrees(String seed) {
        Random random = new Random(seed.hashCode() / 3 + 7);
        return (float) Math.toDegrees((random.nextDouble() - 0.5) * 0.06);
    }

    /** The (fill, border) pair for a seed. */
    public static int[] candy(String seed) {
        return Palette.CANDY[Math.abs(seed.hashCode() % Palette.CANDY.length)];
    }
}
