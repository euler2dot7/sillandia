// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.domain.port;

import java.util.List;

/**
 * The voice of the game. Plays clips named by a logical key.
 *
 * {@code done} runs when the sound has finished. A request that is cut short
 * by a newer one, or by {@link #stop()}, never runs its {@code done}.
 */
public interface SpeechService {
    int DEFAULT_GAP_MS = 450;

    void play(String clipKey, Runnable done);

    /** Plays the clips one after another with a pause of {@code gapMs} between them. */
    void playSequence(List<String> clipKeys, int gapMs, Runnable done);

    /** Silences whatever is playing, at once. */
    void stop();
}
