/*
 * Copyright (C) 2026 IW2DPO
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package se.lublin.mumla.service;

import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTimestamp;
import android.media.AudioTrack;
import android.util.Log;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * IW2DPO: "local tones" played ONLY on the radio's own loudspeaker when PTT is pressed
 * (nothing is transmitted to the channel).
 *
 * <ul>
 *   <li>READY TO TALK (connected to a server): 1568 Hz, 1046 Hz, 1568 Hz, 1318 Hz,
 *       40 ms each.</li>
 *   <li>NOT READY TO TALK (no server / server unavailable): 300 Hz for 1000 ms.</li>
 *   <li>INCOMING TONE (22-11-2026-4, channel becomes active): 2300 Hz 90 ms, 90 ms pause,
 *       2300 Hz 90 ms.</li>
 * </ul>
 *
 * Tones are synthesized as PCM 16 bit and played with a static {@link AudioTrack} on a
 * background thread, so the PTT key handler never blocks.
 *
 * The optional "onDone" callback runs (on the player thread) when the tone has really
 * finished on the loudspeaker: playback head at the end, then the AudioTrack timestamp
 * (= sample presented at the speaker, includes output latency) at the end, then
 * {@link #TAIL_MS}. MumlaService uses it to keep the mic gate closed while the local beep
 * is playing, so the beep is not picked up by the mic and sent to the channel.
 */
public class LocalTonePlayer {
    private static final String TAG = LocalTonePlayer.class.getName();

    private static final int SAMPLE_RATE = 48000;
    /** Short fade in/out on every tone segment to avoid clicks. */
    private static final int FADE_MS = 3;
    /** Extra wait after the last sample has left the loudspeaker (acoustic decay). */
    private static final int TAIL_MS = 30;
    /** Max wait for the output latency (AudioTrack timestamp) after the playback head end. */
    private static final int OUTPUT_LATENCY_MAX_MS = 250;

    /** READY TO TALK: {frequency Hz, duration ms} */
    private static final int[][] READY_TONES = {
            {1568, 40},
            {1046, 40},
            {1568, 40},
            {1318, 40},
    };
    /** NOT READY TO TALK: {frequency Hz, duration ms} */
    private static final int[][] NOT_READY_TONES = {
            {300, 1000},
    };
    /** IW2DPO 17-11-2026-2: NOT READY tone level = 4 x "Local tones level" (+12 dB;
     * was 2 x in 17-11-2026-1), because the 300 Hz tone sounds too low on the radio
     * loudspeaker. Always capped at full scale (no clipping). */
    private static final double NOT_READY_GAIN = 4.0;
    /** IW2DPO 19-11-2026-1: TX TIMEOUT alert: 4 x (300 Hz 500 ms), 500 ms pause between
     * them (frequency 0 = silence). Same level as NOT READY TO TALK (300 Hz). */
    private static final int[][] TX_TIMEOUT_TONES = {
            {300, 500}, {0, 500},
            {300, 500}, {0, 500},
            {300, 500}, {0, 500},
            {300, 500},
    };
    private static final double READY_GAIN = 1.0;
    /** IW2DPO 22-11-2026-4: INCOMING TONE, played when a channel becomes active
     * (someone starts talking): 2300 Hz 90 ms, 90 ms pause, 2300 Hz 90 ms. */
    private static final int[][] INCOMING_TONES = {
            {2300, 90}, {0, 90}, {2300, 90},
    };

    private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();
    private final Object mLock = new Object();
    private AudioTrack mTrack;
    private int mUsage = AudioAttributes.USAGE_MEDIA;

    /** IW2DPO 18-12-2026-1: output forced for the tones (POC speaker when BT option is off). */
    private volatile AudioDeviceInfo mPreferredDevice;

    /** @param device output to force, null = default Android routing. */
    public void setPreferredDevice(AudioDeviceInfo device) {
        mPreferredDevice = device;
    }

