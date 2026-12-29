// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.presentation;

import it.sillabe.sillandia.domain.ProgressTracker;
import it.sillabe.sillandia.domain.RoundFactory;
import it.sillabe.sillandia.domain.model.GameMode;
import it.sillabe.sillandia.domain.model.Syllable;
import it.sillabe.sillandia.domain.model.WordItem;
import it.sillabe.sillandia.domain.port.Scheduler;
import it.sillabe.sillandia.domain.port.SoundEffects;
import it.sillabe.sillandia.domain.port.SpeechService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * What every game shares (template method): stars, praise, the party every
 * five stars, and the rules that make random tapping pointless, all of them
 * gentle and never punishing:
 * - tiles stay off until the spoken task has finished (listen first);
 * - a mistake freezes the board for a moment to think, and the wrong tile
 *   stays faded;
 * - a star only for an answer right at the first try (praise always);
 * - after two mistakes the right tile pulses as a hint.
 *
 * Subclasses supply the round of their own game. The screen observes the
 * public state through {@link Listener}.
 */
public abstract class GameController {

    /** Told whenever something the screen shows has changed. */
    public interface Listener {
        void onChanged();
    }

    /** One step of a spoken, timed sequence; calls {@code next} when it is over. */
    protected interface Step {
        void run(Runnable next);
    }

    private static final String[] PRAISES = {
        "praise_1", "praise_2", "praise_3", "praise_4", "praise_5", "praise_6",
    };
    private static final String[] RETRIES = {"retry_1", "retry_2", "retry_3"};
    private static final int PROMPT_GAP_MS = 600;
    private static final int WRONG_GAP_MS = 420;
    private static final int THINKING_TIME_MS = 800;
    private static final int CHANT_GAP_MS = 180;
    private static final int HINT_AFTER_MISTAKES = 2;
    private static final int STARS_PER_PARTY = 5;

    protected final SpeechService speech;
    protected final SoundEffects fx;
    protected final RoundFactory factory;
    private final Scheduler scheduler;
    /** Saved progress; null in tests that do not need it. */
    private final ProgressTracker progress;
    /** Prefix of the statistics keys (the current language, for example "it"). */
    private final String statsNamespace;
    private final Random random = new Random();

    private int stars;
    private boolean locked;
    private boolean inputEnabled;
    private int mistakes;
    private int hintIndex = -1;
    private final Map<Integer, TileMood> moods = new HashMap<>();
    private int litSyllable = -1;
    private boolean wordLit;
    private boolean firstRound = true;
    private boolean disposed;
    /** A newer spoken task makes an older one obsolete: it must not switch the tiles on. */
    private int promptGeneration;
    private Listener listener;
    private Runnable onCelebration;

    protected GameController(SpeechService speech, SoundEffects fx, RoundFactory factory,
            Scheduler scheduler, ProgressTracker progress, String statsNamespace) {
        this.speech = speech;
        this.fx = fx;
        this.factory = factory;
        this.scheduler = scheduler;
        this.progress = progress;
        this.statsNamespace = statsNamespace;
    }

    // ---- what the screen reads ----

    /** Stars won in this visit to the game. */
    public int stars() {
        return stars;
    }

    /** True while feedback is playing: nothing can be touched. */
    public boolean locked() {
        return locked;
    }

    /** False while the task is being spoken: listen first, answer after. */
    public boolean inputEnabled() {
        return inputEnabled;
    }

    /** Mistakes in the current round; zero at success means a star. */
    public int mistakes() {
        return mistakes;
    }

    /** Tile to pulse as a hint, or -1. */
    public int hintIndex() {
        return hintIndex;
    }

    /** The mood of a tile, with the hint taking priority. */
    public TileMood moodOf(int index) {
        if (hintIndex == index) return TileMood.HINT;
        TileMood mood = moods.get(index);
        return mood == null ? TileMood.IDLE : mood;
    }

    /** The mood recorded for a tile, or null when it has none. */
    public TileMood rawMood(int index) {
        return moods.get(index);
    }

    /** Syllable lit during the closing sing-along, or -1. */
    public int litSyllable() {
        return litSyllable;
    }

