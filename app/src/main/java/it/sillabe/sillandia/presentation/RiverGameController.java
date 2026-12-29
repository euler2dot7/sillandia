// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.presentation;

import it.sillabe.sillandia.domain.ProgressTracker;
import it.sillabe.sillandia.domain.RoundFactory;
import it.sillabe.sillandia.domain.model.GameMode;
import it.sillabe.sillandia.domain.model.Rounds;
import it.sillabe.sillandia.domain.model.Syllable;
import it.sillabe.sillandia.domain.port.Scheduler;
import it.sillabe.sillandia.domain.port.SoundEffects;
import it.sillabe.sillandia.domain.port.SpeechService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Game 5, "the river of syllables": many syllables drift slowly on the
 * water, and the one that is heard must be caught. More choices than the
 * classic games but few in sight at a time: it trains steady attention and
 * makes random tapping useless. No hurry: leaves that pass come back.
 */
public class RiverGameController extends GameController {
    private Rounds.River round;

    public RiverGameController(SpeechService speech, SoundEffects fx, RoundFactory factory,
            Scheduler scheduler, ProgressTracker progress, String statsNamespace) {
        super(speech, fx, factory, scheduler, progress, statsNamespace);
    }

    public Rounds.River round() {
        return round;
    }

    @Override
    public GameMode mode() {
        return GameMode.RIVER;
    }

    @Override
    public String currentItemText() {
        return round == null ? null : round.target.text();
    }

    @Override
    public String answerLabel() {
        return currentItemText();
    }

    @Override
    protected boolean hasRound() {
        return round != null;
    }

    @Override
    protected void newRound(boolean sayInstruction) {
        round = factory.nextRiverRound();
        resetRoundState();
        notifyChanged();
        List<String> keys = new ArrayList<>();
        if (sayInstruction) keys.add("instr_river");
        keys.add(round.target.clipKey());
        speakPrompt(keys);
    }

    @Override
    protected void repeatPrompt() {
        speakPrompt(Collections.singletonList(round.target.clipKey()));
    }

    public void onTileTap(int index) {
        final Rounds.River r = round;
        if (r == null || !canTap(index)) return;
        Syllable tapped = r.choices.get(index);
        if (tapped.equals(r.target)) {
            lock();
            clearHint();
            setMood(index, TileMood.GOOD);
            notifyChanged();
            fx.success();
            run(pause(250),
                say(350, randomPraise(), r.target.clipKey()),
                award(),
                pause(500),
                then(() -> newRound(false)));
        } else {
            registerWrong(index, r.choices.indexOf(r.target),
                    Arrays.asList(tapped.clipKey(), randomRetry(), r.target.clipKey()), true);
        }
    }
}
