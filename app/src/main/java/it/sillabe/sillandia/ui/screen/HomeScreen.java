// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.screen;

import android.content.Context;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import it.sillabe.sillandia.presentation.UiStrings;
import it.sillabe.sillandia.ui.theme.Fonts;
import it.sillabe.sillandia.ui.theme.Metrics;
import it.sillabe.sillandia.ui.theme.Palette;
import it.sillabe.sillandia.ui.widget.CardView;
import it.sillabe.sillandia.ui.widget.DinoView;
import it.sillabe.sillandia.ui.widget.LabelView;
import it.sillabe.sillandia.ui.widget.PillView;
import it.sillabe.sillandia.ui.widget.SceneryView;

/**
 * The opening screen: Dino says hello and five signs lead to the games.
 * No reading needed: the pictures and the voice do the talking.
 */
public final class HomeScreen extends FrameLayout {

    /** What the home screen can ask for. */
    public interface Actions {
        void onPlay(int gameIndex);

        /** The page for grown-ups: privacy and credits. */
        void onParents();

        void onMascotTapped();
    }

    private static final String[] EMOJI = {"👂", "🧩", "🔍", "🖼️", "🌊"};
    private static final int[] CANDY = {0, 3, 4, 1, 2};

    private final View firstCard;

    public HomeScreen(Context context, UiStrings strings, int totalStars, Metrics m, Rect safe,
            final Actions actions) {
        super(context);
        setClipChildren(false);
        addView(new SceneryView(context), match());

        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setClipChildren(false);
        column.setPadding(safe.left, safe.top, safe.right, safe.bottom);

        column.addView(new View(context), new LinearLayout.LayoutParams(1, Math.round(m.height * 0.02f)));
        column.addView(new LabelView(context, strings.title, Fonts.EXTRA_BOLD,
                m.shortPx * (m.tablet ? 0.085f : 0.11f), Palette.INK, 1.05f), wrap());
        column.addView(new LabelView(context, strings.subtitle, Fonts.SEMI_BOLD, m.shortPx * 0.038f,
                Palette.INK_SOFT, 1.2f), wrap());
        column.addView(new View(context), spacer());

        // Sized for five games: in a row on wide screens, in a column on narrow ones.
        int usable = m.width - safe.left - safe.right;
        float cardWidth = m.wide ? usable * 0.178f : m.width * 0.78f;
        float cardHeight = m.wide ? m.height * 0.28f : m.height * 0.105f;
        String[] labels = {strings.listen, strings.build, strings.first, strings.match, strings.river};
        float labelSize = CardView.labelSize(context, EMOJI, labels, cardWidth, cardHeight, m.wide);
        LinearLayout cards = new LinearLayout(context);
        cards.setOrientation(m.wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        cards.setClipChildren(false);
        int gap = m.wide ? Math.round((usable - 5 * cardWidth) / 6f) : 0;
        View first = null;
        for (int i = 0; i < labels.length; i++) {
            final int game = i;
            CardView card = new CardView(context, EMOJI[i], labels[i], CANDY[i], cardWidth, cardHeight,
                    m.wide, labelSize);
            card.setOnClickListener(v -> actions.onPlay(game));
            LinearLayout.LayoutParams params = wrap();
            if (m.wide) params.leftMargin = i == 0 ? 0 : gap;
            else params.bottomMargin = Math.round(m.dp(12));
            cards.addView(card, params);
            if (first == null) first = card;
        }
        firstCard = first;
        column.addView(cards, wrap());
        column.addView(new View(context), spacer());

        DinoView dino = new DinoView(context, m.shortPx * (m.tablet ? 0.34f : 0.42f));
        dino.setOnClickListener(v -> actions.onMascotTapped());
        LinearLayout.LayoutParams dinoParams = wrap();
        dinoParams.gravity = Gravity.START;
        dinoParams.leftMargin = Math.round(m.dp(14));
        dinoParams.bottomMargin = Math.round(m.dp(4));
        column.addView(dino, dinoParams);
        addView(column, match());

        // The hoard of stars collected in every session.
        if (totalStars > 0) {
            PillView stars = new PillView(context, "⭐ " + (totalStars > 999 ? "999+" : totalStars),
                    m.shortPx * 0.04f);
            addView(stars, corner(Gravity.TOP | Gravity.START, m, safe));
        }
        // The parents' page, discreet in the top right corner.
        PillView parents = new PillView(context, "i", m.shortPx * 0.05f);
        parents.setContentDescription(strings.parents);
        parents.setFocusable(true);
        parents.setOnClickListener(v -> actions.onParents());
        addView(parents, corner(Gravity.TOP | Gravity.END, m, safe));
    }

    /** Puts a TV remote's focus on the first game. */
    public void focusFirstCard() {
        firstCard.requestFocus();
    }

    private static LayoutParams corner(int gravity, Metrics m, Rect safe) {
        LayoutParams params = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, gravity);
        params.topMargin = safe.top + Math.round(m.dp(10));
        params.leftMargin = safe.left + Math.round(m.dp(12));
        params.rightMargin = safe.right + Math.round(m.dp(12));
        return params;
    }

    private static LayoutParams match() {
        return new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
    }

    private static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private static LinearLayout.LayoutParams spacer() {
        return new LinearLayout.LayoutParams(1, 0, 1f);
    }
}
