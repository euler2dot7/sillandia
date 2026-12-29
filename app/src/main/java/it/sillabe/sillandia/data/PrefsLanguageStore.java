// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.data;

import android.content.Context;
import android.content.SharedPreferences;
import it.sillabe.sillandia.presentation.AppLang;
import java.util.Locale;

/** Remembers the game language chosen on the parents' page. */
public final class PrefsLanguageStore {
    private static final String FILE = "settings";
    private static final String LANGUAGE = "language";

    private final SharedPreferences preferences;

    public PrefsLanguageStore(Context context) {
        preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** Until a language is chosen the game follows the device. */
    public AppLang load() {
        return AppLang.startingWith(preferences.getString(LANGUAGE, null), Locale.getDefault().getLanguage());
    }

    public void save(AppLang lang) {
        preferences.edit().putString(LANGUAGE, lang.key()).apply();
    }
}
