// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.domain.model;

import java.util.Locale;

/** One syllable, for example "MA". */
public final class Syllable {
    private final String text;

    public Syllable(String text) {
        this.text = text;
    }

    public String text() {
        return text;
    }

    /** Key of the voice clip that says this syllable. */
    public String clipKey() {
        return "syl_" + text.toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Syllable && ((Syllable) other).text.equals(text);
    }

    @Override
    public int hashCode() {
        return text.hashCode();
    }

    @Override
    public String toString() {
        return text;
    }
}
