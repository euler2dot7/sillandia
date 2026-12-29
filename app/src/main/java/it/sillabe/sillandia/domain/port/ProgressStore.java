// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.domain.port;

import it.sillabe.sillandia.domain.ProgressData;

/** Keeps the child's progress between sessions. */
public interface ProgressStore {
    ProgressData load();

    void save(ProgressData data);
}
