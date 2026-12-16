package kr.neev.soundstage;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

import java.util.Random;

/**
 * 1.0.12, an easter egg: rude noises at a seat, opened by tapping the app's name five times. Every
 * sound is made here, from numbers (soft puffs whose pitch wobbles and falls, through two
 * resonances, with a little breath): no recording, nothing taken from anyone, so there is no file and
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

    /** Plays kind at seat (nothing while one is playing); returns how long it plays, in ms (0: none). */
    static long play(final int kind, final int seat) {
        if (playing) return 0;
        playing = true;
        final short[] pcm = place(make(kind, new Random(System.nanoTime())), seat);
        Thread t = new Thread(new Runnable() {
            public void run() {
                AudioTrack track = null;
                try {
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
        return pcm.length / 2 * 1000L / RATE;
    }

    /**
     * The sound: kind's length, pitch and body, a little different each time. 1.0.12 (second try:
     * the first was a hard-clipped buzz and sounded broken): a train of soft pulses (a raised-cosine
     * puff per cycle, its period and strength wobbling from cycle to cycle, like flapping), through
     * two gentle resonances (the body) with a little breath noise; no clipping, peaks at -6 dBFS so
     * the EQ and loudness lift still have room.
     */
    static short[] make(int kind, Random rnd) {
        // length s, pitch Hz, fall, cycle jitter, resonances Hz, breath, sputter
        double dur, f0, drop, jit, r1, r2, breath, sputter;
        switch (kind) {
        case LONG:
            dur = 1.9; f0 = 78; drop = 0.30; jit = 0.07; r1 = 190; r2 = 560; breath = 0.20; sputter = 0.45;
            break;
        case SQUEAKY:
            dur = 1.0; f0 = 205; drop = 0.35; jit = 0.035; r1 = 420; r2 = 1100; breath = 0.10; sputter = 0.20;
            break;
        case RUMBLE:
            dur = 1.5; f0 = 48; drop = 0.15; jit = 0.10; r1 = 140; r2 = 420; breath = 0.35; sputter = 0.30;
            break;
        case TRIPLE:
            dur = 0.95; f0 = 110; drop = 0.25; jit = 0.06; r1 = 240; r2 = 700; breath = 0.15; sputter = 0;
            break;
        default:
            dur = 0.55; f0 = 95; drop = 0.20; jit = 0.06; r1 = 220; r2 = 650; breath = 0.15; sputter = 0.10;
            break;
        }
        dur *= 0.9 + 0.2 * rnd.nextDouble();
        f0 *= 0.92 + 0.16 * rnd.nextDouble();
        int n = (int) (dur * RATE);
        double[] src = new double[n];
        // the source, one cycle at a time
        double amp = 1, gate = 1;
        for (int i = 0; i < n;) {
            double t = (double) i / RATE, u = t / dur;
            double f = f0 * (1 - drop * u) * (1 + 0.05 * Math.sin(2 * Math.PI * 4.5 * t)) * (1 + jit * (rnd.nextDouble() * 2 - 1));
            int period = Math.max(8, (int) (RATE / f));
            double open = period * (0.45 + 0.1 * rnd.nextDouble());
            amp += (0.75 + 0.5 * rnd.nextDouble() - amp) * 0.5; // shimmer
            if (sputter > 0 && rnd.nextDouble() < sputter * 0.08) gate = 0.2 + 0.3 * rnd.nextDouble();
            else gate += (1 - gate) * 0.25;
            double burst = 1;
            if (kind == TRIPLE) {
                double a = u * 3, v = a - Math.floor(a);
                burst = v < 0.62 ? 1 : 0;
            }
            double env = Math.min(1, t / 0.02) * Math.min(1, Math.max(0, dur - t) / 0.08) * (1 - 0.4 * u) * amp * gate * burst;
            for (int k = 0; k < period && i + k < n; k++) {
                double puff = k < open ? 0.5 - 0.5 * Math.cos(2 * Math.PI * k / open) : 0;
                src[i + k] = puff * env;
            }
            i += period;
        }
        // breath: noise that follows the puffs
        double nl = 0;
        for (int i = 0; i < n; i++) {
            nl += (rnd.nextDouble() * 2 - 1 - nl) * 0.3;
            src[i] += breath * nl * src[i] * 1.5;
        }
        // remove the puffs' average (no thump), then the body: two resonances and a little of the source
        double dc = 0;
        for (int i = 0; i < n; i++) {
            dc += (src[i] - dc) * 0.002;
            src[i] -= dc;
        }
        double[] a = bandpass(src, r1, 2.2), b = bandpass(src, r2, 3.5);
        double[] y = new double[n];
        double lp = 0, peak = 1e-9;
        for (int i = 0; i < n; i++) {
            double x = 0.8 * a[i] + 0.3 * b[i] + 0.15 * src[i];
            lp += (x - lp) * 0.3; // a soft top (about 2.5 kHz)
            y[i] = lp;
            peak = Math.max(peak, Math.abs(lp));
        }
        // short fades at both ends (no click)
        int fade = RATE / 200;
        for (int i = 0; i < fade && i < n; i++) {
            y[i] *= (double) i / fade;
            y[n - 1 - i] *= (double) i / fade;
        }
        double g = 0.5 * 32767 / peak;
        short[] out = new short[n];
        for (int i = 0; i < n; i++) out[i] = (short) Math.round(y[i] * g);
        return out;
    }

    /** A band-pass (RBJ, 0 dB at the centre). */
    private static double[] bandpass(double[] x, double f, double q) {
        double w = 2 * Math.PI * f / RATE, al = Math.sin(w) / (2 * q), a0 = 1 + al;
        double b0 = al / a0, b2 = -al / a0, a1 = -2 * Math.cos(w) / a0, a2 = (1 - al) / a0;
        double[] y = new double[x.length];
        double x1 = 0, x2 = 0, y1 = 0, y2 = 0;
        for (int i = 0; i < x.length; i++) {
            double v = b0 * x[i] + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1;
            x1 = x[i];
            y2 = y1;
            y1 = v;
            y[i] = v;
        }
        return y;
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
