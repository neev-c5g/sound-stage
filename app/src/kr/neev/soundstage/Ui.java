package kr.neev.soundstage;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * A small Material-style (dark) look for Android 4.4, which has no Material widgets: colours,
 * rounded shapes and text styles, plus factories for cards, buttons, chips and switch rows.
 */
final class Ui {
    // colours (1.0.10: the ccNC theme's own: navy-black, panels 212B2E/283236/30383B, ink F1F5F8,
    // sky 63D6F6 as the accent; a button that is on or chosen is filled with the sky, like the car's)
    // 1.0.12: not final: the Pleos look (style()) sets other values before the screen is made.
    static int BG, RAIL, SURFACE, SURFACE_HI, SURFACE_TOP, OUTLINE, PRIMARY, PRIMARY_PRESSED, ON_PRIMARY;
    /** tonal buttons (- and +, the band card's arrows): the plain raised button colour */
    static int PRIMARY_CONTAINER, ON_PRIMARY_CONTAINER, ON_SURFACE, ON_SURFACE_VAR;
    // second accent (ccNC's warm seat-heat colour): things that show rather than control: the EQ
    // curve, the listener position, recording in progress
    static int SECONDARY, SECONDARY_CONTAINER;
    /** an on/off button that is on: a lighter navy, a faint accent edge (its bar glows in the accent) */
    static int TOGGLE_ON, TOGGLE_ON_PRESSED, TOGGLE_EDGE;
    /** a dark warm fill (Auto when the preamp leaves boost to the clip guard) */
    static int WARN_CONTAINER, ON_SECONDARY_CONTAINER, CURVE;
    /** 1.0.12: the fill of a chosen choice (tab, preset, Easy|Expert): the sky in ccNC, a brighter glass in Pleos */
    static int CHOSEN, ON_CHOSEN;
    /** 1.0.12: drawn parts that were fixed dark colours: slider thumbs, faint grid lines, the shade of an idle range,
     *  the toggle track when off, its knob, the edge of a glass card, a soft shadow */
    static int THUMB, GRID_FAINT, SHADE, TOGGLE_OFF, KNOB, GLASS_EDGE, SHADOW;
    static final int OK = Color.rgb(108, 214, 140);
    static final int WARN = Color.rgb(255, 203, 107);
    static final int ERROR = Color.rgb(255, 138, 128);

    /**
     * 1.0.12: the look, ccNC or Pleos. The choice is the custom split mod's "ui-style" (its settings
     * app; the same one the ccNC theme and the split screen follow), with the theme's Settings.System
     * "neev_ui_style" as a fallback. It is kept here too, so the screen opens in it at once.
     */
    static boolean pleos;
    /** 1.0.12: the white look (ccNC's day look, Pleos white), from the shared screen mode black / white / auto. */
    static boolean light;
    private static final String STYLE_PREFS = "ui-style";
    private static final android.net.Uri SPLIT_CONFIG = android.net.Uri.parse("content://kr.blackr.customsplit.config");

    static {
        palette(false);
    }

    private static void palette(boolean p) {
        palette(p, false);
    }

