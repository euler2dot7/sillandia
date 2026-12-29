// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.data;

import it.sillabe.sillandia.domain.model.Syllable;
import it.sillabe.sillandia.domain.model.WordItem;
import it.sillabe.sillandia.domain.port.ContentRepository;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Russian material: the primer's consonant-vowel syllables and basic words with emoji. */
public final class RussianContent implements ContentRepository {
    private static final String[] CONSONANTS = {
        "М", "П", "Л", "Н", "Т", "Д", "Б", "В", "Р", "С", "К", "Г", "З", "Х", "Ш",
    };
    private static final String[] VOWELS = {"А", "О", "У", "Ы", "И"};

    /** Combinations that Russian spelling does not write. */
    private static final Set<String> SKIPPED = new HashSet<>(Arrays.asList("КЫ", "ГЫ", "ХЫ", "ШЫ"));

    private static final List<WordItem> WORDS = Collections.unmodifiableList(Arrays.asList(
        new WordItem("🐐", "КО", "ЗА"),
        new WordItem("🦊", "ЛИ", "СА"),
        new WordItem("🦉", "СО", "ВА"),
        new WordItem("🐟", "РЫ", "БА"),
        new WordItem("🦆", "УТ", "КА"),
        new WordItem("🪰", "МУ", "ХА"),
        new WordItem("🐼", "ПАН", "ДА"),
        new WordItem("🐨", "КО", "А", "ЛА"),
        new WordItem("🐔", "КУ", "РИ", "ЦА"),
        new WordItem("🐌", "У", "ЛИТ", "КА"),
        new WordItem("🥝", "КИ", "ВИ"),
        new WordItem("🍋", "ЛИ", "МОН"),
        new WordItem("🍌", "БА", "НАН"),
        new WordItem("🍉", "АР", "БУЗ"),
        new WordItem("🍐", "ГРУ", "ША"),
        new WordItem("🍎", "ЯБ", "ЛО", "КО"),
        new WordItem("🥛", "МО", "ЛО", "КО"),
        new WordItem("🥚", "ЯЙ", "ЦО"),
        new WordItem("🍅", "ТО", "МАТ"),
        new WordItem("🌙", "ЛУ", "НА"),
        new WordItem("💧", "ВО", "ДА"),
        new WordItem("🌊", "МО", "РЕ"),
        new WordItem("⛰️", "ГО", "РА"),
        new WordItem("🌹", "РО", "ЗА"),
        new WordItem("🌈", "РА", "ДУ", "ГА"),
        new WordItem("🔍", "ЛУ", "ПА"),
        new WordItem("📕", "КНИ", "ГА"),
        new WordItem("👜", "СУМ", "КА"),
        new WordItem("🧢", "КЕП", "КА"),
        new WordItem("🚗", "МА", "ШИ", "НА"),
        new WordItem("🚀", "РА", "КЕ", "ТА"),
        new WordItem("🚕", "ТАК", "СИ"),
        new WordItem("🤖", "РО", "БОТ"),
        new WordItem("🎁", "ПО", "ДА", "РОК"),
        new WordItem("🎈", "ША", "РИК")));

    private final List<Syllable> syllables;

    public RussianContent() {
        List<Syllable> all = new ArrayList<>();
        for (String consonant : CONSONANTS) {
            for (String vowel : VOWELS) {
                if (!SKIPPED.contains(consonant + vowel)) all.add(new Syllable(consonant + vowel));
            }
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
