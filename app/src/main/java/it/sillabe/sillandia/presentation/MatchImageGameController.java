// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.presentation;

import it.sillabe.sillandia.domain.ProgressTracker;
import it.sillabe.sillandia.domain.RoundFactory;
import it.sillabe.sillandia.domain.model.GameMode;
import it.sillabe.sillandia.domain.model.Rounds;
import it.sillabe.sillandia.domain.model.WordItem;
import it.sillabe.sillandia.domain.port.Scheduler;
import it.sillabe.sillandia.domain.port.SoundEffects;
import it.sillabe.sillandia.domain.port.SpeechService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Game 4, "find the picture": hear the word, touch the right picture.
 * Builds vocabulary and the link between sound and meaning.
 */
public class MatchImageGameController extends GameController {
    private Rounds.Match round;

    public MatchImageGameController(SpeechService speech, SoundEffects fx, RoundFactory factory,
            Scheduler scheduler, ProgressTracker progress, String statsNamespace) {
        super(speech, fx, factory, scheduler, progress, statsNamespace);
    }

    public Rounds.Match round() {
        return round;
    }

    @Override
    public GameMode mode() {
        return GameMode.MATCH;
    }

    @Override
    public String currentItemText() {
        return round == null ? null : round.word.text();
    }

    @Override
    public String answerLabel() {
        return round == null ? null : round.word.emoji();
    }

    @Override
    protected boolean hasRound() {
        return round != null;
    }

    @Override
    protected void newRound(boolean sayInstruction) {
        round = factory.nextMatchImageRound();
        resetRoundState();
        notifyChanged();
        List<String> keys = new ArrayList<>();
        if (sayInstruction) keys.add("instr_match");
        keys.add(round.word.clipKey());
        speakPrompt(keys);
    }

    @Override
    protected void repeatPrompt() {
        speakPrompt(Collections.singletonList(round.word.clipKey()));
    }

    private int indexOfWord() {
        for (int i = 0; i < round.choices.size(); i++) {
            if (round.choices.get(i).text().equals(round.word.text())) return i;
        }
        return -1;
    }

    public void onTileTap(int index) {
        final Rounds.Match r = round;
        if (r == null || !canTap(index)) return;
        WordItem tapped = r.choices.get(index);
        if (tapped.text().equals(r.word.text())) {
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
            // The touched picture is named all the same: a mistake teaches too.
            registerWrong(index, indexOfWord(),
                    Arrays.asList(tapped.clipKey(), randomRetry(), r.word.clipKey()), true);
        }
    }
}