    /**
     * IW2DPO 01-01-2027-1: SPEAKER ROUTE KEEPER (silent looping track).
     *
     * Bluetooth option of Mumlah OFF but BT headset still connected to Android: the media
     * route of Android is the headset, while our tones are forced to the POC speaker. With
     * nothing else playing, every tone made Android switch the output headset -> speaker, and
     * Android mutes the output for some hundred ms during a switch: READY TO TALK (160 ms) was
     * truncated or completely lost. A silent track, with the same attributes and the same
     * forced device as the tones, keeps the speaker route open: no switch when PTT is pressed.
     */
    private AudioTrack mRouteKeeper;
    private int mRouteKeeperUsage;
    private int mRouteKeeperDeviceId;

    /**
     * Starts / stops the speaker route keeper; does nothing if it is already as requested.
     * Uses the usage and the device set by {@link #setHandsetMode} / {@link #setPreferredDevice}.
     */
    public synchronized void setRouteKeeperEnabled(boolean enabled) {
        final AudioDeviceInfo device = mPreferredDevice;
        if (!enabled || device == null
                || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M) {
            stopRouteKeeper();
            return;
        }
        final int usage = mUsage;
        if (mRouteKeeper != null && mRouteKeeperUsage == usage
                && mRouteKeeperDeviceId == device.getId()
                && mRouteKeeper.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
            return;
        }
        stopRouteKeeper();
        AudioTrack track = null;
        try {
            final short[] silence = new short[SAMPLE_RATE]; // 1 s, looped
            track = createTrack(usage, silence.length);
            final boolean ok = track.setPreferredDevice(device);
            track.write(silence, 0, silence.length);
            track.setLoopPoints(0, silence.length, -1);
            track.play();
            mRouteKeeper = track;
            mRouteKeeperUsage = usage;
            mRouteKeeperDeviceId = device.getId();
            Log.i(TAG, "speaker route keeper ON: device type " + device.getType() + " ok=" + ok);
        } catch (Exception e) {
            Log.w(TAG, "speaker route keeper not started", e);
            if (track != null) track.release();
        }
    }

    private void stopRouteKeeper() {
        if (mRouteKeeper == null) return;
        try {
            mRouteKeeper.stop();
        } catch (IllegalStateException ignored) {
        }
        mRouteKeeper.release();
        mRouteKeeper = null;
        Log.i(TAG, "speaker route keeper OFF");
    }

    /** Static mono PCM 16 bit track (API 21 constructor: minSdk 21, Builder needs API 23). */
    private static AudioTrack createTrack(int usage, int samples) {
        return new AudioTrack(
                new AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                samples * 2,
                AudioTrack.MODE_STATIC,
                AudioManager.AUDIO_SESSION_ID_GENERATE);
    }

    /** @param handsetMode true to play on the voice-call stream (earpiece), like RX audio. */
    public void setHandsetMode(boolean handsetMode) {
        mUsage = handsetMode ? AudioAttributes.USAGE_VOICE_COMMUNICATION
                : AudioAttributes.USAGE_MEDIA;
    }

    /** @param volumePercent 1-100, percentage of full scale. */
    public void playReady(int volumePercent, Runnable onDone) {
        play(READY_TONES, volumePercent, READY_GAIN, onDone);
    }

    /** @param volumePercent 1-100, percentage of full scale. */
    public void playNotReady(int volumePercent, Runnable onDone) {
        play(NOT_READY_TONES, volumePercent, NOT_READY_GAIN, onDone);
    }

    /** IW2DPO 19-11-2026-1: TX TIMEOUT alert. @param volumePercent 1-100. */
    public void playTxTimeout(int volumePercent, Runnable onDone) {
        play(TX_TIMEOUT_TONES, volumePercent, NOT_READY_GAIN, onDone);
    }

    /** IW2DPO 22-11-2026-3: INCOMING TONE. @param volumePercent 1-100. */
    public void playIncoming(int volumePercent, Runnable onDone) {
        play(INCOMING_TONES, volumePercent, READY_GAIN, onDone);
    }

