// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia;

import it.sillabe.sillandia.domain.ProgressData;
import it.sillabe.sillandia.domain.port.ProgressStore;
import it.sillabe.sillandia.domain.port.Scheduler;
import it.sillabe.sillandia.domain.port.SoundEffects;
import it.sillabe.sillandia.domain.port.SpeechService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Stand-ins for the outside world, so the rules can be tested alone. */
final class Fakes {
    private Fakes() {
    }

    /** Records what was said. While {@code gated}, speech stays "in progress" until released. */
    static final class Speech implements SpeechService {
        final List<String> played = new ArrayList<>();
        boolean gated;
        private final List<Runnable> waiting = new ArrayList<>();

        @Override
        public void play(String clipKey, Runnable done) {
            playSequence(Collections.singletonList(clipKey), DEFAULT_GAP_MS, done);
        }

        @Override
        public void playSequence(List<String> clipKeys, int gapMs, Runnable done) {
            played.addAll(clipKeys);
            if (done == null) return;
            if (gated) waiting.add(done);
            else done.run();
        }

        @Override
        public void stop() {
            waiting.clear();
        }

        /** Lets everything that was "playing" finish. */
        void release() {
            gated = false;
            List<Runnable> finished = new ArrayList<>(waiting);
            waiting.clear();
            for (Runnable done : finished) done.run();
        }

        boolean saidAnyStartingWith(String prefix) {
            for (String key : played) if (key.startsWith(prefix)) return true;
            return false;
        }
    }

    static final class Fx implements SoundEffects {
        int celebrations;

        @Override
        public void success() {
        }

        @Override
        public void tap() {
        }

        @Override
        public void celebrate() {
            celebrations++;
        }
    }

    /** Runs tasks at once, or, when {@code manual}, only as time is advanced by hand. */
    static final class Clock implements Scheduler {
        boolean manual;
        private long now;
        private final List<Task> tasks = new ArrayList<>();

        private static final class Task implements Cancellable {
            final long at;
            final Runnable action;
            boolean cancelled;

            Task(long at, Runnable action) {
                this.at = at;
                this.action = action;
            }

            @Override
            public void cancel() {
                cancelled = true;
            }
        }

        @Override
        public Cancellable after(int millis, Runnable task) {
            Task t = new Task(now + millis, task);
            if (manual) tasks.add(t);
            else task.run();
            return t;
        }

        void advance(int millis) {
            now += millis;
            List<Task> due = new ArrayList<>();
            for (Task t : tasks) if (t.at <= now) due.add(t);
            tasks.removeAll(due);
            for (Task t : due) if (!t.cancelled) t.action.run();
        }
    }

    static final class MemoryStore implements ProgressStore {
        ProgressData saved = new ProgressData();
        int saves;

        @Override
        public ProgressData load() {
            return new ProgressData(saved.totalStars, saved.itemErrors);
        }

        @Override
        public void save(ProgressData data) {
            saves++;
            saved = new ProgressData(data.totalStars, data.itemErrors);
        }
    }
}
