// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.domain.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** A word of the game, split into syllables, with the emoji that pictures it. */
public final class WordItem {
    private final List<String> syllables;
    private final String emoji;

    public WordItem(String emoji, String... syllables) {
        this.emoji = emoji;
        this.syllables = Collections.unmodifiableList(Arrays.asList(syllables));
    }

    public List<String> syllables() {
        return syllables;
    }

    public String emoji() {
        return emoji;
    }

    public String text() {
        return String.join("", syllables);
    }

    /** Key of the voice clip that says the whole word. */
    public String clipKey() {
        return "word_" + text().toLowerCase(Locale.ROOT);
    }

    public Syllable firstSyllable() {
        return new Syllable(syllables.get(0));
    }

    @Override
    public String toString() {
        return text();
    }
}