    private void play(final int[][] tones, int volumePercent, final double gain,
                      final Runnable onDone) {
        final int volume = Math.max(1, Math.min(100, volumePercent));
        final int usage = mUsage;
        try {
            mExecutor.execute(() -> {
                try {
                    playBlocking(tones, volume, gain, usage);
                } finally {
                    runDone(onDone);
                }
            });
        } catch (Exception e) {
            Log.w(TAG, "Local tone not played", e);
            runDone(onDone);
        }
    }

    private static void runDone(Runnable onDone) {
        if (onDone == null) return;
        try {
            onDone.run();
        } catch (Exception e) {
            Log.w(TAG, "Local tone onDone failed", e);
        }
    }

    /** Synthesizes the tone sequence (exposed for tests). */
    static short[] synthesize(int[][] tones, int volumePercent, double gain) {
        int total = 0;
        for (int[] tone : tones) {
            total += (tone[1] * SAMPLE_RATE) / 1000;
        }
        final short[] pcm = new short[total];
        final double level = Math.min(1.0, (volumePercent / 100.0) * gain); // max full scale
        final double amplitude = Short.MAX_VALUE * level;
        final int fade = Math.max(1, (FADE_MS * SAMPLE_RATE) / 1000);
        int pos = 0;
        for (int[] tone : tones) {
            final int n = (tone[1] * SAMPLE_RATE) / 1000;
            for (int i = 0; i < n; i++) {
                double env = 1.0;
                if (i < fade) env = (double) i / fade;
                else if (i >= n - fade) env = (double) (n - 1 - i) / fade;
                final double s = Math.sin(2.0 * Math.PI * tone[0] * i / SAMPLE_RATE);
                pcm[pos++] = (short) Math.round(s * env * amplitude);
            }
        }
        return pcm;
    }

    private void playBlocking(int[][] tones, int volume, double gain, int usage) {
        final short[] pcm = synthesize(tones, volume, gain);
        AudioTrack track = null;
        try {
            track = createTrack(usage, pcm.length); // same attributes as the route keeper
            final AudioDeviceInfo preferred = mPreferredDevice; // IW2DPO 18-12-2026-1
            if (preferred != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                track.setPreferredDevice(preferred);
            }
            track.write(pcm, 0, pcm.length);
            synchronized (mLock) {
                mTrack = track;
            }
            track.play();
            // Wait until the last sample has been played (playback head at the end),
            // with a safety timeout, then the tail for output latency.
            final long durationMs = (pcm.length * 1000L) / SAMPLE_RATE;
            final long deadline = System.currentTimeMillis() + durationMs + 500;
            while (track.getPlaybackHeadPosition() < pcm.length
                    && System.currentTimeMillis() < deadline) {
                Thread.sleep(5);
            }
            // Wait until the last sample has really been presented at the loudspeaker
            // (output latency). If the device gives no timestamp, wait the max time.
            final AudioTimestamp ts = new AudioTimestamp();
            final long latencyDeadline = System.currentTimeMillis() + OUTPUT_LATENCY_MAX_MS;
            while (System.currentTimeMillis() < latencyDeadline) {
                if (track.getTimestamp(ts) && ts.framePosition >= pcm.length) {
                    break;
                }
                Thread.sleep(5);
            }
            Thread.sleep(TAIL_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            Log.e(TAG, "Failed to play local tone", e);
        } finally {
            synchronized (mLock) {
                if (mTrack == track) mTrack = null;
            }
            if (track != null) {
                try {
                    track.stop();
                } catch (IllegalStateException ignored) {
                }
                track.release();
            }
        }
    }

    /** Stops any tone and frees resources. Call from the service's onDestroy(). */
    public void release() {
        setRouteKeeperEnabled(false); // IW2DPO 01-01-2027-1
        synchronized (mLock) {
            if (mTrack != null) {
                try {
                    mTrack.stop();
                } catch (IllegalStateException ignored) {
                }
            }
        }
        mExecutor.shutdownNow();
    }
}
