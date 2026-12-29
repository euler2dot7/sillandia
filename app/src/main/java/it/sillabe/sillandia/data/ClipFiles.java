// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.data;

/**
 * Turns a clip key into the name of its sound file. File names are plain
 * ASCII, so Cyrillic keys are transliterated (same table as the script that
 * generated the recordings).
 */
public final class ClipFiles {
    private static final String CYRILLIC = "абвгдеёжзийклмнопрстуфхцчшщъыьэюя";
    private static final String[] LATIN = {
        "a", "b", "v", "g", "d", "e", "yo", "zh", "z", "i", "j", "k", "l", "m", "n", "o", "p", "r",
        "s", "t", "u", "f", "h", "c", "ch", "sh", "sch", "", "y", "", "e", "yu", "ya",
    };

    private ClipFiles() {
    }

    /** For example {@code syl_ша} becomes {@code syl_sha}. */
    public static String fileKey(String clipKey) {
        StringBuilder name = new StringBuilder();
        for (int i = 0; i < clipKey.length(); i++) {
            char c = clipKey.charAt(i);
            int index = CYRILLIC.indexOf(c);
            if (index >= 0) name.append(LATIN[index]);
            else name.append(c);
        }
        return name.toString();
    }
}
