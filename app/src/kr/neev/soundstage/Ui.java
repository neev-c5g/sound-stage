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
    static final int BG = Color.rgb(0x12, 0x16, 0x19);
    static final int RAIL = Color.rgb(0x1b, 0x22, 0x25);
    static final int SURFACE = Color.rgb(0x1b, 0x22, 0x25);
    static final int SURFACE_HI = Color.rgb(0x28, 0x32, 0x36);
    static final int SURFACE_TOP = Color.rgb(0x30, 0x38, 0x3b);
    static final int OUTLINE = Color.rgb(0x3a, 0x47, 0x4f);
    static final int PRIMARY = Color.rgb(0x63, 0xd6, 0xf6);
    static final int PRIMARY_PRESSED = Color.rgb(0x8e, 0xdc, 0xf4);
    static final int ON_PRIMARY = Color.rgb(0x0f, 0x1a, 0x1f);
    /** tonal buttons (- and +, the band card's arrows): the plain raised button colour */
    static final int PRIMARY_CONTAINER = SURFACE_HI;
    static final int ON_PRIMARY_CONTAINER = Color.rgb(0xf1, 0xf5, 0xf8);
    static final int ON_SURFACE = Color.rgb(0xf1, 0xf5, 0xf8);
    static final int ON_SURFACE_VAR = Color.rgb(0x9e, 0xaf, 0xb7);
    // second accent (ccNC's warm seat-heat colour): things that show rather than control: the EQ
    // curve, the listener position, recording in progress
    static final int SECONDARY = Color.rgb(0xff, 0xb1, 0x81);
    static final int SECONDARY_CONTAINER = PRIMARY;
    /** an on/off button that is on: a lighter navy, a faint accent edge (its bar glows in the accent) */
    static final int TOGGLE_ON = Color.rgb(0x2c, 0x45, 0x50);
    static final int TOGGLE_ON_PRESSED = Color.rgb(0x35, 0x52, 0x5f);
    static final int TOGGLE_EDGE = Color.argb(115, 0x63, 0xd6, 0xf6);
    /** a dark warm fill (Auto when the preamp leaves boost to the clip guard) */
    static final int WARN_CONTAINER = Color.rgb(0x4a, 0x33, 0x25);
    static final int ON_SECONDARY_CONTAINER = ON_PRIMARY;
    static final int CURVE = SECONDARY;
    static final int OK = Color.rgb(108, 214, 140);
    static final int WARN = Color.rgb(255, 203, 107);
    static final int ERROR = Color.rgb(255, 138, 128);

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
    static final int BTN_EDGE = Color.argb(28, 255, 255, 255);

    /** A Material-style button (a TextView with a rounded background). */
    static TextView button(Context c, String label, int style, View.OnClickListener l) {
        TextView b = text(c, label, 18, Ui.ON_SURFACE, true);
        float r = dp(c, 6);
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
        float r = dp(c, 6);
        int sw = dp(c, 1);
        t.setTag(secondary ? "secondary" : null);
        t.setBackground(states(outlined(SURFACE_HI, BTN_EDGE, sw, r), round(SURFACE_TOP, r), round(PRIMARY, r), null));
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
                    v.animate().cancel();
                    v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(80).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().cancel();
                    v.animate().scaleX(1f).scaleY(1f).setDuration(130).start();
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
        chip.setTextColor(sel ? ON_PRIMARY : ON_SURFACE);
        // 1.0.10: the same weight chosen or not, so a chip never changes its size (the fill says it)
    }

    /** A card: rounded surface with an optional title. Children go into the returned layout. */
    static LinearLayout card(Context c, String title) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(outlined(SURFACE, OUTLINE, dp(c, 1), dp(c, 8)));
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
        row.setBackground(states(round(Color.TRANSPARENT, dp(c, 10)), round(SURFACE_HI, dp(c, 10)), null, null));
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
            setBackground(round(SURFACE_HI, dp(c, 10)));
            setPadding(dp(c, 2), dp(c, 2), dp(c, 2), dp(c, 2));
            opts = new TextView[labels.length];
            float r = dp(c, 8);
            for (int i = 0; i < labels.length; i++) {
                TextView t = text(c, labels[i], 18, ON_SURFACE, true);
                t.setGravity(Gravity.CENTER);
                if (L.longer()) t.setSingleLine(true);
                t.setPadding(dp(c, 20), 0, dp(c, 20), 0);
                t.setBackground(states(round(Color.TRANSPARENT, r), round(SURFACE_HI, r), round(PRIMARY, r), null));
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

        void select(int i) {
            for (int k = 0; k < opts.length; k++) {
                opts[k].setSelected(k == i);
                opts[k].setTextColor(k == i ? ON_PRIMARY : ON_SURFACE);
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
