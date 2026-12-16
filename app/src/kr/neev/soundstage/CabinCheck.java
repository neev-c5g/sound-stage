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
     * Plays kind at seat (nothing while one is playing); returns how long it plays, in ms (0: none). Always at one
     * loudness, whatever the music's volume: the track starts with a short silence, during which the car's volume of
     * the stream playing is set to STEP (VolumeWatch.setVolumeNow); when the sound ends it is put back
     * (unless the knob was turned meanwhile). Where the car's volume cannot be set, it plays at the car's volume.
     */
    static long play(Context c, final int kind, final int seat) {
        if (playing) return 0;
        short[] mono = load(c, kind);
        if (mono == null) return 0;
        playing = true;
        final Context app = c.getApplicationContext();
        final int target = STEP;
        final short[] placed = place(mono, seat);
        final short[] pcm = new short[placed.length + RATE * LEAD_MS / 1000 * 2];
        System.arraycopy(placed, 0, pcm, pcm.length - placed.length, placed.length);
        Thread t = new Thread(new Runnable() {
            public void run() {
                AudioTrack track = null;
                int[] held = null;
                boolean mixed = false;
                try {
                    // (the car's own way to sound over the source playing, as its sound settings' preview does)
                    // (the car's stream before the preview, e.g. CarPlay's 14: the preview plays at that volume group)
                    int before = VolumeWatch.get(app).curStreamNow();
                    mixed = Mixer.start(app);
                    if (mixed) Thread.sleep(100);
                    track = new AudioTrack(AudioManager.STREAM_MUSIC, RATE, AudioFormat.CHANNEL_OUT_STEREO,
                                AudioFormat.ENCODING_PCM_16BIT, pcm.length * 2, AudioTrack.MODE_STATIC);
                    track.write(pcm, 0, pcm.length);
                    track.play();
                    // (the stream the car names now is the one playing this; set while the lead is silent)
                    Thread.sleep(LEAD_MS / 3);
                    held = VolumeWatch.get(app).setVolumeNow(target, mixed && before != Integer.MIN_VALUE ? before : -1);
                    if (held != null)
                        app.getSharedPreferences(PREFS, 0).edit().putString(K_RESTORE, held[0] + "," + held[1] + "," + target).apply();
                    // (another source or a guidance coming in meanwhile: the volume and the channel go back at once)
                    VolumeWatch vw = VolumeWatch.get(app);
                    int s0 = vw.curStreamNow();
                    long end = android.os.SystemClock.uptimeMillis() + Math.max(0, pcm.length / 2 * 1000L / RATE - LEAD_MS / 3) + 150;
                    while (android.os.SystemClock.uptimeMillis() < end) {
                        Thread.sleep(100);
                        int now = vw.curStreamNow();
                        if (s0 != Integer.MIN_VALUE && now != Integer.MIN_VALUE && now != s0) {
                            EqLog.i("cabin check: the car's stream " + s0 + " -> " + now + ": stopping, giving back");
                            break;
                        }
                    }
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
                    if (held != null && VolumeWatch.get(app).restoreVolume(held[0], held[1], target))
                        app.getSharedPreferences(PREFS, 0).edit().remove(K_RESTORE).apply();
                    if (mixed) Mixer.end(app);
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

    /**
     * 1.0.12 (the car, 2026-12-16): the music stream's sound was not heard while CarPlay played (the car's source,
     * stream 14, carries only the phone's sound). The car's own sound settings play their preview over any source,
     * through every speaker with the balance and fader applied: Android's audio focus (transient),
     * MicomAudioManager.preparePreviewAudio() and startAudio(28, PREVIEWAUDIO), the sound on the music stream, then
     * endAudio(28), exitPreviewAudio() and the focus given back. (Not the navigation's effects channel: that one is
     * the front speakers' only.) Its volume is held at STEP on stream 28 while it plays.
     */
    static final class Mixer {
        static final int MICOM_STREAM = 28;
        private static Object mam;
        private static java.lang.reflect.Method mPrepare, mExit, mStart, mEnd;
        private static final AudioManager.OnAudioFocusChangeListener FOCUS = new AudioManager.OnAudioFocusChangeListener() {
            public void onAudioFocusChange(int change) {
                EqLog.i("cabin check: audio focus " + change);
            }
        };

        private static synchronized boolean find(Context c) {
            if (mam != null) return true;
            try {
                Class<?> k = Class.forName("com.hkmc.media.MicomAudioManager");
                mam = k.getConstructor(Context.class).newInstance(c);
                mPrepare = k.getMethod("preparePreviewAudio");
                mExit = k.getMethod("exitPreviewAudio");
                mStart = k.getMethod("startAudio", int.class);
                mEnd = k.getMethod("endAudio", int.class);
                return true;
            } catch (Throwable t) {
                mam = null;
                EqLog.i("cabin check: MicomAudioManager not usable: " + t);
                return false;
            }
        }

        @SuppressWarnings("deprecation")
        static boolean start(Context c) {
            if (!find(c)) return false;
            try {
                int focus = ((AudioManager) c.getSystemService(Context.AUDIO_SERVICE)).requestAudioFocus(FOCUS,
                        AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT);
                // (preparePreviewAudio starts PREVIEWAUDIO itself; a startAudio(28) on top became PREVIEWAUDIOTTS on
                // the car, 1.0.13, 2026-12-16, which mutes the main sound and sends it to the TTS input: not heard)
                mPrepare.invoke(mam);
                EqLog.i("cabin check: focus " + focus + ", preparePreviewAudio");
                return true;
            } catch (Throwable t) {
                EqLog.i("cabin check: preview start failed: " + t);
                return false;
            }
        }

        @SuppressWarnings("deprecation")
        static void end(Context c) {
            if (!find(c)) return;
            try {
                mExit.invoke(mam);
                EqLog.i("cabin check: exitPreviewAudio");
            } catch (Throwable t) {
                EqLog.i("cabin check: preview end failed: " + t);
            }
            ((AudioManager) c.getSystemService(Context.AUDIO_SERVICE)).abandonAudioFocus(FOCUS);
        }
    }
}
