// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.screen;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import it.sillabe.sillandia.presentation.GameController;
import it.sillabe.sillandia.ui.theme.Metrics;
import it.sillabe.sillandia.ui.widget.BubbleView;
import it.sillabe.sillandia.ui.widget.FlowLayout;
import it.sillabe.sillandia.ui.widget.TileView;

/**
 * The middle of a game screen: a centred column of the round's picture and
 * its tiles. Each game has its own body; {@link #render()} makes it show the
 * controller's current state.
 */
abstract class GameBody extends LinearLayout {
    protected final Metrics m;

    GameBody(Context context, Metrics m) {
        super(context);
        this.m = m;
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        setClipChildren(false);
        setClipToPadding(false);
    }

    /** Shows what the controller says is true right now. */
    abstract void render();

    protected final void gap(float pixels) {
        addView(new View(getContext()), new LayoutParams(1, Math.round(pixels)));
    }

    protected final void add(View child) {
        addView(child, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
    }

    /** A row of tiles that wraps; as wide as the screen so rows can centre. */
    protected final FlowLayout wrap(float spacing, float runSpacing) {
        FlowLayout flow = new FlowLayout(getContext(), spacing, runSpacing);
        addView(flow, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        return flow;
    }

    /** The round's picture; touching it repeats the task. */
    protected final BubbleView bubble(float size, final GameController controller) {
        BubbleView bubble = new BubbleView(getContext(), size);
        bubble.setOnClickListener(v -> controller.replay());
        add(bubble);
        return bubble;
    }

    /** A tile that reacts only while it is active. */
    protected final TileView tile(String label, String seed, float width, float height, float font,
            final Runnable onTap) {
        final TileView tile = new TileView(getContext(), label, seed, width, height, font);
        tile.setOnClickListener(v -> {
            if (tile.isActive()) onTap.run();
        });
        return tile;
    }

    /** On a TV, moves the remote's focus to the first tile of a new round. */
    protected final void focusForRemote(View firstTile) {
        if (m.tv && firstTile != null) firstTile.requestFocus();
    }
}
