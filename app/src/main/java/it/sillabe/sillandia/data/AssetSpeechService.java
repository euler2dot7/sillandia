// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.data;

import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import it.sillabe.sillandia.domain.port.SpeechService;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

/**
 * The voice: recorded clips shipped inside the app, one file per syllable,
 * word and phrase. Everything happens on the main thread.
 */
public final class AssetSpeechService implements SpeechService {
    /** Never block the game if the "finished" signal of a clip does not arrive. */
    private static final int CLIP_TIMEOUT_MS = 4000;

    private final AssetManager assets;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String folder;
    private MediaPlayer player;
    /** Every new request makes older ones obsolete, so a cut-off sequence does not talk over the new one. */
    private int token;
    /** While silent (the app is in the background) clips "finish" at once, without sound. */
    private boolean silent;
    private Runnable finishCurrentClip;

    public AssetSpeechService(AssetManager assets, String folder) {
        this.assets = assets;
        this.folder = folder;
    }

    /** Switches to another set of recordings, for another language. */
    public void setFolder(String folder) {
        cancelCurrent();
        this.folder = folder;
    }

    /**
     * Silent mode, for when the app is not on screen: nothing is heard, but
     * every clip still reports that it finished, so a game in progress moves
     * on instead of freezing half-way through a sentence.
     */
    public void setSilent(boolean silent) {
        this.silent = silent;
        if (silent && finishCurrentClip != null) {
            releasePlayer();
            handler.post(finishCurrentClip);
        }
    }

    @Override
    public void play(String clipKey, Runnable done) {
        playSequence(Collections.singletonList(clipKey), DEFAULT_GAP_MS, done);
    }

    @Override
    public void playSequence(List<String> clipKeys, int gapMs, Runnable done) {
        cancelCurrent();
        playFrom(clipKeys, 0, gapMs, token, done);
    }

    @Override
    public void stop() {
        cancelCurrent();
    }

    private void cancelCurrent() {
        token++;
        handler.removeCallbacksAndMessages(null);
        finishCurrentClip = null;
        releasePlayer();
    }

    private void playFrom(final List<String> keys, final int index, final int gapMs, final int myToken,
            final Runnable done) {
        if (myToken != token) return;
        if (index >= keys.size()) {
            if (done != null) done.run();
            return;
        }
        playClip(keys.get(index), myToken, () -> {
            if (myToken != token) return;
            boolean last = index == keys.size() - 1;
            if (last) playFrom(keys, index + 1, gapMs, myToken, done);
            else handler.postDelayed(() -> playFrom(keys, index + 1, gapMs, myToken, done), gapMs);
        });
    }

    private void playClip(String clipKey, final int myToken, final Runnable finished) {
        releasePlayer();
        final Runnable[] once = {finished};
        final Runnable finish = () -> {
            if (once[0] == null || myToken != token) return;
            Runnable next = once[0];
            once[0] = null;
            finishCurrentClip = null;
            handler.removeCallbacksAndMessages(once);
            next.run();
        };
        finishCurrentClip = finish;
        if (silent) {
            handler.post(finish);
            return;
        }
        try (AssetFileDescriptor file = open(folder + "/" + ClipFiles.fileKey(clipKey))) {
            MediaPlayer p = new MediaPlayer();
            player = p;
            p.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            p.setDataSource(file.getFileDescriptor(), file.getStartOffset(), file.getLength());
            p.setOnCompletionListener(mp -> finish.run());
            p.setOnErrorListener((mp, what, extra) -> {
                finish.run();
                return true;
            });
            p.prepare();
            p.start();
            handler.postAtTime(finish, once, android.os.SystemClock.uptimeMillis() + CLIP_TIMEOUT_MS);
        } catch (IOException | RuntimeException missingOrBusy) {
            // A missing clip or a busy player: the game goes on in silence.
            handler.post(finish);
        }
    }

    /** Recordings can be Opus (.ogg) or MP3. */
    private AssetFileDescriptor open(String clip) throws IOException {
        try {
            return assets.openFd(clip + ".ogg");
        } catch (FileNotFoundException notOpus) {
            return assets.openFd(clip + ".mp3");
        }
    }

    private void releasePlayer() {
        if (player == null) return;
        try {
            player.setOnCompletionListener(null);
            player.setOnErrorListener(null);
            player.release();
        } catch (RuntimeException ignored) {
            // already released
        }
        player = null;
    }
}
