// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.domain.port;

import it.sillabe.sillandia.domain.model.Syllable;
import it.sillabe.sillandia.domain.model.WordItem;
import java.util.List;

/** Where the teaching material of one language comes from. */
public interface ContentRepository {
    List<Syllable> syllables();

    List<WordItem> words();
}
