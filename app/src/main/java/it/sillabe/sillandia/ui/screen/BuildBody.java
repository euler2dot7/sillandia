// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.screen;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import it.sillabe.sillandia.domain.model.Rounds;
import it.sillabe.sillandia.presentation.BuildGameController;
import it.sillabe.sillandia.presentation.TileMood;
import it.sillabe.sillandia.ui.theme.Metrics;
import it.sillabe.sillandia.ui.widget.BubbleView;
import it.sillabe.sillandia.ui.widget.FlowLayout;
import it.sillabe.sillandia.ui.widget.SlotView;
import it.sillabe.sillandia.ui.widget.TileView;
import java.util.ArrayList;
import java.util.List;

/**
 * "Build the word": the picture, a row of empty slots, and the word's
 * syllables shuffled underneath.
 *
 * With a finger, touching a piece says it and dragging it onto a slot
 * places it. With a TV remote, OK on a piece picks it up (and says it), and
 * OK again on that piece, or on a slot, puts it down.
 */
final class BuildBody extends GameBody {
    private final BuildGameController c;
    private final BubbleView bubble;
    private final FlowLayout slots, pieces;
    private final List<SlotView> slotViews = new ArrayList<>();
    private final List<TileView> pieceViews = new ArrayList<>();
    private final ViewGroup dragLayer;
    private final int touchSlop;
    private Rounds.Build shown;
    private float tileWidth, tileHeight, pieceFont;

    // The drag in progress, if any.
    private int dragged = -1;
    private TileView avatar;
    private float downX, downY, avatarStartX, avatarStartY;
    private int hoveredSlot = -1;

    /** @param dragLayer covers the whole screen; the piece being dragged is drawn on it */
    BuildBody(Context context, Metrics m, BuildGameController controller, ViewGroup dragLayer) {
        super(context, m);
        c = controller;
        this.dragLayer = dragLayer;
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        bubble = bubble(m.scaled(230, 155), c);
        gap(m.scaled(20));
        slots = wrap(m.scaled(12), m.scaled(12));
        gap(m.scaled(20));
        pieces = wrap(m.scaled(16), m.scaled(12));
        gap(m.scaled(24));
    }

    @Override
    void render() {
        Rounds.Build r = c.round();
        if (r == null) return;
        if (r != shown) {
            shown = r;
            cancelDrag();
            rebuild(r);
        }
        boolean open = c.inputEnabled() && !c.locked();
        for (int i = 0; i < slotViews.size(); i++) {
            slotViews.get(i).show(c.built().get(i), i == c.nextSlot(), i == hoveredSlot,
                    i == c.litSyllable() || c.wordLit());
        }
        for (int i = 0; i < pieceViews.size(); i++) {
            TileView piece = pieceViews.get(i);
            piece.show(c.moodOf(i), open && c.rawMood(i) != TileMood.USED);
            piece.setHeld(c.heldPiece() == i);
        }
    }

    private void rebuild(Rounds.Build r) {
        bubble.setEmoji(r.word.emoji());
        int count = r.word.syllables().size();
        // Longer words get smaller tiles so they still fit on one row.
        float design = (m.tablet ? 185f : 112f) - (count > 3 ? 30 : count > 2 ? 12 : 0);
        tileWidth = m.scaled(design);
        tileHeight = tileWidth * 0.72f;
        pieceFont = TileView.fittedFont(getContext(), r.pieces, tileWidth, tileHeight * 0.44f);
        float fit = pieceFont / (tileHeight * 0.44f);

        slots.removeAllViews();
        slotViews.clear();
        for (int i = 0; i < count; i++) {
            SlotView slot = new SlotView(getContext(), tileWidth * 0.92f, tileHeight * 0.82f, tileHeight * 0.4f * fit);
            // With a remote: OK on an empty slot puts down the piece that was picked up.
            slot.setFocusable(m.tv);
            slot.setOnClickListener(v -> {
                if (c.heldPiece() >= 0) c.onPieceDropped(c.heldPiece());
            });
            slots.addView(slot);
            slotViews.add(slot);
        }

        pieces.removeAllViews();
        pieceViews.clear();
        for (int i = 0; i < r.pieces.size(); i++) {
            final int index = i;
            String text = r.pieces.get(i);
            TileView piece = new TileView(getContext(), text, text + i + r.word.text(), tileWidth, tileHeight, pieceFont);
            // Remote, keyboard or accessibility "click": pick up, then put down.
            piece.setOnClickListener(v -> c.onPiecePressed(index));
            piece.setOnTouchListener((v, event) -> onPieceTouch(index, (TileView) v, event));
            pieces.addView(piece);
            pieceViews.add(piece);
        }
        focusForRemote(pieceViews.get(0));
    }

