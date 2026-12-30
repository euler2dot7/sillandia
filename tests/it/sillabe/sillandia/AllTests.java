// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia;

import it.sillabe.sillandia.data.ClipFiles;
import it.sillabe.sillandia.data.EnglishContent;
import it.sillabe.sillandia.data.ItalianContent;
import it.sillabe.sillandia.data.RussianContent;
import it.sillabe.sillandia.domain.ProgressTracker;
import it.sillabe.sillandia.domain.ReviewQueue;
import it.sillabe.sillandia.domain.RoundFactory;
import it.sillabe.sillandia.domain.model.GameMode;
import it.sillabe.sillandia.domain.model.Rounds;
import it.sillabe.sillandia.domain.model.Syllable;
import it.sillabe.sillandia.domain.model.WordItem;
import it.sillabe.sillandia.domain.port.ContentRepository;
import it.sillabe.sillandia.presentation.AppLang;
import it.sillabe.sillandia.presentation.BuildGameController;
import it.sillabe.sillandia.presentation.FirstSyllableGameController;
import it.sillabe.sillandia.presentation.ListenGameController;
import it.sillabe.sillandia.presentation.MatchImageGameController;
import it.sillabe.sillandia.presentation.RiverGameController;
import it.sillabe.sillandia.presentation.TileMood;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Tests of the rules, runnable with nothing but a JDK:
 * {@code tests/run.sh}. The first twenty mirror the tests of the original
 * Flutter app one for one; the rest cover what is new in this version.
 */
public final class AllTests {
    private static int passed, failed;

    private interface Body {
        void run() throws Exception;
    }

    private static void test(String name, Body body) {
        try {
            body.run();
            passed++;
            System.out.println("  ok    " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("  FAIL  " + name + "\n        " + t);
        }
    }

    private static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }

    private static void equal(Object expected, Object actual, String what) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(what + ": expected " + expected + " but was " + actual);
        }
    }

    private static final ContentRepository IT = new ItalianContent();
    private static final ContentRepository RU = new RussianContent();
    private static final ContentRepository EN = new EnglishContent();
    private static final ContentRepository[] ALL = {IT, RU, EN};

    private static ListenGameController listen(Fakes.Speech speech, ProgressTracker progress) {
        return new ListenGameController(speech, new Fakes.Fx(), new RoundFactory(IT, new Random(1)),
                new Fakes.Clock(), progress, "it");
    }

    private static int correctIndex(ListenGameController c) {
        return c.round().choices.indexOf(c.round().target);
    }

    private static int wrongIndex(ListenGameController c, Integer... except) {
        Set<Integer> skip = new HashSet<>(Arrays.asList(except));
        for (int i = 0; i < c.round().choices.size(); i++) {
            if (i != correctIndex(c) && !skip.contains(i)) return i;
        }
        throw new IllegalStateException("no wrong choice left");
    }

    private static List<String> sorted(List<String> list) {
        List<String> copy = new ArrayList<>(list);
        Collections.sort(copy);
        return copy;
    }

    public static void main(String[] args) {
        System.out.println("Content and round rules (from the original widget_test.dart)");

        test("content: 70 Italian syllables, words with emoji, no duplicates", () -> {
            equal(70, IT.syllables().size(), "syllables");
            check(!IT.words().isEmpty(), "words");
            Set<String> texts = new HashSet<>();
            for (WordItem w : IT.words()) {
                check(!w.syllables().isEmpty(), "syllables of " + w);
                check(!w.emoji().isEmpty(), "emoji of " + w);
                check(texts.add(w.text()), "duplicate word " + w);
            }
        });

        test("listen round: 3 choices, target included, no doubles", () -> {
            RoundFactory f = new RoundFactory(IT, new Random(1));
            for (int i = 0; i < 200; i++) {
                Rounds.Listen r = f.nextListenRound();
                equal(3, r.choices.size(), "choices");
                check(r.choices.contains(r.target), "target included");
                equal(3, new HashSet<>(r.choices).size(), "distinct");
            }
        });

        test("listen round: never the same target twice in a row", () -> {
            RoundFactory f = new RoundFactory(IT, new Random(2));
            Syllable previous = f.nextListenRound().target;
            for (int i = 0; i < 200; i++) {
                Syllable next = f.nextListenRound().target;
                check(!next.equals(previous), "repeated " + next);
                previous = next;
            }
        });

        test("build round: pieces are the word's syllables, never one-syllable words", () -> {
            for (ContentRepository repo : ALL) {
                RoundFactory f = new RoundFactory(repo, new Random(3));
                for (int i = 0; i < 200; i++) {
                    Rounds.Build r = f.nextBuildRound();
                    check(r.word.syllables().size() > 1, "one-syllable word " + r.word);
                    equal(sorted(r.word.syllables()), sorted(r.pieces), "pieces");
                }
            }
        });

        test("first syllable: answer included, wrong choices start with another letter", () -> {
            for (ContentRepository repo : ALL) {
                RoundFactory f = new RoundFactory(repo, new Random(4));
                for (int i = 0; i < 200; i++) {
                    Rounds.First r = f.nextFirstSyllableRound();
                    equal(3, new HashSet<>(r.choices).size(), "distinct choices");
                    check(r.choices.contains(r.answer()), "answer included");
                    for (Syllable c : r.choices) {
                        if (!c.equals(r.answer())) {
                            check(c.text().charAt(0) != r.answer().text().charAt(0), "same first letter " + c);
                        }
                    }
                }
            }
        });

        test("Russian content: 71 syllables and 35 words with emoji, no duplicates", () -> {
            equal(71, RU.syllables().size(), "syllables");
            equal(35, RU.words().size(), "words");
            Set<String> texts = new HashSet<>();
            for (WordItem w : RU.words()) {
                check(!w.emoji().isEmpty(), "emoji of " + w);
                check(texts.add(w.text()), "duplicate word " + w);
            }
        });

        test("English content: 70 short syllables, 14 for each vowel, and words with their own pictures", () -> {
            equal(70, new HashSet<>(EN.syllables()).size(), "syllables");
            Map<Character, Integer> perVowel = new java.util.HashMap<>();
            for (Syllable s : EN.syllables()) {
                String t = s.text();
                check(t.matches("[B-DF-HJ-NP-TV-Z][AEIOU][B-DF-HJ-NP-TV-Z]"), "not consonant-vowel-consonant: " + t);
                perVowel.merge(t.charAt(1), 1, Integer::sum);
            }
            for (int count : perVowel.values()) equal(14, count, "syllables for each vowel");
            equal(57, EN.words().size(), "words");
            Set<String> texts = new HashSet<>(), pictures = new HashSet<>();
            for (WordItem w : EN.words()) {
                check(texts.add(w.text()), "duplicate word " + w);
                // A picture that could be two words would make "guess" unfair.
                check(pictures.add(w.emoji()), "picture used twice: " + w);
                for (String s : w.syllables()) check(s.length() <= 4, "syllable too long for a tile: " + s);
                // A one-syllable word must be one of the syllables taught in "listen".
                if (w.syllables().size() == 1) check(EN.syllables().contains(w.firstSyllable()), "not taught: " + w);
            }
        });

        test("match round: 3 choices, target included, all pictures different", () -> {
            for (ContentRepository repo : ALL) {
                RoundFactory f = new RoundFactory(repo, new Random(5));
                String previous = "";
                for (int i = 0; i < 200; i++) {
                    Rounds.Match r = f.nextMatchImageRound();
                    equal(3, r.choices.size(), "choices");
                    check(r.choices.contains(r.word), "target included");
                    Set<String> pictures = new HashSet<>();
                    for (WordItem c : r.choices) pictures.add(c.emoji());
                    equal(3, pictures.size(), "distinct pictures");
                    check(!r.word.text().equals(previous), "repeated " + r.word);
                    previous = r.word.text();
                }
            }
        });

        test("river round: 7 distinct choices, target included, no repetition", () -> {
            RoundFactory f = new RoundFactory(IT, new Random(6));
            String previous = "";
            for (int i = 0; i < 200; i++) {
                Rounds.River r = f.nextRiverRound();
                equal(7, r.choices.size(), "choices");
                check(r.choices.contains(r.target), "target included");
                equal(7, new HashSet<>(r.choices).size(), "distinct");
                check(!r.target.text().equals(previous), "repeated " + r.target);
                previous = r.target.text();
            }
        });

        test("ReviewQueue: a mistake becomes due after the delay", () -> {
            ReviewQueue q = new ReviewQueue();
            q.recordMiss("MA", 3);
            equal(null, q.peekDue(), "not due yet");
            q.onRoundStarted();
            q.onRoundStarted();
            equal(null, q.peekDue(), "not due after two rounds");
            q.onRoundStarted();
            equal("MA", q.peekDue(), "due after three rounds");
            q.remove("MA");
            equal(null, q.peekDue(), "removed");
        });

        test("spaced repetition: the missed syllable comes back as target", () -> {
            RoundFactory f = new RoundFactory(IT, new Random(7));
            f.reportMiss(GameMode.LISTEN, "MA");
            List<String> targets = new ArrayList<>();
            for (int i = 0; i < 5; i++) targets.add(f.nextListenRound().target.text());
            check(targets.contains("MA"), "MA in " + targets);
        });

        test("review seed: mistakes saved in past sessions come back soon", () -> {
            Map<GameMode, List<String>> seed = new EnumMap<>(GameMode.class);
            seed.put(GameMode.BUILD, Collections.singletonList("BANANA"));
            RoundFactory f = new RoundFactory(IT, new Random(8), seed);
            List<String> targets = new ArrayList<>();
            for (int i = 0; i < 4; i++) targets.add(f.nextBuildRound().word.text());
            check(targets.contains("BANANA"), "BANANA in " + targets);
        });

        System.out.println("Anti-guessing rules (from the original game_controller_test.dart)");

        test("gating: touches while the task is spoken are ignored", () -> {
            Fakes.Speech speech = new Fakes.Speech();
            speech.gated = true;
            ListenGameController c = listen(speech, null);
            c.start();
            check(!c.inputEnabled(), "input off while speaking");
            c.onTileTap(correctIndex(c));
            for (int i = 0; i < 3; i++) equal(null, c.rawMood(i), "tile " + i + " untouched");
            equal(0, c.stars(), "stars");
            speech.release();
            check(c.inputEnabled(), "input on after the task");
        });

        test("first try: a right answer straight away is a star", () -> {
            Fakes.Speech speech = new Fakes.Speech();
            ListenGameController c = listen(speech, null);
            c.start();
            c.onTileTap(correctIndex(c));
            equal(1, c.stars(), "stars");
            check(speech.saidAnyStartingWith("praise_"), "praise");
        });

        test("round rescued after a mistake: praise yes, star no", () -> {
            Fakes.Speech speech = new Fakes.Speech();
            ListenGameController c = listen(speech, null);
            c.start();
            int wrong = wrongIndex(c);
            c.onTileTap(wrong);
            equal(1, c.mistakes(), "mistakes");
            equal(TileMood.DIM, c.rawMood(wrong), "wrong tile stays faded");
            c.onTileTap(correctIndex(c));
            equal(0, c.stars(), "no star after a mistake");
            check(speech.saidAnyStartingWith("praise_"), "praise stays: feedback is always kind");
        });

        test("lockout: the board is frozen during mistake feedback", () -> {
            Fakes.Speech speech = new Fakes.Speech();
            ListenGameController c = listen(speech, null);
            c.start();
            speech.gated = true;
            c.onTileTap(wrongIndex(c));
            check(c.locked(), "locked");
            int before = c.stars();
            c.onTileTap(correctIndex(c));
            equal(before, c.stars(), "touch ignored during lockout");
            speech.release();
            check(!c.locked(), "unlocked afterwards");
        });

        test("hint: after two mistakes the right tile pulses", () -> {
            Fakes.Speech speech = new Fakes.Speech();
            ListenGameController c = listen(speech, null);
            c.start();
            int w1 = wrongIndex(c);
            c.onTileTap(w1);
            equal(-1, c.hintIndex(), "no hint after one mistake");
            c.onTileTap(wrongIndex(c, w1));
            equal(correctIndex(c), c.hintIndex(), "hint on the right tile");
            equal(TileMood.HINT, c.moodOf(correctIndex(c)), "mood of the right tile");
            check(speech.played.contains("hint"), "hint spoken");
        });

        test("a mistake reaches the review queue and the statistics", () -> {
            Fakes.MemoryStore store = new Fakes.MemoryStore();
            ProgressTracker tracker = new ProgressTracker(store, new Fakes.Clock());
            tracker.load();
            ListenGameController c = listen(new Fakes.Speech(), tracker);
            c.start();
            String target = c.round().target.text();
            c.onTileTap(wrongIndex(c));
            Map<String, Integer> errors = tracker.errorsInNamespace("it");
            equal(1, errors.size(), "entries");
            equal("it/listen/" + target, errors.keySet().iterator().next(), "key");
        });

        test("ProgressTracker: saves after a delay, and stars load again", () -> {
            Fakes.MemoryStore store = new Fakes.MemoryStore();
            Fakes.Clock clock = new Fakes.Clock();
            clock.manual = true;
            ProgressTracker tracker = new ProgressTracker(store, clock);
            tracker.load();
            tracker.addStar();
            tracker.addStar();
            tracker.bumpError("it/listen/MA");
            clock.advance(900);
            equal(0, store.saves, "not saved before the delay");
            clock.advance(300);
            equal(1, store.saves, "saved once, not at every touch");
            equal(2, store.saved.totalStars, "stars saved");
            ProgressTracker again = new ProgressTracker(store, clock);
            again.load();
            equal(2, again.totalStars(), "stars loaded");
            equal(1, again.errorsInNamespace("it").values().iterator().next(), "errors loaded");
        });

        test("build: a touch only speaks, a drop places", () -> {
            Fakes.Speech speech = new Fakes.Speech();
            BuildGameController c = new BuildGameController(speech, new Fakes.Fx(),
                    new RoundFactory(IT, new Random(2)), new Fakes.Clock(), null, "");
            c.start();
            String first = c.round().word.syllables().get(0);
            int piece = c.round().pieces.indexOf(first);
            c.onPieceTap(piece);
            for (String s : c.built()) equal(null, s, "a touch does not place");
            c.onPieceDropped(piece);
            equal(first, c.built().get(0), "first slot");
            equal(TileMood.USED, c.rawMood(piece), "piece used");
        });

        test("build: a wrong drop is a mistake but the piece does not fade", () -> {
            BuildGameController c = new BuildGameController(new Fakes.Speech(), new Fakes.Fx(),
                    new RoundFactory(IT, new Random(3)), new Fakes.Clock(), null, "");
            c.start();
            String expected = c.round().word.syllables().get(0);
            int wrongPiece = -1;
            for (int i = 0; i < c.round().pieces.size(); i++) {
                if (!c.round().pieces.get(i).equals(expected)) {
                    wrongPiece = i;
                    break;
                }
            }
            c.onPieceDropped(wrongPiece);
            equal(1, c.mistakes(), "mistakes");
            equal(null, c.rawMood(wrongPiece), "double syllables must not stay blocked");
        });

        System.out.println("New in this version");

        test("TV remote in build: first press picks up and speaks, second press places", () -> {
            Fakes.Speech speech = new Fakes.Speech();
            BuildGameController c = new BuildGameController(speech, new Fakes.Fx(),
                    new RoundFactory(IT, new Random(2)), new Fakes.Clock(), null, "");
            c.start();
            String first = c.round().word.syllables().get(0);
            int piece = c.round().pieces.indexOf(first);
            speech.played.clear();
            c.onPiecePressed(piece);
            equal(piece, c.heldPiece(), "held after one press");
            equal(null, c.built().get(0), "one press does not place");
            equal(Collections.singletonList(new Syllable(first).clipKey()), speech.played, "piece spoken");
            c.onPiecePressed(piece);
            equal(first, c.built().get(0), "second press places");
            equal(-1, c.heldPiece(), "nothing held afterwards");
        });

        test("build: finishing the word sings it, gives a star and starts a new word", () -> {
            Fakes.Speech speech = new Fakes.Speech();
            BuildGameController c = new BuildGameController(speech, new Fakes.Fx(),
                    new RoundFactory(IT, new Random(5)), new Fakes.Clock(), null, "");
            c.start();
            WordItem word = c.round().word;
            for (String syllable : word.syllables()) {
                for (int i = 0; i < c.round().pieces.size(); i++) {
                    if (c.round().pieces.get(i).equals(syllable) && c.rawMood(i) == null) {
                        c.onPieceDropped(i);
                        break;
                    }
                }
            }
            equal(1, c.stars(), "star");
            check(speech.played.contains(word.clipKey()), "whole word sung");
            check(!c.round().word.text().equals(word.text()), "a new word follows");
        });

        test("first syllable and match: right answer sings the word and gives a star", () -> {
            Fakes.Speech speech = new Fakes.Speech();
            FirstSyllableGameController first = new FirstSyllableGameController(speech, new Fakes.Fx(),
                    new RoundFactory(IT, new Random(9)), new Fakes.Clock(), null, "");
            first.start();
            first.onTileTap(first.round().choices.indexOf(first.round().answer()));
            equal(1, first.stars(), "first: star");

            MatchImageGameController match = new MatchImageGameController(speech, new Fakes.Fx(),
                    new RoundFactory(RU, new Random(9)), new Fakes.Clock(), null, "");
            match.start();
            WordItem word = match.round().word;
            match.onTileTap(match.round().choices.indexOf(word));
            equal(1, match.stars(), "match: star");
            check(speech.played.contains(word.clipKey()), "match: word sung");
        });

        test("river: five first-try answers trigger exactly one party", () -> {
            Fakes.Speech speech = new Fakes.Speech();
            Fakes.Fx fx = new Fakes.Fx();
            RiverGameController c = new RiverGameController(speech, fx,
                    new RoundFactory(IT, new Random(10)), new Fakes.Clock(), null, "");
            final int[] parties = {0};
            c.setOnCelebration(() -> parties[0]++);
            c.start();
            for (int i = 0; i < 5; i++) c.onTileTap(c.round().choices.indexOf(c.round().target));
            equal(5, c.stars(), "stars");
            equal(1, parties[0], "party callback");
            equal(1, fx.celebrations, "party sound");
            check(speech.played.contains("celebrate"), "party voice");
        });

        test("replay is ignored while the task is being spoken", () -> {
            Fakes.Speech speech = new Fakes.Speech();
            speech.gated = true;
            ListenGameController c = listen(speech, null);
            c.start();
            int saidBefore = speech.played.size();
            c.replay();
            equal(saidBefore, speech.played.size(), "nothing new said");
            speech.release();
            c.replay();
            equal(saidBefore + 1, speech.played.size(), "task repeated once it is allowed");
        });

        test("leaving a game stops everything that was still to come", () -> {
            Fakes.Speech speech = new Fakes.Speech();
            ListenGameController c = listen(speech, null);
            c.start();
            speech.gated = true;
            c.onTileTap(correctIndex(c));
            Rounds.Listen round = c.round();
            c.dispose();
            int saidBefore = speech.played.size();
            speech.release();
            equal(saidBefore, speech.played.size(), "no praise after leaving");
            check(c.round() == round, "no new round after leaving");
        });

        test("solving at the first try shrinks an item's saved mistakes", () -> {
            Fakes.MemoryStore store = new Fakes.MemoryStore();
            ProgressTracker tracker = new ProgressTracker(store, new Fakes.Clock());
            tracker.load();
            ListenGameController c = listen(new Fakes.Speech(), tracker);
            c.start();
            tracker.bumpError("it/listen/" + c.round().target.text());
            c.onTileTap(correctIndex(c));
            equal(0, tracker.errorsInNamespace("it").size(), "debt cleared");
            equal(1, tracker.totalStars(), "star counted");
        });

        test("clip file names: Cyrillic keys are transliterated like the recordings", () -> {
            equal("syl_sha", ClipFiles.fileKey("syl_ша"), "ша");
            equal("word_yabloko", ClipFiles.fileKey("word_яблоко"), "яблоко");
            equal("word_yajco", ClipFiles.fileKey("word_яйцо"), "яйцо");
            equal("word_kurica", ClipFiles.fileKey("word_курица"), "курица");
            equal("syl_ry", ClipFiles.fileKey("syl_ры"), "ры");
            equal("word_banana", ClipFiles.fileKey("word_banana"), "latin untouched");
        });

        test("the game starts in the chosen language, else the device's, else English", () -> {
            equal(AppLang.RU, AppLang.startingWith(null, "ru"), "Russian device");
            equal(AppLang.IT, AppLang.startingWith(null, "it"), "Italian device");
            equal(AppLang.EN, AppLang.startingWith(null, "en"), "English device");
            equal(AppLang.EN, AppLang.startingWith(null, "de"), "any other device");
            equal(AppLang.EN, AppLang.startingWith("en", "it"), "a choice wins over the device");
            equal(AppLang.IT, AppLang.startingWith("it", "ru"), "a choice wins over the device");
            equal(AppLang.RU, AppLang.startingWith("ru", "it"), "a choice wins over the device");
            equal(AppLang.RU, AppLang.startingWith("xx", "ru"), "an unknown saved value is ignored");
        });

        test("every voice clip the games can ask for exists (Italian, Russian and English)", () -> {
            String assets = System.getProperty("assets");
            check(assets != null, "run through tests/run.sh, which passes -Dassets");
            String[] fixed = {"welcome", "celebrate", "hint", "instr_listen", "instr_build", "instr_first",
                "instr_match", "instr_river", "praise_1", "praise_2", "praise_3", "praise_4", "praise_5",
                "praise_6", "retry_1", "retry_2", "retry_3"};
            Object[][] languages = {{IT, "audio/" + AppLang.IT.key()}, {RU, "audio/" + AppLang.RU.key()},
                {EN, "audio/" + AppLang.EN.key()}};
            int checked = 0;
            for (Object[] language : languages) {
                ContentRepository repo = (ContentRepository) language[0];
                Set<String> keys = new HashSet<>(Arrays.asList(fixed));
                for (Syllable s : repo.syllables()) keys.add(s.clipKey());
                for (WordItem w : repo.words()) {
                    keys.add(w.clipKey());
                    for (String s : w.syllables()) keys.add(new Syllable(s).clipKey());
                }
                for (String key : keys) {
                    String path = language[1] + "/" + ClipFiles.fileKey(key);
                    File clip = new File(assets, path + ".ogg");
                    if (!clip.isFile()) clip = new File(assets, path + ".mp3");
                    check(clip.isFile() && clip.length() > 500, "missing clip " + clip);
                    checked++;
                }
            }
            check(checked > 500, "only " + checked + " clips checked");
        });

        System.out.println("\n" + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
