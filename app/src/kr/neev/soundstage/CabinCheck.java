package kr.neev.soundstage;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * 1.0.12, an easter egg ("실내 공기 점검", the toy box tab): a short sound at a seat. The five sounds
 * are recordings released under CC0 (public domain) on BigSoundBank / LaSonotheque, by Joseph SARDIN,
 * DenisChardonnet and charlesdu76 (sounds 0241, 0240, 0111, 1692, 1855; trimmed and levelled here):
 * see third_party/bigsoundbank/SOURCES.txt. They play once, on the music stream, at the car's volume.
 *
 * The seat: Android has two channels (left, right), so the left seats get the left speakers and the
 * right seats the right. Front or rear is the car's fader (Micom), which this does not touch yet:
 * a rear seat only sounds further away (darker, quieter, a little later).
 */
final class CabinCheck {
    static final int KINDS = 5;
    /** The recordings (44.1 kHz, mono, 16 bit, a plain 44-byte WAV header). */
    private static final int[] RAW = {R.raw.cabin_1_ping, R.raw.cabin_2_hello, R.raw.cabin_3_goodbye, R.raw.cabin_4_oink, R.raw.cabin_5_pony};
    /** Seats, Korea's left-hand drive: the driver at the left. */
    static final int DRIVER = 0, PASSENGER = 1, REAR_LEFT = 2, REAR_RIGHT = 3;
    private static final int RATE = 44100;
    private static volatile boolean playing;
    private static final short[][] cache = new short[KINDS][];

    private CabinCheck() {}

    /** Plays kind at seat (nothing while one is playing); returns how long it plays, in ms (0: none). */
    static long play(Context c, final int kind, final int seat) {
        if (playing) return 0;
        short[] mono = load(c, kind);
        if (mono == null) return 0;
        playing = true;
        final short[] pcm = place(mono, seat);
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
                    EqLog.i("cabin check: " + e);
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
        }, "neevsoundstage-cabin");
        t.start();
        return pcm.length / 2 * 1000L / RATE;
    }

    /** The recording's samples (read once). */
    private static synchronized short[] load(Context c, int kind) {
        if (kind < 0 || kind >= KINDS) return null;
        if (cache[kind] != null) return cache[kind];
        try (InputStream in = c.getResources().openRawResource(RAW[kind])) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0;) b.write(buf, 0, n);
            byte[] a = b.toByteArray();
            int n = (a.length - 44) / 2;
            short[] s = new short[Math.max(0, n)];
            for (int i = 0; i < s.length; i++) s[i] = (short) ((a[44 + 2 * i] & 0xff) | (a[45 + 2 * i] << 8));
            return cache[kind] = s;
        } catch (Exception e) {
            EqLog.i("cabin check: " + e);
            return null;
        }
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