    private static void palette(boolean p, boolean white) {
        pleos = p;
        light = white;
        THUMB = Color.rgb(0xf1, 0xf5, 0xf8);
        GRID_FAINT = Color.rgb(0x24, 0x2a, 0x33);
        SHADE = Color.rgb(0x1c, 0x22, 0x2a);
        TOGGLE_OFF = Color.rgb(0x5a, 0x5c, 0x64);
        KNOB = Color.rgb(0xe8, 0xeb, 0xf0);
        GLASS_EDGE = Color.rgb(0x44, 0x45, 0x49);
        SHADOW = Color.argb(110, 0, 0, 0);
        if (light && !p) {
            // ccNC white (its day look): pale grey screen, off-white panels, white buttons, a deep teal accent
            BG = Color.rgb(0xe5, 0xea, 0xed);
            RAIL = Color.rgb(0xf3, 0xf4, 0xf1);
            SURFACE = Color.rgb(0xf3, 0xf4, 0xf1);
            SURFACE_HI = Color.WHITE;
            SURFACE_TOP = Color.rgb(0xd6, 0xdd, 0xe1);
            OUTLINE = Color.rgb(0xcc, 0xd0, 0xd3);
            PRIMARY = Color.rgb(0x17, 0x61, 0x7a);
            PRIMARY_PRESSED = Color.rgb(0x2a, 0x7f, 0x9b);
            ON_PRIMARY = Color.WHITE;
            ON_SURFACE = Color.rgb(0x21, 0x2b, 0x2e);
            ON_SURFACE_VAR = Color.rgb(0x50, 0x61, 0x6d);
            TOGGLE_ON = Color.rgb(0xdc, 0xeb, 0xf1);
            TOGGLE_ON_PRESSED = Color.rgb(0xcf, 0xe2, 0xea);
            TOGGLE_EDGE = Color.argb(115, 0x17, 0x61, 0x7a);
            WARN_CONTAINER = Color.rgb(0xfb, 0xe3, 0xd3);
            BTN_EDGE = Color.argb(26, 0x21, 0x2b, 0x2e);
            CHOSEN = PRIMARY;
            ON_CHOSEN = ON_PRIMARY;
            THUMB = Color.WHITE;
            GRID_FAINT = Color.rgb(0xe2, 0xe6, 0xe9);
            SHADE = Color.rgb(0xec, 0xef, 0xf1);
            KNOB = Color.WHITE;
            SHADOW = Color.argb(50, 0, 0, 0);
            PRIMARY_CONTAINER = SURFACE_HI;
            ON_PRIMARY_CONTAINER = ON_SURFACE;
            SECONDARY = Color.rgb(0xc0, 0x62, 0x2f);
            SECONDARY_CONTAINER = PRIMARY;
            ON_SECONDARY_CONTAINER = ON_PRIMARY;
            CURVE = SECONDARY;
            return;
        }
        if (light) {
            // Pleos white, from a screen capture of Pleos (exact colours): a white screen, neutral light grey
            // panels and buttons, white slider fills on grey bars, near-black ink, Pleos blue for what is chosen
            BG = Color.WHITE;
            RAIL = Color.WHITE;
            SURFACE = Color.rgb(0xf0, 0xf0, 0xf3);
            SURFACE_HI = Color.rgb(0xe4, 0xe4, 0xe8);
            SURFACE_TOP = Color.rgb(0xcf, 0xd0, 0xd2);
            OUTLINE = Color.rgb(0xdf, 0xde, 0xe2);
            PRIMARY = Color.rgb(0x35, 0xa8, 0xed);
            PRIMARY_PRESSED = Color.rgb(0x62, 0xbc, 0xf1);
            ON_PRIMARY = Color.WHITE;
            ON_SURFACE = Color.rgb(0x14, 0x14, 0x14);
            ON_SURFACE_VAR = Color.rgb(0x65, 0x64, 0x68);
            TOGGLE_ON = SURFACE_HI;
            TOGGLE_ON_PRESSED = SURFACE_TOP;
            TOGGLE_EDGE = Color.rgb(0xdf, 0xde, 0xe2);
            WARN_CONTAINER = Color.rgb(0xf6, 0xe2, 0xd4);
            BTN_EDGE = Color.rgb(0xdf, 0xde, 0xe2);
            CHOSEN = Color.rgb(0x35, 0xa8, 0xed);
            ON_CHOSEN = Color.WHITE;
            THUMB = Color.WHITE;
            GRID_FAINT = Color.rgb(0xe6, 0xe6, 0xea);
            SHADE = Color.rgb(0xf6, 0xf6, 0xf8);
            TOGGLE_OFF = Color.rgb(0xcf, 0xd0, 0xd2);
            KNOB = Color.WHITE;
            GLASS_EDGE = Color.rgb(0xe4, 0xe4, 0xe8);
            SHADOW = Color.argb(40, 0, 0, 0);
            PRIMARY_CONTAINER = SURFACE_HI;
            ON_PRIMARY_CONTAINER = ON_SURFACE;
            SECONDARY = Color.rgb(0xd9, 0x69, 0x2f);
            SECONDARY_CONTAINER = PRIMARY;
            ON_SECONDARY_CONTAINER = ON_PRIMARY;
            CURVE = SECONDARY;
            return;
        }
        if (!p) {
            BG = Color.rgb(0x12, 0x16, 0x19);
            RAIL = Color.rgb(0x1b, 0x22, 0x25);
            SURFACE = Color.rgb(0x1b, 0x22, 0x25);
            SURFACE_HI = Color.rgb(0x28, 0x32, 0x36);
            SURFACE_TOP = Color.rgb(0x30, 0x38, 0x3b);
            OUTLINE = Color.rgb(0x3a, 0x47, 0x4f);
            PRIMARY = Color.rgb(0x63, 0xd6, 0xf6);
            PRIMARY_PRESSED = Color.rgb(0x8e, 0xdc, 0xf4);
            ON_PRIMARY = Color.rgb(0x0f, 0x1a, 0x1f);
            ON_SURFACE = Color.rgb(0xf1, 0xf5, 0xf8);
            ON_SURFACE_VAR = Color.rgb(0x9e, 0xaf, 0xb7);
            TOGGLE_ON = Color.rgb(0x2c, 0x45, 0x50);
            TOGGLE_ON_PRESSED = Color.rgb(0x35, 0x52, 0x5f);
            TOGGLE_EDGE = Color.argb(115, 0x63, 0xd6, 0xf6);
            WARN_CONTAINER = Color.rgb(0x4a, 0x33, 0x25);
            BTN_EDGE = Color.argb(28, 255, 255, 255);
            CHOSEN = PRIMARY;
            ON_CHOSEN = ON_PRIMARY;
        } else {
            // Pleos (dark), from a screen capture of Pleos (exact colours, no camera): a neutral near-black
            // screen, dark grey cards with a thin grey edge, grey buttons, white ink; Pleos blue for what is on
            // and chosen (white text on the blue)
            BG = Color.rgb(0x13, 0x14, 0x17);
            RAIL = Color.rgb(0x13, 0x14, 0x17);
            SURFACE = Color.rgb(0x31, 0x32, 0x36);
            SURFACE_HI = Color.rgb(0x44, 0x46, 0x4e);
            SURFACE_TOP = Color.rgb(0x55, 0x57, 0x5f);
            OUTLINE = Color.rgb(0x44, 0x45, 0x49);
            PRIMARY = Color.rgb(0x35, 0xa8, 0xed);
            PRIMARY_PRESSED = Color.rgb(0x62, 0xbc, 0xf1);
            ON_PRIMARY = Color.WHITE;
            ON_SURFACE = Color.rgb(0xf4, 0xf5, 0xf8);
            ON_SURFACE_VAR = Color.rgb(0x9e, 0x9f, 0xa4);
            TOGGLE_ON = Color.rgb(0x44, 0x46, 0x4e);
            TOGGLE_ON_PRESSED = Color.rgb(0x55, 0x57, 0x5f);
            TOGGLE_EDGE = Color.argb(50, 255, 255, 255);
            WARN_CONTAINER = Color.rgb(0x4a, 0x38, 0x2f);
            BTN_EDGE = Color.argb(36, 255, 255, 255);
            CHOSEN = Color.rgb(0x35, 0xa8, 0xed);
            ON_CHOSEN = Color.WHITE;
            TOGGLE_OFF = Color.rgb(0x5a, 0x5c, 0x64);
            KNOB = Color.rgb(0xe8, 0xeb, 0xf0);
            GLASS_EDGE = Color.rgb(0x44, 0x45, 0x49);
        }
        PRIMARY_CONTAINER = SURFACE_HI;
        ON_PRIMARY_CONTAINER = ON_SURFACE;
        SECONDARY = Color.rgb(0xff, 0xb1, 0x81);
        SECONDARY_CONTAINER = PRIMARY;
        ON_SECONDARY_CONTAINER = ON_PRIMARY;
        CURVE = SECONDARY;
    }

