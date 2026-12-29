// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.domain;

import java.util.LinkedHashMap;
import java.util.Map;

/** A snapshot of the child's progress that can be saved. */
public final class ProgressData {
    public int totalStars;

    /** Mistakes so far per item; the key is {@code <language>/<mode>/<text>}. */
    public final Map<String, Integer> itemErrors;

    public ProgressData() {
        this(0, new LinkedHashMap<>());
    }

    public ProgressData(int totalStars, Map<String, Integer> itemErrors) {
        this.totalStars = totalStars;
        this.itemErrors = new LinkedHashMap<>(itemErrors);
    }
}
