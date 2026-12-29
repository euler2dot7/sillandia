// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.domain;

import it.sillabe.sillandia.domain.model.GameMode;
import it.sillabe.sillandia.domain.model.Rounds;
import it.sillabe.sillandia.domain.model.Syllable;
import it.sillabe.sillandia.domain.model.WordItem;
import it.sillabe.sillandia.domain.port.ContentRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Makes the rounds of every game.
 *
 * Teaching rules (age four):
 * - always exactly three choices in the classic games (least mental load);
 * - the river shows more, but few at a time;
 * - never the same target twice in a row;
 * - in "first syllable" the wrong choices do not start with the same letter
 *   as the answer, to avoid confusing sounds;
 * - spaced repetition: an item answered wrongly comes back a few rounds later.
 */
public final class RoundFactory {
    private static final int CLASSIC_CHOICES = 3;
    public static final int RIVER_CHOICES = 7;
    /** Items missed in earlier sessions come back sooner than fresh mistakes. */
    private static final int SEED_DELAY = 2;

    private final ContentRepository content;
    private final Random random;
    private final Map<GameMode, ReviewQueue> review = new EnumMap<>(GameMode.class);
    private final Map<GameMode, String> last = new EnumMap<>(GameMode.class);

    public RoundFactory(ContentRepository content, Random random) {
        this(content, random, Collections.emptyMap());
    }

    /** @param reviewSeed per game, the items that were hard in past sessions */
    public RoundFactory(ContentRepository content, Random random, Map<GameMode, List<String>> reviewSeed) {
        this.content = content;
        this.random = random;
        for (GameMode mode : GameMode.values()) review.put(mode, new ReviewQueue());
        for (Map.Entry<GameMode, List<String>> entry : reviewSeed.entrySet()) {
            for (String text : entry.getValue()) review.get(entry.getKey()).recordMiss(text, SEED_DELAY);
        }
    }

    /** Reports a mistake: the item will be the target again a few rounds from now. */
    public void reportMiss(GameMode mode, String text) {
        review.get(mode).recordMiss(text);
    }

    public Rounds.Listen nextListenRound() {
        Syllable target = pickSyllable(GameMode.LISTEN);
        return new Rounds.Listen(target, withOtherSyllables(target, CLASSIC_CHOICES));
    }

    public Rounds.Build nextBuildRound() {
        // One-syllable words are left out: building needs at least two pieces.
        String previous = last.get(GameMode.BUILD);
        WordItem word = dueWord(GameMode.BUILD, true);
        if (word == null) {
            List<WordItem> candidates = new ArrayList<>();
            for (WordItem w : content.words()) {
                if (w.syllables().size() > 1 && !w.text().equals(previous)) candidates.add(w);
            }
            word = pick(candidates);
        }
        last.put(GameMode.BUILD, word.text());
        return new Rounds.Build(word, shuffled(word.syllables()));
    }

    public Rounds.First nextFirstSyllableRound() {
        WordItem word = pickWord(GameMode.FIRST);
        Syllable answer = word.firstSyllable();
        // Wrong choices never begin with the answer's first letter.
        List<Syllable> candidates = new ArrayList<>();
        for (Syllable s : content.syllables()) {
            if (!s.equals(answer) && s.text().charAt(0) != answer.text().charAt(0)) candidates.add(s);
        }
        List<Syllable> choices = new ArrayList<>();
        choices.add(answer);
        choices.addAll(shuffled(candidates).subList(0, CLASSIC_CHOICES - 1));
        return new Rounds.First(word, shuffled(choices));
    }

    public Rounds.Match nextMatchImageRound() {
        WordItem word = pickWord(GameMode.MATCH);
        // Wrong choices all have different pictures, so the choice is clear to the eye.
        List<WordItem> pool = new ArrayList<>();
        for (WordItem w : content.words()) if (!w.text().equals(word.text())) pool.add(w);
        List<WordItem> choices = new ArrayList<>();
        choices.add(word);
        for (WordItem candidate : shuffled(pool)) {
            if (choices.size() == CLASSIC_CHOICES) break;
            boolean samePicture = false;
            for (WordItem chosen : choices) samePicture |= chosen.emoji().equals(candidate.emoji());
            if (!samePicture) choices.add(candidate);
        }
        return new Rounds.Match(word, shuffled(choices));
    }

    public Rounds.River nextRiverRound() {
        Syllable target = pickSyllable(GameMode.RIVER);
        return new Rounds.River(target, withOtherSyllables(target, RIVER_CHOICES));
    }

    // ---- choosing targets ----

    /** The review item that is due for this game, if it may be the next target. */
    private String dueTarget(GameMode mode) {
        ReviewQueue queue = review.get(mode);
        queue.onRoundStarted();
        String due = queue.peekDue();
        if (due == null || due.equals(last.get(mode))) return null;
        queue.remove(due);
        return due;
    }

    private Syllable pickSyllable(GameMode mode) {
        String previous = last.get(mode);
        Syllable target = null;
        String due = dueTarget(mode);
        if (due != null) {
            for (Syllable s : content.syllables()) {
                if (s.text().equals(due)) {
                    target = s;
                    break;
                }
            }
        }
        if (target == null) {
            List<Syllable> candidates = new ArrayList<>();
            for (Syllable s : content.syllables()) if (!s.text().equals(previous)) candidates.add(s);
            target = pick(candidates);
        }
        last.put(mode, target.text());
        return target;
    }

    private WordItem dueWord(GameMode mode, boolean multiSyllableOnly) {
        String due = dueTarget(mode);
        if (due == null) return null;
        for (WordItem w : content.words()) {
            if (w.text().equals(due) && (!multiSyllableOnly || w.syllables().size() > 1)) return w;
        }
        return null;
    }

    private WordItem pickWord(GameMode mode) {
        String previous = last.get(mode);
        WordItem word = dueWord(mode, false);
        if (word == null) {
            List<WordItem> candidates = new ArrayList<>();
            for (WordItem w : content.words()) if (!w.text().equals(previous)) candidates.add(w);
            word = pick(candidates);
        }
        last.put(mode, word.text());
        return word;
    }

    /** The target plus enough other syllables to make {@code count}, shuffled. */
    private List<Syllable> withOtherSyllables(Syllable target, int count) {
        List<Syllable> others = new ArrayList<>();
        for (Syllable s : content.syllables()) if (!s.equals(target)) others.add(s);
        List<Syllable> choices = new ArrayList<>();
        choices.add(target);
        choices.addAll(shuffled(others).subList(0, count - 1));
        return shuffled(choices);
    }

    private <T> T pick(List<T> list) {
        return list.get(random.nextInt(list.size()));
    }

    private <T> List<T> shuffled(List<T> list) {
        List<T> copy = new ArrayList<>(list);
        Collections.shuffle(copy, random);
        return copy;
    }
}
