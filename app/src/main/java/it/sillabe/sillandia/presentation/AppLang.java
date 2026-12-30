// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.presentation;

/**
 * The languages the game can teach. {@link #key()} is the name used in saved
 * data and for the folder of recordings; it must never change.
 */
public enum AppLang {
    IT("it", "Italiano"),
    RU("ru", "Русский"),
    EN("en", "English");

    private final String key, ownName;

    AppLang(String key, String ownName) {
        this.key = key;
        this.ownName = ownName;
    }

    public String key() {
        return key;
    }

    /** The language's name in the language itself, for the switch on the parents' page. */
    public String ownName() {
        return ownName;
    }

    /**
     * The language to start in: the one chosen on the parents' page if there is
     * one, otherwise the device's if the game speaks it, otherwise English.
     *
     * @param savedKey       {@link #key()} of the chosen language, or null
     * @param deviceLanguage two-letter code of the device's language
     */
    public static AppLang startingWith(String savedKey, String deviceLanguage) {
        AppLang fallback = EN;
        for (AppLang lang : values()) {
            if (lang.key.equals(savedKey)) return lang;
            if (lang.key.equals(deviceLanguage)) fallback = lang;
        }
        return fallback;
    }
}
