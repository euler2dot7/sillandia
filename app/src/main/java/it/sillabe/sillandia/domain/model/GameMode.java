// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.domain.model;

/** The five games. {@link #key()} is the name used in saved statistics. */
public enum GameMode {
    LISTEN("listen"),
    BUILD("build"),
    FIRST("first"),
    MATCH("match"),
    RIVER("river");

    private final String key;

    GameMode(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    /** The mode saved under {@code key}, or null if there is none. */
    public static GameMode fromKey(String key) {
        for (GameMode mode : values()) if (mode.key.equals(key)) return mode;
        return null;
    }
}
