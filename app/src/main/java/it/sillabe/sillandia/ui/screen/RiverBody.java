// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.screen;

import android.content.Context;
import android.view.Gravity;
import it.sillabe.sillandia.domain.model.Rounds;
import it.sillabe.sillandia.domain.model.Syllable;
import it.sillabe.sillandia.presentation.RiverGameController;
import it.sillabe.sillandia.ui.theme.Metrics;
import it.sillabe.sillandia.ui.widget.RiverView;
import it.sillabe.sillandia.ui.widget.TileView;
import java.util.ArrayList;
import java.util.List;

/** "The river": an ear on top, and below it seven syllables drifting on the water. */
final class RiverBody extends GameBody {
    private final RiverGameController c;
    private final RiverView river;
    private final List<TileView> tileViews = new ArrayList<>();
    private final float tileWidth, tileHeight;
    private Rounds.River shown;

    RiverBody(Context context, Metrics m, RiverGameController controller) {
        super(context, m);
        c = controller;
        setGravity(Gravity.CENTER_HORIZONTAL);
        tileWidth = m.scaled(140, 92);
        tileHeight = tileWidth * 0.72f;
        gap(m.scaled(6));
        bubble(m.scaled(170, 120), c).setEmoji("👂");
        gap(m.scaled(12));
        river = new RiverView(context, tileWidth, tileHeight);
        river.setLeafListener(index -> c.onTileTap(index));
        LayoutParams params = new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f);
        params.leftMargin = params.rightMargin = Math.round(m.scaled(10));
        addView(river, params);
        // Room for the mascot in the bottom left corner: without it Dino covers
        // the lowest band of the river and steals the touches meant for tiles.
        gap(m.scaled(100, 80));
    }

    @Override
    void render() {
        Rounds.River r = c.round();
        if (r == null) return;
        if (r != shown) {
            shown = r;
            river.removeAllViews();
            tileViews.clear();
            List<String> labels = new ArrayList<>();
            for (Syllable choice : r.choices) labels.add(choice.text());
            float font = TileView.fittedFont(getContext(), labels, tileWidth, tileHeight * 0.46f);
            for (int i = 0; i < r.choices.size(); i++) {
                final int index = i;
                String text = r.choices.get(i).text();
                TileView tile = tile(text, text + i, tileWidth, tileHeight, font,
                        () -> c.onTileTap(index));
                river.addView(tile);
                tileViews.add(tile);
            }
            focusForRemote(tileViews.get(0));
        }
        boolean active = c.inputEnabled() && !c.locked();
        for (int i = 0; i < tileViews.size(); i++) tileViews.get(i).show(c.moodOf(i), active);
    }
}
