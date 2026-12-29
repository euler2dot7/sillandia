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
import java.util.List;

/**
 * Game 3, "the first syllable": look at the picture, hear the word, touch
 * the syllable it begins with. Pure awareness of sounds, the activity
 * teachers recommend at four.
 */
public class FirstSyllableGameController extends GameController {
    private Rounds.First round;

    public FirstSyllableGameController(SpeechService speech, SoundEffects fx, RoundFactory factory,
            Scheduler scheduler, ProgressTracker progress, String statsNamespace) {
        super(speech, fx, factory, scheduler, progress, statsNamespace);
    }

    public Rounds.First round() {
        return round;
    }

    @Override
    public GameMode mode() {
        return GameMode.FIRST;
    }

    @Override
    public String currentItemText() {
        return round == null ? null : round.word.text();
    }

    @Override
    public String answerLabel() {
        return round == null ? null : round.answer().text();
    }

    @Override
    protected boolean hasRound() {
        return round != null;
    }

    @Override
    protected void newRound(boolean sayInstruction) {
        round = factory.nextFirstSyllableRound();
        resetRoundState();
        notifyChanged();
        List<String> keys = new ArrayList<>();
        keys.add(round.word.clipKey());
        if (sayInstruction) keys.add("instr_first");
        speakPrompt(keys);
    }

    @Override
    protected void repeatPrompt() {
        speakPrompt(Arrays.asList(round.word.clipKey(), "instr_first"), 500);
    }

    public void onTileTap(int index) {
        final Rounds.First r = round;
        if (r == null || !canTap(index)) return;
        Syllable tapped = r.choices.get(index);
        if (tapped.equals(r.answer())) {
            lock();
            clearHint();
            setMood(index, TileMood.GOOD);
            notifyChanged();
            fx.success();
            run(pause(250),
                say(randomPraise()),
                chant(r.word),
                award(),
                pause(500),
                then(() -> newRound(false)));
        } else {
            registerWrong(index, r.choices.indexOf(r.answer()),
                    Arrays.asList(randomRetry(), r.word.clipKey()), true);
        }
    }
}
