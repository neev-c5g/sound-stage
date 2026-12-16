package kr.neev.soundstage;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

import java.util.Random;

/**
 * 1.0.12, an easter egg: rude noises at a seat, opened by tapping the app's name five times. Every
 * sound is made here, from numbers (a pop of air, then puffs whose pitch wobbles, through
 * two resonances that open up and close again, with a little breath): no recording, nothing taken from anyone, so there is no file and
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
     * The sound: kind's length, pitch and body, a little different each time. 1.0.12 (third try:
     * the first was a clipped buzz, the second too low): "bbu-wak": a short pop of air first, then
     * puffs (a raised-cosine per cycle, its period and strength wobbling from cycle to cycle) whose
     * pitch rises a little and whose body opens up ("wak", the resonances sweep up) before both fall
     * away; two resonances in the middle of the range, a little breath; no clipping, peaks at -6 dBFS
     * so the EQ and loudness lift still have room.
     */
    static short[] make(int kind, Random rnd) {
        // length s, pitch Hz, fall, cycle jitter, resonances Hz, breath, sputter
        double dur, f0, drop, jit, r1, r2, breath, sputter;
        switch (kind) {
        case LONG:
            dur = 1.4; f0 = 140; drop = 0.35; jit = 0.07; r1 = 430; r2 = 1250; breath = 0.20; sputter = 0.40;
            break;
        case SQUEAKY:
            dur = 0.9; f0 = 330; drop = 0.30; jit = 0.035; r1 = 820; r2 = 2200; breath = 0.10; sputter = 0.20;
            break;
        case RUMBLE:
            dur = 1.1; f0 = 100; drop = 0.20; jit = 0.10; r1 = 320; r2 = 950; breath = 0.30; sputter = 0.30;
            break;
        case TRIPLE:
            dur = 0.9; f0 = 190; drop = 0.25; jit = 0.06; r1 = 560; r2 = 1500; breath = 0.15; sputter = 0;
            break;
        default:
            dur = 0.45; f0 = 175; drop = 0.25; jit = 0.06; r1 = 520; r2 = 1450; breath = 0.15; sputter = 0.05;
            break;
        }
        dur *= 0.9 + 0.2 * rnd.nextDouble();
        f0 *= 0.92 + 0.16 * rnd.nextDouble();
        int n = (int) (dur * RATE);
        double[] src = new double[n];
        double amp = 1, gate = 1;
        for (int i = 0; i < n;) {
            double t = (double) i / RATE, u = t / dur;
            double rise = 0.82 + 0.25 * Math.min(1, u / 0.12); // "bbu" up to "wak"
            double burst = 1, uu = u;
            if (kind == TRIPLE) {
                double a = u * 3, v = a - Math.floor(a);
                burst = v < 0.62 ? 1 : 0;
                uu = v / 0.62;
                rise = 0.82 + 0.25 * Math.min(1, uu / 0.12);
            }
            double f = f0 * rise * (1 - drop * u) * (1 + 0.04 * Math.sin(2 * Math.PI * 6 * t)) * (1 + jit * (rnd.nextDouble() * 2 - 1));
            int period = Math.max(8, (int) (RATE / f));
            double open = period * (0.3 + 0.1 * rnd.nextDouble());
            amp += (0.75 + 0.5 * rnd.nextDouble() - amp) * 0.5;
            if (sputter > 0 && rnd.nextDouble() < sputter * 0.06) gate = 0.25 + 0.3 * rnd.nextDouble();
            else gate += (1 - gate) * 0.3;
            double env = Math.min(1, t / 0.008) * Math.min(1, Math.max(0, dur - t) / 0.07) * (1 - 0.45 * u) * amp * gate * burst;
            for (int k = 0; k < period && i + k < n; k++) {
                double puff = k < open ? 0.5 - 0.5 * Math.cos(2 * Math.PI * k / open) : 0;
                src[i + k] = puff * env;
            }
            i += period;
        }
        // breath that follows the puffs, and the pop of air at the start (and at each of three)
        double nl = 0;
        for (int i = 0; i < n; i++) {
            nl += (rnd.nextDouble() * 2 - 1 - nl) * 0.5;
            double t = (double) i / RATE, since = t;
            if (kind == TRIPLE) since = t % (dur / 3);
            src[i] += breath * nl * src[i] * 1.5 + 0.9 * nl * Math.exp(-since / 0.012) * (since < 0.04 ? 1 : 0);
        }
        double dc = 0;
        for (int i = 0; i < n; i++) {
            dc += (src[i] - dc) * 0.002;
            src[i] -= dc;
        }
        // the body, opening up ("wak") and closing again as it goes
        double[] a = sweep(src, r1, 2.0, dur, kind == TRIPLE), b = sweep(src, r2, 3.0, dur, kind == TRIPLE);
        double[] y = new double[n];
        double lp = 0, peak = 1e-9;
        for (int i = 0; i < n; i++) {
            double x = 0.8 * a[i] + 0.45 * b[i] + 0.1 * src[i];
            lp += (x - lp) * 0.55; // a soft top (about 5 kHz)
            y[i] = lp;
            peak = Math.max(peak, Math.abs(lp));
        }
        int fade = RATE / 400;
        for (int i = 0; i < fade && i < n; i++) y[n - 1 - i] *= (double) i / fade;
        double g = 0.5 * 32767 / peak;
        short[] out = new short[n];
        for (int i = 0; i < n; i++) out[i] = (short) Math.round(y[i] * g);
        return out;
    }

    /** A band-pass (RBJ, 0 dB at the centre) whose centre goes from 0.6 f up to 1.25 f early on, then down to 0.85 f. */
    private static double[] sweep(double[] x, double f, double q, double dur, boolean triple) {
        double[] y = new double[x.length];
        double x1 = 0, x2 = 0, y1 = 0, y2 = 0, b0 = 0, b2 = 0, a1 = 0, a2 = 0;
        for (int i = 0; i < x.length; i++) {
            if (i % 32 == 0) {
                double u = (double) i / RATE / dur;
                if (triple) u = (u * 3 - Math.floor(u * 3)) / 0.62;
                u = Math.min(1, u);
                double m = u < 0.15 ? 0.6 + 0.65 * u / 0.15 : 1.25 - 0.4 * (u - 0.15) / 0.85;
                double w = 2 * Math.PI * f * m / RATE, al = Math.sin(w) / (2 * q), a0 = 1 + al;
                b0 = al / a0;
                b2 = -al / a0;
                a1 = -2 * Math.cos(w) / a0;
                a2 = (1 - al) / a0;
            }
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
