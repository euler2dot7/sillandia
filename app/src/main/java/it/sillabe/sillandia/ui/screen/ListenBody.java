// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.screen;

import android.content.Context;
import it.sillabe.sillandia.domain.model.Rounds;
import it.sillabe.sillandia.domain.model.Syllable;
import it.sillabe.sillandia.presentation.ListenGameController;
import it.sillabe.sillandia.ui.theme.Metrics;
import it.sillabe.sillandia.ui.widget.FlowLayout;
import it.sillabe.sillandia.ui.widget.TileView;
import java.util.ArrayList;
import java.util.List;

/** "Listen and touch": an ear, and three syllables to choose from. */
final class ListenBody extends GameBody {
    private final ListenGameController c;
    private final FlowLayout tiles;
    private final List<TileView> tileViews = new ArrayList<>();
    private Rounds.Listen shown;

    ListenBody(Context context, Metrics m, ListenGameController controller) {
        super(context, m);
        c = controller;
        bubble(m.scaled(240, 170), c).setEmoji("👂");
        gap(m.scaled(26));
        tiles = wrap(m.scaled(18), m.scaled(14));
        gap(m.scaled(30));
    }

    @Override
    void render() {
        Rounds.Listen r = c.round();
        if (r == null) return;
        if (r != shown) {
            shown = r;
            tiles.removeAllViews();
            tileViews.clear();
            float width = m.scaled(190, 118), height = width * 0.74f;
            List<String> labels = new ArrayList<>();
            for (Syllable choice : r.choices) labels.add(choice.text());
            float font = TileView.fittedFont(getContext(), labels, width, height * 0.46f);
            for (int i = 0; i < r.choices.size(); i++) {
                final int index = i;
                String text = r.choices.get(i).text();
                TileView tile = tile(text, text + i, width, height, font, () -> c.onTileTap(index));
                tiles.addView(tile);
                tileViews.add(tile);
            }
            focusForRemote(tileViews.get(0));
        }
        boolean active = c.inputEnabled() && !c.locked();
        for (int i = 0; i < tileViews.size(); i++) tileViews.get(i).show(c.moodOf(i), active);
    }
}