    /** Before the screen is made: the look last seen (read again by checkStyle), the mode resolved now. */
    static void style(Context c) {
        android.content.SharedPreferences sp = c.getSharedPreferences(STYLE_PREFS, 0);
        palette(sp.getBoolean("pleos", true), white(c, sp.getString("mode", "black")));
    }

    /** "white", "black" or "auto" (the car's day/night setting: day is white). */
    private static boolean white(Context c, String mode) {
        if ("white".equals(mode)) return true;
        if (!"auto".equals(mode)) return false;
        int night = c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return night == android.content.res.Configuration.UI_MODE_NIGHT_NO;
    }

    /**
     * Reads the shared choice off the screen's thread; when it is not the look on screen, keeps it and runs
     * changed. (A day/night change in auto remakes the screen by itself: uiMode is not in configChanges.)
     */
    static void checkStyle(final Context c, final Runnable changed) {
        final Context app = c.getApplicationContext();
        final boolean shownPleos = pleos, shownLight = light;
        Bg.run(new Runnable() {
            public void run() {
                String[] sm = readStyle(app);
                boolean p = "pleos".equals(sm[0]);
                boolean w = white(c, sm[1]);
                if (p == shownPleos && w == shownLight) return;
                app.getSharedPreferences(STYLE_PREFS, 0).edit().putBoolean("pleos", p).putString("mode", sm[1]).commit();
                Bg.main(changed);
            }
        });
    }

