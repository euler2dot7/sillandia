// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.domain.model;

import java.util.Collections;
import java.util.List;

/** The question asked in one round of each game. */
public final class Rounds {
    private Rounds() {
    }

    /** "Listen and touch": one syllable is heard, three are shown. */
    public static final class Listen {
        public final Syllable target;
        public final List<Syllable> choices;

        public Listen(Syllable target, List<Syllable> choices) {
            this.target = target;
            this.choices = Collections.unmodifiableList(choices);
        }
    }

    /** "Build the word": its syllables, shuffled, to be put in order. */
    public static final class Build {
        public final WordItem word;
        public final List<String> pieces;

        public Build(WordItem word, List<String> pieces) {
            this.word = word;
            this.pieces = Collections.unmodifiableList(pieces);
        }
    }

    /** "The first syllable": which syllable does the word begin with. */
    public static final class First {
        public final WordItem word;
        public final List<Syllable> choices;

        public First(WordItem word, List<Syllable> choices) {
            this.word = word;
            this.choices = Collections.unmodifiableList(choices);
        }

        public Syllable answer() {
            return word.firstSyllable();
        }
    }

    /** "Find the picture": a word is heard, three pictures are shown. */
    public static final class Match {
        public final WordItem word;
        public final List<WordItem> choices;

        public Match(WordItem word, List<WordItem> choices) {
            this.word = word;
            this.choices = Collections.unmodifiableList(choices);
        }
    }

    /** "The river of syllables": many choices drifting on the water. */
    public static final class River {
        public final Syllable target;
        public final List<Syllable> choices;

        public River(Syllable target, List<Syllable> choices) {
            this.target = target;
            this.choices = Collections.unmodifiableList(choices);
        }
    }
}
