// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.screen;

import android.content.Context;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import it.sillabe.sillandia.presentation.BuildGameController;
import it.sillabe.sillandia.presentation.FirstSyllableGameController;
import it.sillabe.sillandia.presentation.GameController;
import it.sillabe.sillandia.presentation.ListenGameController;
import it.sillabe.sillandia.presentation.MatchImageGameController;
import it.sillabe.sillandia.presentation.RiverGameController;
import it.sillabe.sillandia.presentation.UiStrings;
import it.sillabe.sillandia.ui.theme.Metrics;
import it.sillabe.sillandia.ui.widget.ConfettiView;
import it.sillabe.sillandia.ui.widget.DinoView;
import it.sillabe.sillandia.ui.widget.RoundButton;
import it.sillabe.sillandia.ui.widget.SceneryView;
import it.sillabe.sillandia.ui.widget.StarTrailView;

/**
 * The frame shared by every game: scenery, a top bar (home, stars, "say it
 * again"), the game's own body, Dino who repeats the task, and confetti for
 * the party.
 */
public final class GameScreen extends FrameLayout implements GameController.Listener {
    /** Index of the peach colour pair, used for both buttons of the top bar. */
    private static final int PEACH = 5;

    private final GameController controller;
    private final StarTrailView stars;
    private final GameBody body;
    private final ConfettiView confetti;

    public GameScreen(Context context, final GameController controller, UiStrings strings, Metrics m,
            Rect safe, final Runnable onHome) {
        super(context);
        this.controller = controller;
        setClipChildren(false);
        addView(new SceneryView(context), match());

        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setClipChildren(false);
        column.setClipToPadding(false);
        column.setPadding(safe.left, safe.top, safe.right, safe.bottom);

        LinearLayout bar = new LinearLayout(context);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setClipChildren(false);
        int horizontal = Math.round(m.scaled(12)), vertical = Math.round(m.scaled(6));
        bar.setPadding(horizontal, vertical, horizontal, vertical);
        RoundButton home = new RoundButton(context, "🏡", "home", PEACH, m.scaled(58));
        home.setOnClickListener(v -> onHome.run());
        RoundButton speak = new RoundButton(context, "🔊", "speak", PEACH, m.scaled(58));
        speak.setOnClickListener(v -> controller.replay());
        stars = new StarTrailView(context, m.scaled(26));
        bar.addView(home);
        bar.addView(new View(context), new LinearLayout.LayoutParams(0, 1, 1f));
        bar.addView(stars);
        bar.addView(new View(context), new LinearLayout.LayoutParams(0, 1, 1f));
        bar.addView(speak);
        column.addView(bar, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        body = bodyFor(context, m, strings);
        column.addView(body, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        addView(column, match());

        DinoView dino = new DinoView(context, m.shortPx * (m.tablet ? 0.17f : 0.24f));
        dino.setOnClickListener(v -> controller.replay());
        LayoutParams dinoParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.START);
        dinoParams.leftMargin = safe.left + Math.round(m.dp(8));
        dinoParams.bottomMargin = safe.bottom;
        addView(dino, dinoParams);

        confetti = new ConfettiView(context);
        addView(confetti, match());
        onChanged();
    }

    private GameBody bodyFor(Context context, Metrics m, UiStrings strings) {
        if (controller instanceof ListenGameController) {
            return new ListenBody(context, m, (ListenGameController) controller);
        }
        if (controller instanceof BuildGameController) {
            return new BuildBody(context, m, (BuildGameController) controller, this);
        }
        if (controller instanceof FirstSyllableGameController) {
            return new FirstBody(context, m, (FirstSyllableGameController) controller, strings);
        }
        if (controller instanceof MatchImageGameController) {
            return new MatchBody(context, m, (MatchImageGameController) controller);
        }
        return new RiverBody(context, m, (RiverGameController) controller);
    }

    @Override
    public void onChanged() {
        stars.setStars(controller.stars());
        body.render();
    }

    /** The five-star party. */
    public void celebrate() {
        confetti.burst();
    }

    private static LayoutParams match() {
        return new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
    }
}
