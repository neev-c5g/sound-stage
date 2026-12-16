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
 * see third_party/bigsoundbank/SOURCES.txt. They play once, on the music stream,
 * always at one fixed car volume (1.0.12, see play), put back when they end.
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
    /** The car's volume step it always plays at: the top one (this unit's scale is 0..45, "NewVolumeStep45" in its log). */
    static final int STEP = 45;
    static final String PREFS = "cabin-check", K_RESTORE = "restore";
    /** Silence before the sound, so the car's volume is set before it starts (ms). */
    private static final int LEAD_MS = 250;
    private static final short[][] cache = new short[KINDS][];

    private CabinCheck() {}

    /** Plays kind at seat (nothing while one is playing); returns how long it plays, in ms (0: none). */
    /** After a crash or a kill while playing: the car's volume a cabin check left raised is put back (on start). */
    static void recover(Context c) {
        final Context app = c.getApplicationContext();
        final String r = app.getSharedPreferences(PREFS, 0).getString(K_RESTORE, null);
        if (r == null) return;
        new Thread(new Runnable() {
            public void run() {
                String[] p = r.split(",");
                try {
                    if (VolumeWatch.get(app).restoreVolume(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])))
                        app.getSharedPreferences(PREFS, 0).edit().remove(K_RESTORE).apply();
                } catch (RuntimeException e) {
                    app.getSharedPreferences(PREFS, 0).edit().remove(K_RESTORE).apply();
                }
            }
        }, "neevsoundstage-cabin-recover").start();
    }

    /**
     * 1.0.15 (the user, 2026-12-16): while the page is open the app takes the car's sound as e-ASD's earlier versions did:
     * Android's audio focus (GAIN) makes the car's mode manager switch its source to this app, so the media playing
     * (CarPlay, radio, Bluetooth) stops; then the car's volume of the stream it names is set to STEP. Leaving the page
     * puts the volume back (unless the knob was turned meanwhile) and gives the focus back. Another source or a guidance
     * coming in meanwhile (the focus lost, or the car's stream changing) puts the volume back at once.
     */
    private static final java.util.concurrent.ExecutorService Q = java.util.concurrent.Executors.newSingleThreadExecutor();
    private static Context held_app;
    /** Held: the stream, its volume before, and the car's stream right after taking. */
    private static int[] held;
    private static int heldStream = Integer.MIN_VALUE;
    private static boolean wantHold, focusHeld;
    private static final AudioManager.OnAudioFocusChangeListener FOCUS = new AudioManager.OnAudioFocusChangeListener() {
        public void onAudioFocusChange(final int change) {
            EqLog.i("cabin check: audio focus " + change);
            Q.execute(new Runnable() {
                public void run() {
                    if (change == AudioManager.AUDIOFOCUS_GAIN) {
                        focusHeld = true;
                        if (wantHold && held == null) raise();
                    } else if (change < 0) {
                        focusHeld = change != AudioManager.AUDIOFOCUS_LOSS;
                        putBack("audio focus lost (" + change + ")");
                    }
                }
            });
        }
    };

    /** The page opened (true) or left (false). */
    static void hold(Context c, final boolean on) {
        final Context app = c.getApplicationContext();
        Q.execute(new Runnable() {
            public void run() {
                if (on == wantHold) return;
                wantHold = on;
                held_app = app;
                AudioManager am = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
                if (on) {
                    int r = am.requestAudioFocus(FOCUS, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
                    focusHeld = r == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
                    EqLog.i("cabin check: page open, audio focus " + r);
                    if (!focusHeld) return;
                    // (the mode manager switches the source to this app meanwhile)
                    try {
                        Thread.sleep(400);
                    } catch (InterruptedException ignored) {
                    }
                    raise();
                    Q.execute(WATCH);
                } else {
                    putBack("page left");
                    am.abandonAudioFocus(FOCUS);
                    focusHeld = false;
                    EqLog.i("cabin check: page left, audio focus given back");
                }
            }
        });
    }

    private static void raise() {
        VolumeWatch vw = VolumeWatch.get(held_app);
        held = vw.setVolumeNow(STEP, -1);
        heldStream = vw.curStreamNow();
        if (held != null)
            held_app.getSharedPreferences(PREFS, 0).edit().putString(K_RESTORE, held[0] + "," + held[1] + "," + STEP).apply();
    }

    private static void putBack(String why) {
        if (held == null) return;
        EqLog.i("cabin check: " + why + ": volume back");
        if (VolumeWatch.get(held_app).restoreVolume(held[0], held[1], STEP))
            held_app.getSharedPreferences(PREFS, 0).edit().remove(K_RESTORE).apply();
        held = null;
        heldStream = Integer.MIN_VALUE;
    }

    /** While held: the car's stream changing (another source or a guidance) puts the volume back at once. */
    private static final Runnable WATCH = new Runnable() {
        public void run() {
            if (!wantHold || held == null) return;
            int now = VolumeWatch.get(held_app).curStreamNow();
            if (heldStream != Integer.MIN_VALUE && now != Integer.MIN_VALUE && now != heldStream) {
                putBack("the car's stream " + heldStream + " -> " + now);
                return;
            }
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
                public void run() {
                    Q.execute(WATCH);
                }
            }, 300);
        }
    };

    /**
     * Plays kind at seat (nothing while one is playing); returns how long it plays, in ms (0: none). The page holds
     * the car's sound and its volume (hold); this plays on the music stream.
     */
    static long play(Context c, final int kind, final int seat) {
        if (playing) return 0;
        short[] mono = load(c, kind);
        if (mono == null) return 0;
        playing = true;
        final short[] placed = place(mono, seat);
        final short[] pcm = new short[placed.length + RATE * LEAD_MS / 1000 * 2];
        System.arraycopy(placed, 0, pcm, pcm.length - placed.length, placed.length);
        Thread t = new Thread(new Runnable() {
            public void run() {
                AudioTrack track = null;
                try {
                    track = new AudioTrack(AudioManager.STREAM_MUSIC, RATE, AudioFormat.CHANNEL_OUT_STEREO,
                                AudioFormat.ENCODING_PCM_16BIT, pcm.length * 2, AudioTrack.MODE_STATIC);
                    track.write(pcm, 0, pcm.length);
                    track.play();
                    EqLog.i("cabin check: playing (focus " + focusHeld + ", volume held " + (held != null) + ")");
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