    // ---- dragging with a finger ----

    private boolean canDrag(int index) {
        return c.inputEnabled() && !c.locked() && c.rawMood(index) != TileMood.USED;
    }

    private boolean onPieceTouch(int index, TileView piece, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getRawX();
                downY = event.getRawY();
                piece.setPressed(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (dragged < 0 && canDrag(index)
                        && Math.hypot(event.getRawX() - downX, event.getRawY() - downY) > touchSlop) {
                    piece.setPressed(false);
                    startDrag(index, piece);
                }
                if (dragged == index) moveDrag(event.getRawX(), event.getRawY());
                return true;
            case MotionEvent.ACTION_UP:
                piece.setPressed(false);
                if (dragged == index) {
                    int slot = slotUnder(event.getRawX(), event.getRawY());
                    cancelDrag();
                    if (slot >= 0) c.onPieceDropped(index);
                } else if (piece.isActive()) {
                    c.onPieceTap(index); // a plain touch only says the syllable
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                piece.setPressed(false);
                cancelDrag();
                return true;
            default:
                return false;
        }
    }

    private void startDrag(int index, TileView piece) {
        dragged = index;
        piece.setGhost(true);
        int[] pieceAt = new int[2], layerAt = new int[2];
        piece.getLocationOnScreen(pieceAt);
        dragLayer.getLocationOnScreen(layerAt);
        avatarStartX = pieceAt[0] - layerAt[0];
        avatarStartY = pieceAt[1] - layerAt[1];
        avatar = new TileView(getContext(), shown.pieces.get(index), shown.pieces.get(index) + index
                + shown.word.text(), tileWidth, tileHeight, pieceFont);
        avatar.setScaleX(1.12f);
        avatar.setScaleY(1.12f);
        avatar.setFocusable(false);
        dragLayer.addView(avatar, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        avatar.setTranslationX(avatarStartX);
        avatar.setTranslationY(avatarStartY);
    }

    private void moveDrag(float rawX, float rawY) {
        avatar.setTranslationX(avatarStartX + rawX - downX);
        avatar.setTranslationY(avatarStartY + rawY - downY);
        int slot = slotUnder(rawX, rawY);
        if (slot != hoveredSlot) {
            hoveredSlot = slot;
            render();
        }
    }

    private void cancelDrag() {
        if (avatar != null) dragLayer.removeView(avatar);
        avatar = null;
        if (dragged >= 0 && dragged < pieceViews.size()) pieceViews.get(dragged).setGhost(false);
        dragged = -1;
        if (hoveredSlot != -1) {
            hoveredSlot = -1;
            render();
        }
    }

    /**
     * The empty slot under the finger, or -1. Every empty slot accepts the
     * drop (no aiming needed at four); the controller still judges the piece
     * against the slot whose turn it is, so even an "out of place" drop
     * always gets an answer, never silence.
     */
    private int slotUnder(float rawX, float rawY) {
        if (!c.inputEnabled() || c.locked()) return -1;
        int[] at = new int[2];
        for (int i = 0; i < slotViews.size(); i++) {
            View slot = slotViews.get(i);
            if (c.built().get(i) != null) continue;
            slot.getLocationOnScreen(at);
            if (rawX >= at[0] && rawX <= at[0] + slot.getWidth() && rawY >= at[1] && rawY <= at[1] + slot.getHeight()) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        cancelDrag();
    }
}
