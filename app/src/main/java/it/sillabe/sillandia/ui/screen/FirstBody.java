// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.screen;

import android.content.Context;
import it.sillabe.sillandia.domain.model.Rounds;
import it.sillabe.sillandia.domain.model.Syllable;
import it.sillabe.sillandia.presentation.FirstSyllableGameController;
import it.sillabe.sillandia.presentation.UiStrings;
import it.sillabe.sillandia.ui.theme.Fonts;
import it.sillabe.sillandia.ui.theme.Metrics;
import it.sillabe.sillandia.ui.theme.Palette;
import it.sillabe.sillandia.ui.widget.BubbleView;
import it.sillabe.sillandia.ui.widget.ChipView;
import it.sillabe.sillandia.ui.widget.FlowLayout;
import it.sillabe.sillandia.ui.widget.LabelView;
import it.sillabe.sillandia.ui.widget.TileView;
import java.util.ArrayList;
import java.util.List;

/** "The first syllable": a picture, "it begins with…", and three syllables. */
final class FirstBody extends GameBody {
    private final FirstSyllableGameController c;
    private final BubbleView bubble;
    private final FlowLayout chips, tiles;
    private final List<ChipView> chipViews = new ArrayList<>();
    private final List<TileView> tileViews = new ArrayList<>();
    private Rounds.First shown;

    FirstBody(Context context, Metrics m, FirstSyllableGameController controller, UiStrings strings) {
        super(context, m);
        c = controller;
        bubble = bubble(m.scaled(240, 170), c);
        gap(m.scaled(10));
        add(new LabelView(context, strings.firstCaption, Fonts.BOLD, m.scaled(22), Palette.INK_SOFT, 1.2f));
        gap(m.scaled(12));
        chips = wrap(m.scaled(8), 0);
        gap(m.scaled(16));
        tiles = wrap(m.scaled(18), m.scaled(14));
        gap(m.scaled(30));
    }

    @Override
    void render() {
        Rounds.First r = c.round();
        if (r == null) return;
        if (r != shown) {
            shown = r;
            bubble.setEmoji(r.word.emoji());
            chips.removeAllViews();
            chipViews.clear();
            for (String syllable : r.word.syllables()) {
                ChipView chip = new ChipView(getContext(), syllable, m.scaled(30, 21));
                chips.addView(chip);
                chipViews.add(chip);
            }
            chips.animate().cancel();
            chips.setAlpha(0f);
            tiles.removeAllViews();
            tileViews.clear();
            float width = m.scaled(190, 118), height = width * 0.74f;
            List<String> labels = new ArrayList<>();
            for (Syllable choice : r.choices) labels.add(choice.text());
            float font = TileView.fittedFont(getContext(), labels, width, height * 0.46f);
            for (int i = 0; i < r.choices.size(); i++) {
                final int index = i;
                String text = r.choices.get(i).text();
                TileView tile = tile(text, text + i + r.word.text(), width, height, font,
                        () -> c.onTileTap(index));
                tiles.addView(tile);
                tileViews.add(tile);
            }
            focusForRemote(tileViews.get(0));
        }
        // The syllables stay hidden until the answer is found: otherwise the
        // answer could be read instead of heard.
        boolean reveal = c.litSyllable() >= 0 || c.wordLit();
        float target = reveal ? 1f : 0f;
        if (chips.getAlpha() != target) chips.animate().alpha(target).setDuration(200).start();
        for (int i = 0; i < chipViews.size(); i++) chipViews.get(i).setLit(c.litSyllable() == i || c.wordLit());
        boolean active = c.inputEnabled() && !c.locked();
        for (int i = 0; i < tileViews.size(); i++) tileViews.get(i).show(c.moodOf(i), active);
    }
}
