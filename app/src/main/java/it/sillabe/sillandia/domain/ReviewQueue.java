// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.domain;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Light spaced repetition: every mistake puts the item back in the queue,
 * and it becomes the target again a few rounds later.
 */
public final class ReviewQueue {
    public static final int DEFAULT_DELAY = 3;

    private final Map<String, Integer> due = new LinkedHashMap<>();

    public void recordMiss(String text) {
        recordMiss(text, DEFAULT_DELAY);
    }

    public void recordMiss(String text, int delay) {
        due.put(text, delay);
    }

    public void onRoundStarted() {
        for (Map.Entry<String, Integer> entry : due.entrySet()) {
            if (entry.getValue() > 0) entry.setValue(entry.getValue() - 1);
        }
    }

    /** An item whose wait is over, or null. */
    public String peekDue() {
        for (Map.Entry<String, Integer> entry : due.entrySet()) {
            if (entry.getValue() <= 0) return entry.getKey();
        }
        return null;
    }

    public void remove(String text) {
        due.remove(text);
    }
}
