// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.domain;

import it.sillabe.sillandia.domain.port.ProgressStore;
import it.sillabe.sillandia.domain.port.Scheduler;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The child's progress while the app runs. Saving is delayed a little so the
 * disk is not written at every touch.
 */
public final class ProgressTracker {
    private static final int SAVE_DELAY_MS = 1000;

    private final ProgressStore store;
    private final Scheduler scheduler;
    private ProgressData data = new ProgressData();
    private Scheduler.Cancellable pendingSave;

    public ProgressTracker(ProgressStore store, Scheduler scheduler) {
        this.store = store;
        this.scheduler = scheduler;
    }

    public void load() {
        data = store.load();
    }

    public int totalStars() {
        return data.totalStars;
    }

    public void addStar() {
        data.totalStars += 1;
        scheduleSave();
    }

    public void bumpError(String key) {
        Integer errors = data.itemErrors.get(key);
        data.itemErrors.put(key, errors == null ? 1 : errors + 1);
        scheduleSave();
    }

    /**
     * An item solved at the first try: its debt drops by one, and at zero it
     * leaves the statistics (no eternal review, no ever-growing saved data).
     */
    public void decayError(String key) {
        Integer errors = data.itemErrors.get(key);
        if (errors == null) return;
        if (errors <= 1) data.itemErrors.remove(key);
        else data.itemErrors.put(key, errors - 1);
        scheduleSave();
    }

    /** Mistakes recorded for one language; keys start with {@code namespace/}. */
    public Map<String, Integer> errorsInNamespace(String namespace) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : data.itemErrors.entrySet()) {
            if (entry.getKey().startsWith(namespace + "/")) result.put(entry.getKey(), entry.getValue());
        }
        return result;
    }

    /** Saves right now (the app is going to the background). */
    public void flush() {
        if (pendingSave != null) pendingSave.cancel();
        pendingSave = null;
        store.save(data);
    }

    private void scheduleSave() {
        if (pendingSave != null) pendingSave.cancel();
        pendingSave = scheduler.after(SAVE_DELAY_MS, () -> {
            pendingSave = null;
            store.save(data);
        });
    }
}
