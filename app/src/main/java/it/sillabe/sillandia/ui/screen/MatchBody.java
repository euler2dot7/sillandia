// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.screen;

import android.content.Context;
import it.sillabe.sillandia.domain.model.Rounds;
import it.sillabe.sillandia.presentation.MatchImageGameController;
import it.sillabe.sillandia.ui.theme.Metrics;
import it.sillabe.sillandia.ui.widget.ChipView;
import it.sillabe.sillandia.ui.widget.FlowLayout;
import it.sillabe.sillandia.ui.widget.TileView;
import java.util.ArrayList;
import java.util.List;

/** "Find the picture": an ear, the word in syllables, and three pictures. */
final class MatchBody extends GameBody {
    private final MatchImageGameController c;
    private final FlowLayout chips, tiles;
    private final List<ChipView> chipViews = new ArrayList<>();
    private final List<TileView> tileViews = new ArrayList<>();
    private Rounds.Match shown;

    MatchBody(Context context, Metrics m, MatchImageGameController controller) {
        super(context, m);
        c = controller;
        bubble(m.scaled(210, 145), c).setEmoji("👂");
        gap(m.scaled(14));
        chips = wrap(m.scaled(8), 0);
        gap(m.scaled(18));
        tiles = wrap(m.scaled(14), m.scaled(16));
        gap(m.scaled(30));
    }

    @Override
    void render() {
        Rounds.Match r = c.round();
        if (r == null) return;
        if (r != shown) {
            shown = r;
            chips.removeAllViews();
            chipViews.clear();
            for (String syllable : r.word.syllables()) {
                ChipView chip = new ChipView(getContext(), syllable, m.scaled(34, 24));
                chips.addView(chip);
                chipViews.add(chip);
            }
            tiles.removeAllViews();
            tileViews.clear();
            // 115 on phones: three tiles must fit on ONE row even on narrow screens.
            float width = m.scaled(200, 115), height = width * 0.92f;
            for (int i = 0; i < r.choices.size(); i++) {
                final int index = i;
                TileView tile = tile(r.choices.get(i).emoji(), r.choices.get(i).text() + i + r.word.text(),
                        width, height, height * 0.55f, () -> c.onTileTap(index));
                tiles.addView(tile);
                tileViews.add(tile);
            }
            focusForRemote(tileViews.get(0));
        }
        for (int i = 0; i < chipViews.size(); i++) chipViews.get(i).setLit(c.litSyllable() == i || c.wordLit());
        boolean active = c.inputEnabled() && !c.locked();
        for (int i = 0; i < tileViews.size(); i++) tileViews.get(i).show(c.moodOf(i), active);
    }
}
