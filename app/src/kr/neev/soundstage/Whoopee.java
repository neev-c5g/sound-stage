package kr.neev.soundstage;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

import java.util.Random;

/**
 * 1.0.12, an easter egg: rude noises at a seat, opened by tapping the app's name five times. Every
 * sound is made here, from numbers (a buzzing pulse whose pitch wobbles and falls, some rumbling
 * noise and a sputtering loudness): no recording, nothing taken from anyone, so there is no file and
 * no licence. It plays once, on the music stream, at the car's volume.
 *
 * The seat: Android has two channels (left, right), so the left seats get the left speakers and the
 * right seats the right. Front or rear is the car's fader (Micom), which this does not touch yet:
 * a rear seat only sounds further away (darker, quieter, a little later).
 */
final class Whoopee {
    static final int SHORT = 0, LONG = 1, SQUEAKY = 2, RUMBLE = 3, TRIPLE = 4, KINDS = 5;
    /** Seats, Korea's left-hand drive: the driver at the left. */
    static final int DRIVER = 0, PASSENGER = 1, REAR_LEFT = 2, REAR_RIGHT = 3;
    private static final int RATE = 44100;
    private static volatile boolean playing;

    private Whoopee() {}

    static void play(final int kind, final int seat) {
        if (playing) return;
        playing = true;
        Thread t = new Thread(new Runnable() {
            public void run() {
                AudioTrack track = null;
                try {
                    short[] pcm = place(make(kind, new Random(System.nanoTime())), seat);
                    track = new AudioTrack(AudioManager.STREAM_MUSIC, RATE, AudioFormat.CHANNEL_OUT_STEREO,
                            AudioFormat.ENCODING_PCM_16BIT, pcm.length * 2, AudioTrack.MODE_STATIC);
                    track.write(pcm, 0, pcm.length);
                    track.play();
                    Thread.sleep(pcm.length / 2 * 1000L / RATE + 150);
                } catch (Exception | LinkageError e) {
                    EqLog.i("whoopee: " + e);
                } finally {
                    if (track != null) {
                        try {
                            track.stop();
                        } catch (IllegalStateException ignored) {
                        }
                        track.release();
                    }
                    playing = false;
                }
            }
        }, "neevsoundstage-whoopee");
        t.start();
    }

    /** The sound: kind's duration, pitch and roughness, a little different each time. */
    static short[] make(int kind, Random rnd) {
        double dur, f0, drop, wobble, noise, sputter;
        switch (kind) {
        case LONG:
            dur = 1.9; f0 = 82; drop = 0.35; wobble = 0.10; noise = 0.25; sputter = 0.55;
            break;
        case SQUEAKY:
            dur = 0.95; f0 = 250; drop = 0.40; wobble = 0.07; noise = 0.12; sputter = 0.25;
            break;
        case RUMBLE:
            dur = 1.4; f0 = 52; drop = 0.20; wobble = 0.14; noise = 0.55; sputter = 0.35;
            break;
        case TRIPLE:
            dur = 0.95; f0 = 118; drop = 0.30; wobble = 0.05; noise = 0.15; sputter = 0;
            break;
        default:
            dur = 0.5; f0 = 98; drop = 0.25; wobble = 0.06; noise = 0.20; sputter = 0.15;
            break;
        }
        dur *= 0.9 + 0.2 * rnd.nextDouble();
        f0 *= 0.92 + 0.16 * rnd.nextDouble();
        int n = (int) (dur * RATE);
        short[] out = new short[n];
        double phase = 0, walk = 0, lp = 0, nlp = 0, gate = 1, gateTarget = 1;
        double flutter = 18 + 14 * rnd.nextDouble();
        int nextGate = 0;
        double peak = 1e-9;
        double[] y = new double[n];
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE, u = t / dur;
            // the pitch: falling as it goes, with a slow wobble and a random drift
            walk += (rnd.nextDouble() - 0.5) * 0.002;
            walk *= 0.9995;
            double f = f0 * (1 - drop * u) * (1 + wobble * Math.sin(2 * Math.PI * 5.3 * t) + walk);
            phase += f / RATE;
            phase -= Math.floor(phase);
            // a flapping buzz: a sharp pulse each cycle
            double buzz = Math.exp(-phase * 9) - 0.11;
            // rumbling noise, darker for lower sounds
            nlp += (rnd.nextDouble() * 2 - 1 - nlp) * 0.08;
            // sputter: now and then the sound nearly stops for a moment
            if (i >= nextGate) {
                gateTarget = rnd.nextDouble() < sputter ? 0.15 + 0.3 * rnd.nextDouble() : 1;
                nextGate = i + (int) (RATE * (0.03 + 0.09 * rnd.nextDouble()));
            }
            gate += (gateTarget - gate) * 0.004;
            // three in a row: three bursts, each a little lower
            double burst = 1;
            if (kind == TRIPLE) {
                double a = u * 3, k = Math.floor(a), v = a - k;
                burst = v < 0.62 ? Math.min(1, v / 0.03) * Math.min(1, (0.62 - v) / 0.05) : 0;
                f *= 1 - 0.12 * k;
            }
            double env = burst * Math.min(1, t / 0.012) * Math.min(1, (dur - t) / 0.06)
                    * (0.75 + 0.25 * Math.sin(2 * Math.PI * flutter * t)) * gate * (1 - 0.35 * u);
            double x = (buzz * (1 - noise) + nlp * 2.2 * noise) * env;
            lp += (x - lp) * 0.16; // soften the top (about 1.3 kHz)
            y[i] = Math.tanh(lp * 2.5);
            peak = Math.max(peak, Math.abs(y[i]));
        }
        double g = 0.7 * 32767 / peak;
        for (int i = 0; i < n; i++) out[i] = (short) Math.round(y[i] * g);
        return out;
    }

    /** Mono to the seat's side, interleaved stereo; a rear seat darker, quieter and 15 ms later. */
    static short[] place(short[] mono, int seat) {
        boolean right = seat == PASSENGER || seat == REAR_RIGHT, rear = seat == REAR_LEFT || seat == REAR_RIGHT;
        // (constant power: the near side full, the far side a fifth, so it is plainly on one side)
        double near = rear ? 0.8 : 1, far = near * 0.2;
        int lag = rear ? RATE * 15 / 1000 : 0, n = mono.length + lag;
        short[] out = new short[n * 2];
        double lp = 0;
        for (int i = 0; i < n; i++) {
            double x = i >= lag ? mono[i - lag] : 0;
            if (rear) {
                lp += (x - lp) * 0.35;
                x = lp;
            }
            out[2 * i] = (short) Math.round(x * (right ? far : near));
            out[2 * i + 1] = (short) Math.round(x * (right ? near : far));
        }
        return out;
    }
}
