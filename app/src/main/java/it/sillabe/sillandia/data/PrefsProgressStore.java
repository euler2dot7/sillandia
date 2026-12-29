// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.data;

import android.content.Context;
import android.content.SharedPreferences;
import it.sillabe.sillandia.domain.ProgressData;
import it.sillabe.sillandia.domain.port.ProgressStore;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;

/** Keeps progress in the app's private preferences; nothing leaves the device. */
public final class PrefsProgressStore implements ProgressStore {
    private static final String FILE = "progress";
    private static final String STARS = "totalStars";
    private static final String ERRORS = "itemErrors";

    private final SharedPreferences preferences;

    public PrefsProgressStore(Context context) {
        preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    @Override
    public ProgressData load() {
        Map<String, Integer> errors = new LinkedHashMap<>();
        try {
            String raw = preferences.getString(ERRORS, null);
            if (raw != null) {
                JSONObject json = new JSONObject(raw);
                for (Iterator<String> keys = json.keys(); keys.hasNext(); ) {
                    String key = keys.next();
                    errors.put(key, json.getInt(key));
                }
            }
        } catch (JSONException | ClassCastException corrupted) {
            // Damaged data: start again from nothing rather than block the game.
            errors.clear();
        }
        return new ProgressData(preferences.getInt(STARS, 0), errors);
    }

    @Override
    public void save(ProgressData data) {
        preferences.edit()
                .putInt(STARS, data.totalStars)
                .putString(ERRORS, new JSONObject(data.itemErrors).toString())
                .apply();
    }
}
