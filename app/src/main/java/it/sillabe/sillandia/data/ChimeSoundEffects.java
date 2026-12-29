// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.data;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import it.sillabe.sillandia.domain.port.SoundEffects;

/**
 * Sound effects made in memory, no files: soft sounds for small children,
 * a little bell chord, a "plink", a party arpeggio.
 */
public final class ChimeSoundEffects implements SoundEffects {
    private static final int RATE = 22050;

    private final short[] success = chord(0.45, 523.25, 659.25, 783.99);
    private final short[] tap = chord(0.12, 880.0);
    private final short[] celebrate = arpeggio(0.16, 0.5, 523.25, 659.25, 783.99, 1046.5, 1318.5);
    private AudioTrack track;

    @Override
    public void success() {
        play(success);
    }

    @Override
    public void tap() {
        play(tap);
    }

    @Override
    public void celebrate() {
        play(celebrate);
    }

    /** Sine waves together, with a gentle envelope (8 ms attack, exponential decay). */
    private static short[] chord(double seconds, double... frequencies) {
        double[] samples = new double[(int) Math.round(seconds * RATE)];
        for (double frequency : frequencies) {
            for (int i = 0; i < samples.length; i++) {
                double t = i / (double) RATE;
                double envelope = t < 0.008 ? t / 0.008 : Math.exp(-4.5 * t);
                samples[i] += Math.sin(2 * Math.PI * frequency * t) * envelope * (0.22 / frequencies.length);
            }
        }
        return toPcm(samples);
    }

    /** The notes one after another, each ringing on. */
    private static short[] arpeggio(double step, double noteSeconds, double... frequencies) {
        double total = step * (frequencies.length - 1) + noteSeconds;
        double[] samples = new double[(int) Math.round(total * RATE)];
        int noteLength = (int) Math.round(noteSeconds * RATE);
        for (int k = 0; k < frequencies.length; k++) {
            int start = (int) Math.round(k * step * RATE);
            for (int i = 0; i < noteLength && start + i < samples.length; i++) {
                double t = i / (double) RATE;
                double envelope = t < 0.008 ? t / 0.008 : Math.exp(-5.0 * t);
                samples[start + i] += Math.sin(2 * Math.PI * frequencies[k] * t) * envelope * 0.18;
            }
        }
        return toPcm(samples);
    }

    private static short[] toPcm(double[] samples) {
        short[] pcm = new short[samples.length];
        for (int i = 0; i < pcm.length; i++) {
            pcm[i] = (short) Math.round(Math.max(-1.0, Math.min(1.0, samples[i])) * 32767);
        }
        return pcm;
    }

    private void play(short[] pcm) {
        try {
            if (track != null) track.release();
            track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.length * 2)
                    .build();
            track.write(pcm, 0, pcm.length);
            track.play();
        } catch (RuntimeException noAudio) {
            // No sound output right now: effects are a nicety, the game goes on.
            track = null;
        }
    }
}