    /**
     * {style, mode}: the custom split mod's "voice_skin" call ("style" ccnc|pleos, "mode" auto|black|white,
     * its own default auto), with the theme's Settings.System "neev_ui_style" as a fallback for the style.
     * Nothing says: ccNC (as the theme does), black (the look before the mode existed).
     */
    private static String[] readStyle(Context c) {
        String style = null, mode = null;
        try {
            android.os.Bundle b = c.getContentResolver().call(SPLIT_CONFIG, "voice_skin", null, null);
            if (b != null) {
                style = b.getString("style");
                mode = b.getString("mode");
            }
        } catch (RuntimeException noSplitMod) {
            // not installed, or an older one
        }
        // 1.0.17: the look is this app's own choice, Pleos unless the user picked ccNC in Settings here. It no
        // longer follows the theme's split widget style (that default is ccNC now, and this app is to open in Pleos).
        // The screen mode (auto / black / white) is still the shared one.
        android.content.SharedPreferences sp = c.getSharedPreferences(STYLE_PREFS, 0);
        style = sp.getString("own-style", "pleos");
        mode = sp.getString("own-mode", mode);
        return new String[] {style, mode == null ? "black" : mode};
    }

    /** The mode kept here: "auto", "black" or "white". */
    static String mode(Context c) {
        return c.getSharedPreferences(STYLE_PREFS, 0).getString("mode", "black");
    }

    /**
     * 1.0.12, from Settings: sets "style" (ccnc|pleos) or "mode" (auto|black|white) for everyone through the
     * split mod's set_ui (1.0.10+ lets this app); without it, keeps it for this app alone. Then runs done.
     */
    static void setShared(Context c, final String key, final String value, final Runnable done) {
        final Context app = c.getApplicationContext();
        Bg.run(new Runnable() {
            public void run() {
                boolean shared = false;
                // the style is kept for this app alone (1.0.17); only the screen mode is shared
                if (!"style".equals(key)) {
                    try {
                        android.os.Bundle e = new android.os.Bundle();
                        e.putString(key, value);
                        app.getContentResolver().call(SPLIT_CONFIG, "set_ui", null, e);
                        shared = true;
                    } catch (RuntimeException notAllowedOrAbsent) {
                        shared = false;
                    }
                }
                android.content.SharedPreferences.Editor ed = app.getSharedPreferences(STYLE_PREFS, 0).edit();
                if (shared) ed.remove("own-" + key);
                else ed.putString("own-" + key, value);
                if ("style".equals(key)) ed.putBoolean("pleos", "pleos".equals(value));
                else ed.putString("mode", value);
                ed.commit();
                Bg.main(done);
            }
        });
    }

    /** Corner radius of a window, panel or large button: 24 px in Pleos, else ccncDp. */
    static float panelR(Context c, float ccncDp) {
        return pleos ? 24 : dp(c, ccncDp);
    }

    /** Corner radius of a small element (chips, buttons, rows): 14 px in Pleos, else ccncDp. */
    static float smallR(Context c, float ccncDp) {
        return pleos ? 14 : dp(c, ccncDp);
    }

