// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.data;

import android.graphics.Paint;
import it.sillabe.sillandia.domain.model.Syllable;
import it.sillabe.sillandia.domain.model.WordItem;
import it.sillabe.sillandia.domain.port.ContentRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Leaves out the words whose picture this device cannot draw. The pictures
 * are system emoji, and older devices (many TVs) lack the newest ones; a
 * word shown as an empty box would be a question nobody can answer.
 */
public final class DrawableWordsContent implements ContentRepository {
    private final ContentRepository all;
    private final List<WordItem> drawable;

    public DrawableWordsContent(ContentRepository all) {
        this.all = all;
        Paint paint = new Paint();
        List<WordItem> kept = new ArrayList<>();
        for (WordItem word : all.words()) {
            if (paint.hasGlyph(word.emoji())) kept.add(word);
        }
        drawable = Collections.unmodifiableList(kept);
    }

    @Override
    public List<Syllable> syllables() {
        return all.syllables();
    }

    @Override
    public List<WordItem> words() {
        return drawable;
    }
}
