// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.presentation;

/** How a tile looks and behaves right now. */
public enum TileMood {
    IDLE,
    /** The right answer: turns green and bounces. */
    GOOD,
    /** A wrong answer, just touched: shakes its head. */
    WOBBLE,
    /** A wrong answer already tried: stays faded. */
    DIM,
    /** The right answer, pulsing as a hint after two mistakes. */
    HINT,
    /** A piece already placed in the word. */
    USED
}
