// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.data;

import it.sillabe.sillandia.domain.model.Syllable;
import it.sillabe.sillandia.domain.model.WordItem;
import it.sillabe.sillandia.domain.port.ContentRepository;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Italian material: plain consonant-vowel syllables and two- to four-syllable
 * words from a four-year-old's vocabulary, each with a recognisable emoji.
 */
public final class ItalianContent implements ContentRepository {
    private static final String[] CONSONANTS = {
        "M", "P", "L", "N", "T", "D", "B", "F", "V", "R", "S", "C", "G", "Z",
    };
    private static final String[] VOWELS = {"A", "E", "I", "O", "U"};

    private static final List<WordItem> WORDS = Collections.unmodifiableList(Arrays.asList(
        new WordItem("🍎", "ME", "LA"),
        new WordItem("🌙", "LU", "NA"),
        new WordItem("🏠", "CA", "SA"),
        new WordItem("☀️", "SO", "LE"),
        new WordItem("🐸", "RA", "NA"),
        new WordItem("🚢", "NA", "VE"),
        new WordItem("🍞", "PA", "NE"),
        new WordItem("🐭", "TO", "PO"),
        new WordItem("🏺", "VA", "SO"),
        new WordItem("🍐", "PE", "RA"),
        new WordItem("☝️", "DI", "TO"),
        new WordItem("✋", "MA", "NO"),
        new WordItem("🐶", "CA", "NE"),
        new WordItem("🐝", "A", "PE"),
        new WordItem("🍇", "U", "VA"),
        new WordItem("🧚", "FA", "TA"),
        new WordItem("🌹", "RO", "SA"),
        new WordItem("🌲", "PI", "NO"),
        new WordItem("🪑", "SE", "DI", "A"),
        new WordItem("🍌", "BA", "NA", "NA"),
        new WordItem("🌾", "FA", "RI", "NA"),
        new WordItem("🥔", "PA", "TA", "TA"),
        new WordItem("🍋", "LI", "MO", "NE"),
        new WordItem("📷", "CA", "ME", "RA"),
        new WordItem("🐋", "BA", "LE", "NA"),
        new WordItem("🥤", "BE", "RE"),
        new WordItem("🚲", "BI", "CI"),
        new WordItem("🐍", "BO", "A"),
        new WordItem("🕳️", "BU", "CO"),
        new WordItem("🍽️", "CE", "NA"),
        new WordItem("🍒", "CI", "LIE", "GIA"),
        new WordItem("🐈", "CO", "DA"),
        new WordItem("🧊", "CU", "BO"),
        new WordItem("🎲", "DA", "DO"),
        new WordItem("🏜️", "DE", "SER", "TO"),
        new WordItem("🎁", "DO", "NO"),
        new WordItem("2️⃣", "DU", "E"),
        new WordItem("🎉", "FE", "STA"),
        new WordItem("🧵", "FI", "LO"),
        new WordItem("🦭", "FO", "CA"),
        new WordItem("💨", "FU", "MO"),
        new WordItem("🏁", "GA", "RA"),
        new WordItem("❄️", "GE", "LO"),
        new WordItem("🦒", "GI", "RAF", "FA"),
        new WordItem("👄", "GO", "LA"),
        new WordItem("🦉", "GU", "FO"),
        new WordItem("🍯", "MI", "E", "LE"),
        new WordItem("🧱", "MU", "RO"),
        new WordItem("🪺", "NI", "DO"),
        new WordItem("☁️", "NU", "BE"),
        new WordItem("🐆", "PU", "MA"),
        new WordItem("👑", "RE"),
        new WordItem("🚰", "RU", "BI", "NET", "TO"),
        new WordItem("🧜", "SI", "RE", "NA"),
        new WordItem("🍅", "SU", "GO"),
        new WordItem("📱", "TE", "LE", "FO", "NO"),
        new WordItem("🐯", "TI", "GRE"),
        new WordItem("🧪", "TU", "BO"),
        new WordItem("🌸", "VI", "O", "LA"),
        new WordItem("✈️", "VO", "LO"),
        new WordItem("🎒", "ZA", "I", "NO"),
        new WordItem("🦓", "ZE", "BRA"),
        new WordItem("🧔", "ZI", "O"),
        new WordItem("🦁", "ZO", "O"),
        new WordItem("🪈", "ZU", "FO", "LO"),
        new WordItem("🪡", "A", "GO"),
        new WordItem("🪽", "A", "LA"),
        new WordItem("🪩", "A", "MO"),
        new WordItem("🏝️", "I", "SO", "LA"),
        new WordItem("🪿", "O", "CA"),
        new WordItem("🪙", "O", "RO"),
        new WordItem("1️⃣", "U", "NO")));

    private final List<Syllable> syllables;

    public ItalianContent() {
        List<Syllable> all = new ArrayList<>();
        for (String consonant : CONSONANTS) {
            for (String vowel : VOWELS) all.add(new Syllable(consonant + vowel));
        }
        syllables = Collections.unmodifiableList(all);
    }

    @Override
    public List<Syllable> syllables() {
        return syllables;
    }

    @Override
    public List<WordItem> words() {
        return WORDS;
    }
}
