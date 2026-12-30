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
 * English material. English spelling is not regular, so only syllables that
 * follow the common reading rules are used, and each one always has the same
 * sound: a syllable that ends in a consonant has a short vowel (CAT, RAB), one
 * that ends in a vowel has a long one (TI, RO), and the endings -ER, -Y and
 * -LE are fixed. Words that break these rules (banana, tomato) are left out.
 */
public final class EnglishContent implements ContentRepository {
    /**
     * The syllables of "listen" and "river": short, closed, and everyday
     * words themselves. Fourteen for each vowel, one row per vowel.
     */
    private static final String[] SHORT = {
        "BAT", "CAT", "HAT", "MAT", "SAT", "RAT", "CAN", "FAN", "MAN", "VAN", "CAP", "MAP", "NAP", "TAP",
        "BED", "RED", "WEB", "HEN", "PEN", "TEN", "DEN", "JET", "NET", "PET", "WET", "VET", "LEG", "YES",
        "BIG", "DIG", "PIG", "WIG", "SIT", "HIT", "KIT", "BIT", "DIP", "LIP", "ZIP", "TIP", "KID", "LID",
        "DOG", "LOG", "FOG", "JOG", "HOP", "MOP", "TOP", "POP", "HOT", "POT", "DOT", "BOX", "FOX", "MOM",
        "BUG", "HUG", "MUG", "RUG", "SUN", "BUN", "FUN", "RUN", "CUP", "PUP", "BUS", "NUT", "HUT", "TUB",
    };

    private static final List<WordItem> WORDS = Collections.unmodifiableList(Arrays.asList(
        new WordItem("🐱", "CAT"),
        new WordItem("🐶", "DOG"),
        new WordItem("🐷", "PIG"),
        new WordItem("🐛", "BUG"),
        new WordItem("🦊", "FOX"),
        new WordItem("🦇", "BAT"),
        new WordItem("☀️", "SUN"),
        new WordItem("🚌", "BUS"),
        new WordItem("🛏️", "BED"),
        new WordItem("🎩", "HAT"),
        new WordItem("📦", "BOX"),
        new WordItem("🗺️", "MAP"),
        new WordItem("🚐", "VAN"),
        new WordItem("🖊️", "PEN"),
        new WordItem("🕸️", "WEB"),
        new WordItem("🦵", "LEG"),
        new WordItem("🔟", "TEN"),
        new WordItem("🐰", "RAB", "BIT"),
        new WordItem("🧺", "BAS", "KET"),
        new WordItem("🧲", "MAG", "NET"),
        new WordItem("🎃", "PUMP", "KIN"),
        new WordItem("🎾", "TEN", "NIS"),
        new WordItem("🍋", "LEM", "ON"),
        new WordItem("🐉", "DRAG", "ON"),
        new WordItem("🐫", "CAM", "EL"),
        new WordItem("🥗", "SAL", "AD"),
        new WordItem("7️⃣", "SEV", "EN"),
        new WordItem("🪐", "PLAN", "ET"),
        new WordItem("🚀", "ROCK", "ET"),
        new WordItem("🧥", "JACK", "ET"),
        new WordItem("🌇", "SUN", "SET"),
        new WordItem("🛁", "BATH", "TUB"),
        new WordItem("👾", "MON", "STER"),
        new WordItem("🐹", "HAM", "STER"),
        new WordItem("🔨", "HAM", "MER"),
        new WordItem("🪜", "LAD", "DER"),
        new WordItem("✉️", "LET", "TER"),
        new WordItem("🧈", "BUT", "TER"),
        new WordItem("🌶️", "PEP", "PER"),
        new WordItem("🍬", "CAN", "DY"),
        new WordItem("🧸", "TED", "DY"),
        new WordItem("🐯", "TI", "GER"),
        new WordItem("🕷️", "SPI", "DER"),
        new WordItem("📄", "PA", "PER"),
        new WordItem("🤖", "RO", "BOT"),
        new WordItem("0️⃣", "ZE", "RO"),
        new WordItem("🦛", "HIP", "PO"),
        new WordItem("🍎", "AP", "PLE"),
        new WordItem("🐢", "TUR", "TLE"),
        new WordItem("🍼", "BOT", "TLE"),
        new WordItem("🌈", "RAIN", "BOW"),
        new WordItem("🧁", "CUP", "CAKE"),
        new WordItem("🦕", "DI", "NO", "SAUR"),
        new WordItem("🦋", "BUT", "TER", "FLY"),
        new WordItem("🐞", "LA", "DY", "BUG"),
        new WordItem("🌋", "VOL", "CA", "NO"),
        new WordItem("🍔", "HAM", "BUR", "GER")));

    private final List<Syllable> syllables;

    public EnglishContent() {
        List<Syllable> all = new ArrayList<>();
        for (String text : SHORT) all.add(new Syllable(text));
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
