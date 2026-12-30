// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.presentation;

/**
 * The few written words of the interface. The games speak through voice
 * clips; text is minimal for players who cannot read yet. They follow the
 * language of the game, not the device's, so they are not Android resources.
 */
public final class UiStrings {
    public final String title;
    public final String subtitle;
    public final String listen;
    public final String build;
    public final String first;
    public final String match;
    public final String river;
    public final String firstCaption;
    /** Spoken by screen readers for the button that opens the parents' page. */
    public final String parents;

    private UiStrings(String title, String subtitle, String listen, String build, String first,
            String match, String river, String firstCaption, String parents) {
        this.title = title;
        this.subtitle = subtitle;
        this.listen = listen;
        this.build = build;
        this.first = first;
        this.match = match;
        this.river = river;
        this.firstCaption = firstCaption;
        this.parents = parents;
    }

    private static final UiStrings ITALIAN = new UiStrings("Sillandia", "il paese delle sillabe",
            "Ascolta", "Costruisci", "Indovina", "Trova", "Fiume", "Comincia con…", "Per i genitori");

    private static final UiStrings RUSSIAN = new UiStrings("Слогандия", "страна слогов",
            "Слушай", "Собери", "Угадай", "Найди", "Река", "Начинается с…", "Для родителей");

    private static final UiStrings ENGLISH = new UiStrings("Sillandia", "the land of syllables",
            "Listen", "Build", "Guess", "Find", "River", "Starts with…", "For parents");

    public static UiStrings of(AppLang lang) {
        return lang == AppLang.RU ? RUSSIAN : lang == AppLang.EN ? ENGLISH : ITALIAN;
    }
}