    /** True when the whole word is lit, after its syllables. */
    public boolean wordLit() {
        return wordLit;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    /** Called at the big party (every five stars). */
    public void setOnCelebration(Runnable onCelebration) {
        this.onCelebration = onCelebration;
    }

    // ---- what each game provides ----

    public abstract GameMode mode();

    /** Text of the current target item, or null when no round is active. */
    public abstract String currentItemText();

    /** What the right tile shows in the current round (for diagnostics), or null. */
    public abstract String answerLabel();

    /** Starts a new round and speaks its task. */
    protected abstract void newRound(boolean sayInstruction);

    /** Speaks the current task again. */
    protected abstract void repeatPrompt();

    protected abstract boolean hasRound();

    // ---- what the screen calls ----

    /** Starts the game (called when its screen appears). */
    public final void start() {
        newRound(firstRound);
        firstRound = false;
    }

    /** Says the task again (loudspeaker button, picture bubble, mascot). */
    public final void replay() {
        if (!hasRound() || locked || !inputEnabled) return;
        repeatPrompt();
    }

    /** Leaves the game: silences the voice and stops every pending step. */
    public void dispose() {
        disposed = true;
        speech.stop();
    }

    // ---- building blocks for the games ----

    protected final boolean disposed() {
        return disposed;
    }

    protected final void notifyChanged() {
        if (!disposed && listener != null) listener.onChanged();
    }

    protected final String randomPraise() {
        return PRAISES[random.nextInt(PRAISES.length)];
    }

    protected final String randomRetry() {
        return RETRIES[random.nextInt(RETRIES.length)];
    }

    /** To be called at the beginning of every round. */
    protected void resetRoundState() {
        moods.clear();
        mistakes = 0;
        hintIndex = -1;
        litSyllable = -1;
        wordLit = false;
        locked = false;
        inputEnabled = false;
    }

    protected final void setMood(int index, TileMood mood) {
        moods.put(index, mood);
    }

    protected final void lock() {
        locked = true;
    }

    protected final void clearHint() {
        hintIndex = -1;
    }

    /** A tile can be touched when the task is over, nothing is playing, and it was not tried yet. */
    protected final boolean canTap(int index) {
        return inputEnabled && !locked && moods.get(index) == null;
    }

    /** Speaks the task with the tiles off; they switch on when it ends. */
    protected final void speakPrompt(List<String> keys) {
        speakPrompt(keys, PROMPT_GAP_MS);
    }

    protected final void speakPrompt(List<String> keys, int gapMs) {
        final int generation = ++promptGeneration;
        inputEnabled = false;
        notifyChanged();
        speech.playSequence(keys, gapMs, () -> {
            if (disposed || generation != promptGeneration) return;
            inputEnabled = true;
            notifyChanged();
        });
    }

    /** Runs the steps one after another; stops quietly if the game was left. */
    protected final void run(Step... steps) {
        runFrom(steps, 0, null);
    }

    private void runFrom(final Step[] steps, final int index, final Runnable afterAll) {
        if (disposed) return;
        if (index >= steps.length) {
            if (afterAll != null) afterAll.run();
            return;
        }
        steps[index].run(() -> runFrom(steps, index + 1, afterAll));
    }

    /** Several steps as one. */
    protected final Step all(final Step... steps) {
        return next -> runFrom(steps, 0, next);
    }

    protected final Step pause(final int millis) {
        return next -> scheduler.after(millis, next);
    }

    protected final Step say(final int gapMs, final String... keys) {
        return next -> speech.playSequence(Arrays.asList(keys), gapMs, next);
    }

    protected final Step say(String key) {
        return next -> speech.play(key, next);
    }

    protected final Step then(final Runnable action) {
        return next -> {
            action.run();
            next.run();
        };
    }

    /** A mistake on the current item: it joins the review queue and the saved statistics. */
    private void reportMiss() {
        String text = currentItemText();
        if (text == null) return;
        factory.reportMiss(mode(), text);
        if (progress != null) progress.bumpError(statsKey(text));
    }

    private String statsKey(String text) {
        return statsNamespace + "/" + mode().key() + "/" + text;
    }

    /**
     * A wrong answer: the tile shakes, the whole board freezes for the time
     * to think, then the tile stays faded (the elimination is visible) and
     * after two mistakes the right answer lights up as a hint.
     *
     * @param correct index of the right tile, or -1 when there is none to point at
     * @param keepDim false in "build": a faded double syllable (ba-NA-NA)
     *                would block a later slot that needs it
     */
    protected final void registerWrong(final int tapped, final int correct, List<String> clips,
            final boolean keepDim) {
        mistakes += 1;
        reportMiss();
        locked = true;
        moods.put(tapped, TileMood.WOBBLE);
        notifyChanged();
        run(
            say(WRONG_GAP_MS, clips.toArray(new String[0])),
            pause(THINKING_TIME_MS),
            next -> {
                if (keepDim) moods.put(tapped, TileMood.DIM);
                else moods.remove(tapped);
                if (mistakes >= HINT_AFTER_MISTAKES && correct >= 0) {
                    hintIndex = correct;
                    notifyChanged();
                    speech.play("hint", next);
                } else {
                    next.run();
                }
            },
            then(() -> {
                locked = false;
                notifyChanged();
            }));
    }

    /** Reads the word again syllable by syllable, lighting each one, then the whole word. */
    protected final Step chant(final WordItem word) {
        List<Step> steps = new ArrayList<>();
        for (int i = 0; i < word.syllables().size(); i++) {
            final int index = i;
            steps.add(then(() -> {
                litSyllable = index;
                notifyChanged();
            }));
            steps.add(say(new Syllable(word.syllables().get(i)).clipKey()));
            steps.add(pause(CHANT_GAP_MS));
        }
        steps.add(then(() -> {
            litSyllable = -1;
            wordLit = true;
            notifyChanged();
        }));
        steps.add(say(word.clipKey()));
        return all(steps.toArray(new Step[0]));
    }

    /**
     * Records a success: a star only at the first try (guessing does not
     * collect), and a party every five stars.
     */
    protected final Step award() {
        return next -> {
            if (mistakes > 0) {
                next.run();
                return;
            }
            stars += 1;
            if (progress != null) {
                progress.addStar();
                // Solved at the first try: its debt of mistakes shrinks, so
                // items that are learnt leave the review queue.
                String text = currentItemText();
                if (text != null) progress.decayError(statsKey(text));
            }
            notifyChanged();
            if (stars % STARS_PER_PARTY == 0) {
                if (onCelebration != null) onCelebration.run();
                fx.celebrate();
                speech.play("celebrate", next);
            } else {
                next.run();
            }
        };
    }
}
