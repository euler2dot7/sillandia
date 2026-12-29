// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.presentation;

import it.sillabe.sillandia.domain.ProgressTracker;
import it.sillabe.sillandia.domain.RoundFactory;
import it.sillabe.sillandia.domain.model.GameMode;
import it.sillabe.sillandia.domain.model.Rounds;
import it.sillabe.sillandia.domain.model.Syllable;
import it.sillabe.sillandia.domain.model.WordItem;
import it.sillabe.sillandia.domain.port.Scheduler;
import it.sillabe.sillandia.domain.port.SoundEffects;
import it.sillabe.sillandia.domain.port.SpeechService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Game 2, "build the word": put the syllables in the right order.
 *
 * Touching a piece only says it (free exploring); placing it takes a
 * deliberate gesture, which discourages rapid-fire guessing. With a finger
 * the gesture is dragging the piece onto a slot. With a TV remote it is a
 * second press: the first press picks the piece up, the second puts it down.
 */
public class BuildGameController extends GameController {
    private Rounds.Build round;
    private final List<String> built = new ArrayList<>();
    private int heldPiece = -1;

    public BuildGameController(SpeechService speech, SoundEffects fx, RoundFactory factory,
            Scheduler scheduler, ProgressTracker progress, String statsNamespace) {
        super(speech, fx, factory, scheduler, progress, statsNamespace);
    }

    public Rounds.Build round() {
        return round;
    }

    /** The word so far: one entry per slot, null where nothing is placed yet. */
    public List<String> built() {
        return Collections.unmodifiableList(built);
    }

    /** The slot the next piece goes into, or -1 when the word is complete. */
    public int nextSlot() {
        return built.indexOf(null);
    }

    /** The piece picked up with the remote and waiting to be put down, or -1. */
    public int heldPiece() {
        return heldPiece;
    }

    @Override
    public GameMode mode() {
        return GameMode.BUILD;
    }

    @Override
    public String currentItemText() {
        return round == null ? null : round.word.text();
    }

    @Override
    public String answerLabel() {
        int slot = nextSlot();
        return round == null || slot < 0 ? null : round.word.syllables().get(slot);
    }

    @Override
    protected boolean hasRound() {
        return round != null;
    }

    @Override
    protected void resetRoundState() {
        super.resetRoundState();
        heldPiece = -1;
    }

    @Override
    protected void newRound(boolean sayInstruction) {
        round = factory.nextBuildRound();
        built.clear();
        for (int i = 0; i < round.word.syllables().size(); i++) built.add(null);
        resetRoundState();
        notifyChanged();
        sayWordSlowly(sayInstruction);
    }

    /** The whole word, then syllable by syllable: the "beat" of its syllables. */
    private void sayWordSlowly(boolean intro) {
        WordItem word = round.word;
        List<String> keys = new ArrayList<>();
        if (intro) keys.add("instr_build");
        keys.add(word.clipKey());
        for (String syllable : word.syllables()) keys.add(new Syllable(syllable).clipKey());
        speakPrompt(keys, 550);
    }

    @Override
    protected void repeatPrompt() {
        sayWordSlowly(false);
    }

    /** A piece was touched: it is only spoken. */
    public void onPieceTap(int index) {
        Rounds.Build r = round;
        if (r == null || !canTap(index)) return;
        speech.play(new Syllable(r.pieces.get(index)).clipKey(), null);
    }

    /**
     * A piece was pressed with the remote: the first press picks it up and
     * says it, a second press on the same piece puts it into the word.
     */
    public void onPiecePressed(int index) {
        Rounds.Build r = round;
        if (r == null || !canTap(index)) return;
        if (heldPiece == index) {
            onPieceDropped(index);
            return;
        }
        heldPiece = index;
        notifyChanged();
        onPieceTap(index);
    }

    /** A piece was dragged onto an empty slot (any of them: no aiming needed at four). */
    public void onPieceDropped(int index) {
        final Rounds.Build r = round;
        if (r == null || !canTap(index)) return;
        int slot = nextSlot();
        if (slot == -1) return;
        heldPiece = -1;
        String piece = r.pieces.get(index);
        String expected = r.word.syllables().get(slot);
        if (piece.equals(expected)) {
            built.set(slot, piece);
            setMood(index, TileMood.USED);
            clearHint();
            notifyChanged();
            fx.success();
            if (nextSlot() == -1) {
                lock();
                notifyChanged();
                run(pause(300),
                    say(randomPraise()),
                    chant(r.word),
                    award(),
                    pause(600),
                    then(() -> newRound(false)));
            } else {
                speech.play(new Syllable(piece).clipKey(), null);
            }
        } else {
            // The hint points at the first free piece that carries the wanted syllable.
            int correct = -1;
            for (int i = 0; i < r.pieces.size(); i++) {
                if (r.pieces.get(i).equals(expected) && rawMood(i) != TileMood.USED) {
                    correct = i;
                    break;
                }
            }
            registerWrong(index, correct,
                    Arrays.asList(randomRetry(), new Syllable(expected).clipKey()), false);
        }
    }
}