    /** A card's background: flat in ccNC, frosted glass in Pleos (lighter at the top left, a faint light edge). */
    static Drawable panel(Context c, int ccncColor, float ccncDp) {
        if (!pleos) return round(ccncColor, dp(c, ccncDp));
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                light ? new int[] {Color.rgb(0xf2, 0xf2, 0xf5), Color.rgb(0xee, 0xee, 0xf1)}
                        : new int[] {Color.rgb(0x33, 0x34, 0x38), Color.rgb(0x2f, 0x30, 0x34)});
        g.setCornerRadius(24);
        g.setStroke(Math.max(1, dp(c, 1)), GLASS_EDGE);
        return g;
    }

    /** The screen's background: flat in ccNC, the near-black in Pleos dark, white in Pleos white. */
    static Drawable screen() {
        if (!pleos) return new android.graphics.drawable.ColorDrawable(BG);
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                light ? new int[] {Color.WHITE, Color.WHITE, Color.WHITE}
                        : new int[] {Color.rgb(0x13, 0x14, 0x17), Color.rgb(0x13, 0x14, 0x17), Color.rgb(0x13, 0x14, 0x17)});
    }

    private Ui() {}

    static float density(Context c) {
        return c.getResources().getDisplayMetrics().density;
    }

    static int dp(Context c, float v) {
        return (int) (v * density(c) + 0.5f);
    }

    static GradientDrawable round(int color, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        return g;
    }

    static GradientDrawable outlined(int fill, int stroke, int strokePx, float radiusPx) {
        GradientDrawable g = round(fill, radiusPx);
        g.setStroke(strokePx, stroke);
        return g;
    }

    /** normal / pressed / selected (or checked) / disabled backgrounds */
    static Drawable states(Drawable normal, Drawable pressed, Drawable selected, Drawable disabled) {
        StateListDrawable s = new StateListDrawable();
        if (disabled != null) s.addState(new int[] {-android.R.attr.state_enabled}, disabled);
        s.addState(new int[] {android.R.attr.state_pressed}, pressed);
        if (selected != null) s.addState(new int[] {android.R.attr.state_selected}, selected);
        s.addState(new int[] {}, normal);
        return s;
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new FitText(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    /**
     * 0.8.4: for the texts a view draws itself (a translation may be longer than the English): the largest
     * size up to sizePx at which the text fits the room, not under 0.6 of sizePx. p keeps its own size.
     */
    static float fitSize(Paint p, String text, float sizePx, float roomPx) {
        float was = p.getTextSize(), size = sizePx, min = 0.6f * sizePx;
        p.setTextSize(size);
        float w = p.measureText(text);
        while (w > roomPx && size > min) {
            size = Math.max(min, size * Math.min(0.995f, roomPx / w));
            p.setTextSize(size);
            w = p.measureText(text);
        }
        p.setTextSize(was);
        return size;
    }

    static final int FILLED = 0, TONAL = 1, OUTLINED = 2, TEXT = 3;
    /** the faint edge of a raised button */
    static int BTN_EDGE;

    /** A Material-style button (a TextView with a rounded background). */
    static TextView button(Context c, String label, int style, View.OnClickListener l) {
        TextView b = text(c, label, 18, Ui.ON_SURFACE, true);
        float r = smallR(c, 6);
        int sw = dp(c, 1.5f);
        Drawable n, p, d;
        switch (style) {
        case FILLED:
            n = round(PRIMARY, r);
            p = round(PRIMARY_PRESSED, r);
            d = round(SURFACE_TOP, r);
            b.setTextColor(ON_PRIMARY);
            break;
        case TONAL:
            n = outlined(SURFACE_HI, BTN_EDGE, Math.max(1, dp(c, 1)), r);
            p = round(SURFACE_TOP, r);
            d = round(SURFACE_HI, r);
            b.setTextColor(ON_PRIMARY_CONTAINER);
            break;
        case OUTLINED:
            n = outlined(Color.TRANSPARENT, OUTLINE, sw, r);
            p = outlined(SURFACE_HI, OUTLINE, sw, r);
            d = outlined(Color.TRANSPARENT, SURFACE_HI, sw, r);
            b.setTextColor(PRIMARY);
            break;
        default:
            n = round(Color.TRANSPARENT, r);
            p = round(SURFACE_HI, r);
            d = round(Color.TRANSPARENT, r);
            b.setTextColor(PRIMARY);
            break;
        }
        b.setBackground(states(n, p, null, d));
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 20), 0, dp(c, 20), 0);
        if (L.longer()) b.setSingleLine(true); // (then it gets smaller instead of wrapping; before the height, which it would drop)
        b.setMinHeight(dp(c, 46));
        b.setClickable(true);
        b.setOnTouchListener(pressFeedback());
        b.setOnClickListener(l);
        return b;
    }

    /** A filter-chip: outlined, or filled with the tonal colour when selected (setSelected). */
    static TextView chip(Context c, String label, View.OnClickListener l) {
        return chip(c, label, l, false);
    }

    /** secondary = selected in the second accent (used for the User presets). */
    static TextView chip(Context c, String label, View.OnClickListener l, boolean secondary) {
        TextView t = text(c, label, 17, ON_SURFACE, false);
        float r = smallR(c, 6);
        int sw = dp(c, 1);
        t.setTag(secondary ? "secondary" : null);
        t.setBackground(states(outlined(SURFACE_HI, BTN_EDGE, sw, r), outlined(SURFACE_TOP, BTN_EDGE, sw, r), outlined(CHOSEN, BTN_EDGE, sw, r), null));
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 16), 0, dp(c, 16), 0);
        if (L.longer()) t.setSingleLine(true);
        t.setMinHeight(dp(c, 42));
        t.setClickable(true);
        t.setOnTouchListener(pressFeedback());
        t.setOnClickListener(l);
        return t;
    }

    /** A short press response; no animation runs while the user is driving. */
    private static View.OnTouchListener pressFeedback() {
        return new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    // 1.0.12: no shrink on press any more: a button keeps its size, only its colour changes
                    v.animate().cancel();
                    v.setScaleX(1f);
                    v.setScaleY(1f);
                    break;
                default:
                    break;
                }
                return false;
            }
        };
    }

    static void chipSelected(TextView chip, boolean sel) {
        chip.setSelected(sel);
        boolean secondary = "secondary".equals(chip.getTag());
        chip.setTextColor(sel ? ON_CHOSEN : ON_SURFACE);
        // 1.0.10: the same weight chosen or not, so a chip never changes its size (the fill says it)
    }

    /** A card: rounded surface with an optional title. Children go into the returned layout. */
    static LinearLayout card(Context c, String title) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(pleos ? panel(c, SURFACE, 8) : outlined(SURFACE, OUTLINE, dp(c, 1), dp(c, 8)));
        l.setPadding(dp(c, 18), dp(c, 14), dp(c, 18), dp(c, 12));
        if (title != null) {
            TextView t = text(c, title, 19, ON_SURFACE, true);
            t.setPadding(0, 0, 0, dp(c, 8));
            l.addView(t);
        }
        return l;
    }

    /** Title + subtitle on the left, an MSwitch on the right; tapping the row toggles. */
    static LinearLayout switchRow(Context c, String title, String sub, MSwitch sw) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(c, 62));
        row.setPadding(0, dp(c, 4), 0, dp(c, 4));
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = text(c, title, 18, ON_SURFACE, false);
        texts.addView(t);
        if (sub != null) {
            TextView s = text(c, sub, 15, ON_SURFACE_VAR, false);
            s.setPadding(0, dp(c, 4), dp(c, 12), 0);
            texts.addView(s);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(sw, new LinearLayout.LayoutParams(dp(c, 84), dp(c, 44)));
        row.setBackground(states(round(Color.TRANSPARENT, smallR(c, 10)), round(SURFACE_HI, smallR(c, 10)), null, null));
        row.setClickable(true);
        final MSwitch fsw = sw;
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                fsw.performClick();
            }
        });
        return row;
    }

    /** Title + subtitle on the left, a button on the right. */
    static LinearLayout actionRow(Context c, String title, String sub, View button) {
        LinearLayout row = new FitRow(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(c, 56));
        // room between rows whose text wraps to several lines
        row.setPadding(0, dp(c, 6), 0, dp(c, 6));
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(c, title, 18, ON_SURFACE, false));
        if (sub != null) {
            TextView s = text(c, sub, 15, ON_SURFACE_VAR, false);
            s.setPadding(0, dp(c, 4), dp(c, 12), 0);
            texts.addView(s);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(button, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(c, 46)));
        return row;
    }

    /** Options in one outlined pill, the chosen one filled with the tonal colour (the EQ page's Easy | Expert). */
    static final class Seg extends LinearLayout {
        interface Listener {
            void onPick(int i);
        }

        private final TextView[] opts;

        Seg(Context c, String[] labels, final Listener l) {
            super(c);
            setOrientation(HORIZONTAL);
            // (Pleos: a glass pill whose chosen part is a brighter glass, like the car's own segments)
            setBackground(pleos ? outlined(SURFACE_HI, BTN_EDGE, Math.max(1, dp(c, 1)), smallR(c, 10)) : round(SURFACE_HI, dp(c, 10)));
            setPadding(dp(c, 2), dp(c, 2), dp(c, 2), dp(c, 2));
            opts = new TextView[labels.length];
            float r = pleos ? 12 : dp(c, 8);
            for (int i = 0; i < labels.length; i++) {
                TextView t = text(c, labels[i], 18, ON_SURFACE, true);
                t.setGravity(Gravity.CENTER);
                if (L.longer()) t.setSingleLine(true);
                t.setPadding(dp(c, 20), 0, dp(c, 20), 0);
                t.setBackground(states(round(Color.TRANSPARENT, r), round(SURFACE_TOP, r), round(CHOSEN, r), null));
                t.setClickable(true);
                final int k = i;
                t.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        l.onPick(k);
                    }
                });
                opts[i] = t;
                addView(t, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT));
            }
        }

        /** The options share the whole width evenly (a Seg laid out wider than its labels). */
        Seg fill() {
            for (TextView t : opts) {
                t.setPadding(0, 0, 0, 0);
                t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            }
            return this;
        }

        void select(int i) {
            for (int k = 0; k < opts.length; k++) {
                opts[k].setSelected(k == i);
                opts[k].setTextColor(k == i ? ON_CHOSEN : ON_SURFACE);
            }
        }
    }

    /** A small arrow pointing down, drawn (the car's font may not have the character): Settings' language button. */
    static final class DownIcon extends android.graphics.drawable.Drawable {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path h = new android.graphics.Path();

        DownIcon(int color) {
            p.setColor(color);
            p.setStyle(android.graphics.Paint.Style.FILL);
        }

        @Override
        public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            float w = b.width(), cx = b.exactCenterX(), cy = b.exactCenterY();
            h.reset();
            h.moveTo(cx - w * 0.5f, cy - w * 0.3f);
            h.lineTo(cx + w * 0.5f, cy - w * 0.3f);
            h.lineTo(cx, cy + w * 0.3f);
            h.close();
            c.drawPath(h, p);
        }

        @Override
        public void setAlpha(int a) {
            p.setAlpha(a);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter f) {
            p.setColorFilter(f);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    /** A trash can, drawn (no image files): the Expert page's Delete band. */
    /** 1.0.10: Undo as an icon: an arrow that turns back (drawn: the car's font may not have the character). */
    static final class UndoIcon extends android.graphics.drawable.Drawable {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path h = new android.graphics.Path();

        UndoIcon(int color, float strokePx) {
            p.setColor(color);
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeWidth(strokePx);
            p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            p.setStrokeJoin(android.graphics.Paint.Join.ROUND);
        }

        @Override
        public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            float s = b.height() / 24f, x = b.left, y = b.top;
            // (the same shape as the simulator's: a head at the left, the line going right and back down)
            h.reset();
            h.moveTo(x + 9 * s, y + 14 * s);
            h.lineTo(x + 4 * s, y + 9 * s);
            h.lineTo(x + 9 * s, y + 4 * s);
            c.drawPath(h, p);
            h.reset();
            h.moveTo(x + 4 * s, y + 9 * s);
            h.lineTo(x + 14.5f * s, y + 9 * s);
            h.arcTo(new android.graphics.RectF(x + 9 * s, y + 9 * s, x + 20 * s, y + 20 * s), -90, 180);
            h.lineTo(x + 11 * s, y + 20 * s);
            c.drawPath(h, p);
        }

        @Override
        public void setAlpha(int a) {
            p.setAlpha(a);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter f) {
            p.setColorFilter(f);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    /** 1.0.12: a toy box, drawn: an open box with its lid tipped back and a ball and a star peeking out (the easter egg's button). */
    static final class ToyBoxIcon extends android.graphics.drawable.Drawable {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Path h = new android.graphics.Path();

        void setColor(int color) {
            p.setColor(color);
            invalidateSelf();
        }

        ToyBoxIcon(int color, float strokePx) {
            p.setColor(color);
            p.setStrokeWidth(strokePx);
            p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            p.setStrokeJoin(android.graphics.Paint.Join.ROUND);
        }

        @Override
        public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            float s = b.height() / 24f, x = b.left, y = b.top;
            p.setStyle(android.graphics.Paint.Style.STROKE);
            // the box, and a band across it
            c.drawRoundRect(new android.graphics.RectF(x + 3 * s, y + 12 * s, x + 21 * s, y + 21.5f * s), 1.5f * s, 1.5f * s, p);
            c.drawLine(x + 3 * s, y + 15.5f * s, x + 21 * s, y + 15.5f * s, p);
            // the lid, tipped back from the box's right edge
            h.reset();
            h.moveTo(x + 21 * s, y + 12 * s);
            h.lineTo(x + 15 * s, y + 4.5f * s);
            h.lineTo(x + 12.5f * s, y + 6.5f * s);
            h.lineTo(x + 17.5f * s, y + 12 * s);
            c.drawPath(h, p);
            // a ball and a star
            p.setStyle(android.graphics.Paint.Style.FILL);
            c.drawCircle(x + 7.5f * s, y + 9.5f * s, 2.6f * s, p);
            h.reset();
            float cx = x + 12.2f * s, cy = y + 9.6f * s, ro = 2.6f * s, ri = 1.1f * s;
            for (int k = 0; k < 10; k++) {
                double a = -Math.PI / 2 + k * Math.PI / 5;
                float r = k % 2 == 0 ? ro : ri;
                float px = cx + (float) Math.cos(a) * r, py = cy + (float) Math.sin(a) * r;
                if (k == 0) h.moveTo(px, py);
                else h.lineTo(px, py);
            }
            h.close();
            c.drawPath(h, p);
        }

        @Override
        public void setAlpha(int a) {
            p.setAlpha(a);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter f) {
            p.setColorFilter(f);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    static final class TrashIcon extends android.graphics.drawable.Drawable {
        private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        TrashIcon(int color, float strokePx) {
            p.setColor(color);
            p.setStyle(android.graphics.Paint.Style.STROKE);
            p.setStrokeWidth(strokePx);
            p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            p.setStrokeJoin(android.graphics.Paint.Join.ROUND);
        }

        @Override
        public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            float s = b.height(), cx = b.exactCenterX(), cy = b.exactCenterY();
            c.drawLine(cx - s * 0.42f, cy - s * 0.30f, cx + s * 0.42f, cy - s * 0.30f, p);
            android.graphics.Path h = new android.graphics.Path();
            h.moveTo(cx - s * 0.14f, cy - s * 0.30f);
            h.lineTo(cx - s * 0.14f, cy - s * 0.46f);
            h.lineTo(cx + s * 0.14f, cy - s * 0.46f);
            h.lineTo(cx + s * 0.14f, cy - s * 0.30f);
            c.drawPath(h, p);
            android.graphics.Path body = new android.graphics.Path();
            body.moveTo(cx - s * 0.32f, cy - s * 0.22f);
            body.lineTo(cx - s * 0.26f, cy + s * 0.46f);
            body.lineTo(cx + s * 0.26f, cy + s * 0.46f);
            body.lineTo(cx + s * 0.32f, cy - s * 0.22f);
            c.drawPath(body, p);
            c.drawLine(cx - s * 0.1f, cy - s * 0.1f, cx - s * 0.1f, cy + s * 0.32f, p);
            c.drawLine(cx + s * 0.1f, cy - s * 0.1f, cx + s * 0.1f, cy + s * 0.32f, p);
        }

        @Override
        public void setAlpha(int a) {
            p.setAlpha(a);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter f) {
            p.setColorFilter(f);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(OUTLINE);
        v.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 1))));
        return v;
    }
}
