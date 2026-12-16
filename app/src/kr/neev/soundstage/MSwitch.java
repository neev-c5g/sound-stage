package kr.neev.soundstage;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * An on/off control drawn like the car's own buttons (1.0.10, was a Material switch): a raised
 * button with a light bar at its right. On: the bar glows in the accent and the button turns a
 * lighter navy with a faint accent edge (choices, such as tabs and presets, are filled with the
 * accent instead; an on/off button is told apart by its bar). With a label (setLabel) the label is on the left; without one only the light
 * bar shows (Settings' rows, whose text is beside it). Tap: on, tap again: off.
 */
final class MSwitch extends View {
    interface Listener {
        void onSwitch(MSwitch s, boolean on);
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private boolean on;
    private String label;
    private Listener listener;

    MSwitch(Context c) {
        super(c);
        setClickable(true);
        pText.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                if (!isEnabled()) return;
                setOn(!on, true);
                if (listener != null) listener.onSwitch(MSwitch.this, on);
            }
        });
    }

    void setListener(Listener l) {
        listener = l;
    }

    /** The button's own text (the EQ page's column); null: only the light bar. */
    void setLabel(String s) {
        label = s;
        setContentDescription(s);
        invalidate();
    }

    boolean isOn() {
        return on;
    }

    /** Sets the state without calling the listener (animate is kept for the callers: the change is instant, like the car's). */
    void setOn(boolean v, boolean animate) {
        if (v == on) return;
        on = v;
        invalidate();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        invalidate();
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        boolean en = isEnabled(), lit = on && en;
        float w = getWidth(), h = getHeight(), rad = 8 * d;
        if (Ui.pleos) {
            drawPleos(c, d, en, w, h);
            return;
        }
        // the button
        r.set(d, d, w - d, h - d);
        p.setStyle(Paint.Style.FILL);
        p.setColor(lit ? (isPressed() ? Ui.TOGGLE_ON_PRESSED : Ui.TOGGLE_ON) : isPressed() || on ? Ui.SURFACE_TOP : Ui.SURFACE_HI);
        c.drawRoundRect(r, rad, rad, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, d));
        p.setColor(lit ? Ui.TOGGLE_EDGE : Ui.BTN_EDGE);
        c.drawRoundRect(r, rad, rad, p);
        // the light bar
        // (lit: white with a glow around it, so the bar itself says "on"; off: a dim grey bar)
        float barW = Math.min(28 * d, w * 0.4f), barH = 5.5f * d;
        float barRight = label != null ? w - 14 * d : (w + barW) / 2f;
        p.setStyle(Paint.Style.FILL);
        if (lit) {
            p.setColor(Ui.PRIMARY);
            for (int k = 3; k >= 1; k--) {
                float g = k * 2.2f * d;
                r.set(barRight - barW - g, (h - barH) / 2f - g, barRight + g, (h + barH) / 2f + g);
                p.setAlpha(46);
                c.drawRoundRect(r, barH / 2 + g, barH / 2 + g, p);
            }
        }
        r.set(barRight - barW, (h - barH) / 2f, barRight, (h + barH) / 2f);
        p.setColor(lit ? Ui.PRIMARY : Ui.ON_SURFACE_VAR);
        p.setAlpha(lit ? 255 : en ? 110 : 60);
        c.drawRoundRect(r, barH / 2, barH / 2, p);
        p.setAlpha(255);
        // the label
        if (label != null) {
            float room = barRight - barW - 30 * d;
            float size = Ui.fitSize(pText, label, Math.min(19 * d * getResources().getConfiguration().fontScale, h * 0.42f), room);
            pText.setTextSize(size);
            pText.setColor(en ? Ui.ON_SURFACE : Ui.ON_SURFACE_VAR);
            pText.setTextAlign(Paint.Align.LEFT);
            c.drawText(label, 16 * d, h / 2f + size * 0.36f, pText);
        }
    }

    /**
     * 1.0.12, the Pleos look: a glass button (with a label) holding the car's own toggle at its
     * right: a rounded track, Pleos blue while on, with a pale rounded-square knob; without a label
     * only the toggle.
     */
    private void drawPleos(Canvas c, float d, boolean en, float w, float h) {
        boolean lit = on && en;
        float tw, th, right;
        p.setStyle(Paint.Style.FILL);
        if (label != null) {
            float rad = h >= 60 * d ? 24 : 14;
            r.set(d, d, w - d, h - d);
            p.setColor(isPressed() ? Ui.SURFACE_TOP : Ui.SURFACE_HI);
            c.drawRoundRect(r, rad, rad, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, d));
            p.setColor(Ui.BTN_EDGE);
            c.drawRoundRect(r, rad, rad, p);
            p.setStyle(Paint.Style.FILL);
            th = Math.min(30 * d, h * 0.5f);
            tw = th * 1.75f;
            right = w - 14 * d;
        } else {
            th = Math.min(h * 0.78f, w / 1.75f);
            tw = th * 1.75f;
            right = (w + tw) / 2f;
        }
        float top = (h - th) / 2f, tr = th * 0.34f;
        r.set(right - tw, top, right, top + th);
        p.setColor(lit ? (isPressed() ? Ui.PRIMARY_PRESSED : Ui.PRIMARY) : android.graphics.Color.rgb(0x6b, 0x6e, 0x7e));
        if (!en) p.setAlpha(110);
        c.drawRoundRect(r, tr, tr, p);
        float in = th * 0.13f, ks = th - 2 * in, kx = on ? right - in - ks : right - tw + in;
        r.set(kx, top + in, kx + ks, top + in + ks);
        p.setColor(android.graphics.Color.rgb(0xe8, 0xeb, 0xf0));
        if (!en) p.setAlpha(150);
        c.drawRoundRect(r, ks * 0.3f, ks * 0.3f, p);
        p.setAlpha(255);
        if (label != null) {
            float room = right - tw - 30 * d;
            float size = Ui.fitSize(pText, label, Math.min(19 * d * getResources().getConfiguration().fontScale, h * 0.42f), room);
            pText.setTextSize(size);
            pText.setColor(en ? Ui.ON_SURFACE : Ui.ON_SURFACE_VAR);
            pText.setTextAlign(Paint.Align.LEFT);
            c.drawText(label, 16 * d, h / 2f + size * 0.36f, pText);
        }
    }
}
