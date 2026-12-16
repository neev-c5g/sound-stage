package kr.neev.soundstage;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

/**
 * 1.0.12, the easter egg's page: the cabin seen from above with the front to the left (as the car's
 * own seat pictures show it), so the passenger's side is at the top and the driver, behind the wheel,
 * at the bottom. Two front seats with the console between them, the rear bench in two places, a
 * speaker in each door. A tap on a seat (or anywhere in its quarter) plays the chosen sound there;
 * while it plays, chevrons flow from that door's wall toward the seat. 1.0.12 later: only the seats,
 * cropped close (no dashboard, no boot), large and centred; the speakers at the front of each door.
 * Drawn in units of the box CX0..CX1 x 0..BH scaled to the view.
 */
final class SeatMap extends View {
    interface Listener {
        void onSeat(int seat);
    }

    // drawn upright (front at the top, the driver at the left): the box W0..W1 across, CX0..CX1 down
    private static final float W0 = 40, W1 = 520, CX0 = 176, CX1 = 794, BW = W1 - W0, BH = CX1 - CX0;
    // the cabin's inside walls
    private static final float T = 60, B = 500;
    // the line between the sides (y) and between front and rear (x)
    private static final float MID = (T + B) / 2f, SPLIT = 485;
    // seats: front row and rear bench (x from, to), the sides' places (y from, to)
    private static final float FX0 = 190, FX1 = 430, RX0 = 540, RX1 = 780; // (the rear places the same size as the front seats)
    private static final float TOP0 = 100, TOP1 = 246, BOT0 = 314, BOT1 = 460;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();
    private final String[] names;
    private Listener listener;
    private int lit = -1, pressed = -1;
    private float scale = 1, ox, oy;
    private final Runnable unlight = new Runnable() {
        public void run() {
            lit = -1;
            invalidate();
        }
    };

    /** names: driver, passenger, rear left, rear right. */
    SeatMap(Context c, String[] names) {
        super(c);
        this.names = names;
        pText.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        pText.setTextAlign(Paint.Align.CENTER);
        setClickable(true);
    }

    void setListener(Listener l) {
        listener = l;
    }

    /** Lights a seat for ms (the sound's length). */
    void light(int seat, long ms) {
        removeCallbacks(unlight);
        lit = seat;
        invalidate();
        postDelayed(unlight, ms);
    }

    private void fit() {
        scale = Math.min(getWidth() / BW, getHeight() / BH) * 0.98f;
        ox = (getWidth() - BW * scale) / 2f;
        oy = (getHeight() - BH * scale) / 2f;
    }

    /** Seat k is on the driver's side (the bottom: the left of the car, in Korea). */
    private static boolean driverSide(int k) {
        return k == CabinCheck.DRIVER || k == CabinCheck.REAR_LEFT;
    }

    private static boolean rear(int k) {
        return k >= CabinCheck.REAR_LEFT;
    }

    /** The seat whose quarter is at (x, y), or -1. */
    private int seatAt(float x, float y) {
        fit();
        float ux = (y - oy) / scale + CX0, uy = W1 - (x - ox) / scale;
        if (ux < CX0 || ux > CX1) return -1;
        boolean bottom = uy > MID, back = ux > SPLIT;
        return back ? (bottom ? CabinCheck.REAR_LEFT : CabinCheck.REAR_RIGHT) : (bottom ? CabinCheck.DRIVER : CabinCheck.PASSENGER);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int at = seatAt(e.getX(), e.getY());
        switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
            pressed = at;
            invalidate();
            return at >= 0;
        case MotionEvent.ACTION_UP:
            if (pressed >= 0 && pressed == at && listener != null) listener.onSeat(at);
            pressed = -1;
            invalidate();
            return true;
        case MotionEvent.ACTION_CANCEL:
            pressed = -1;
            invalidate();
            return true;
        default:
            return true;
        }
    }

    private void fill(int color, int alpha) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        p.setAlpha(alpha);
    }

    private void stroke(int color, int alpha, float w) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setColor(color);
        p.setAlpha(alpha);
    }

    /** A rounded box, filled and edged. */
    private void box(Canvas c, float l, float t, float rr, float b, float rad, int fillColor, int edge) {
        r.set(l, t, rr, b);
        fill(fillColor, 255);
        c.drawRoundRect(r, rad, rad, p);
        stroke(edge, 255, 3.5f); // (the same on or off: only the colour changes)
        c.drawRoundRect(r, rad, rad, p);
    }

    /**
     * The parts of one seat from above, after the car's own top-down seat picture, facing the front (fx 0 is
     * the front edge, fy 0..1 across): {fx0, fx1, fy0, fy1, radius, kind}; kind 0 = shell (edged in the accent
     * while it plays), 1 = bolster (a lighter pad), 2 = seam panel, 3 = headrest.
     */
    static final float[][] PARTS = {
            {0.00f, 0.56f, 0.08f, 0.92f, 44, 0}, // cushion, its front well rounded
            {0.05f, 0.50f, 0.12f, 0.27f, 16, 1}, // its side bolsters
            {0.05f, 0.50f, 0.73f, 0.88f, 16, 1},
            {0.06f, 0.50f, 0.27f, 0.73f, 18, 2}, // its middle insert
            {0.47f, 1.00f, 0.00f, 1.00f, 38, 0}, // backrest with the headrest built in (as in the car)
            {0.53f, 0.95f, 0.10f, 0.90f, 30, 1}, // its padded face
            {0.60f, 0.90f, 0.30f, 0.70f, 16, 2}, // its middle seam
    };

    /** The rear bench, one piece across both places and the middle (fy 0..1 across TOP0..BOT1). */
    static final float[][] BENCH = {
            {0.00f, 0.56f, 0.02f, 0.98f, 36, 0}, // cushion
            {0.06f, 0.50f, 0.08f, 0.36f, 16, 2}, // the three places' inserts
            {0.06f, 0.50f, 0.43f, 0.57f, 12, 2},
            {0.06f, 0.50f, 0.64f, 0.92f, 16, 2},
            {0.48f, 1.00f, 0.00f, 1.00f, 34, 0}, // backrest
            {0.54f, 0.93f, 0.05f, 0.39f, 24, 1}, // its padded faces (60:40 with the middle)
            {0.54f, 0.93f, 0.42f, 0.58f, 14, 1},
            {0.54f, 0.93f, 0.61f, 0.95f, 24, 1},
    };

    /** One seat from above, facing left, in the box x0..x1, y0..y1 (the rear places drawn like the front seats). */
    private void seat(Canvas c, float x0, float x1, float y0, float y1, boolean on, boolean bench) {
        float w = x1 - x0, h = y1 - y0;
        int edge = on ? Ui.PRIMARY : Ui.OUTLINE;
        for (float[] q : bench ? BENCH : PARTS) {
            float l = x0 + q[0] * w, rr = x0 + q[1] * w, t = y0 + q[2] * h, b = y0 + q[3] * h;
            int kind = (int) q[5];
            if (kind == 0 || kind == 3) {
                box(c, l, t, rr, b, q[4], kind == 0 ? Ui.SURFACE_HI : Ui.SURFACE_TOP, edge);
            } else if (kind == 1) {
                r.set(l, t, rr, b);
                fill(Ui.SURFACE_TOP, 255);
                c.drawRoundRect(r, q[4], q[4], p);
                stroke(Ui.ON_SURFACE_VAR, 50, 2f);
                c.drawRoundRect(r, q[4], q[4], p);
            } else {
                r.set(l, t, rr, b);
                stroke(Ui.ON_SURFACE_VAR, 60, 2f);
                c.drawRoundRect(r, q[4], q[4], p);
            }
        }
    }

    /** The speaker in the wall beside seat k; while it plays, chevrons flowing from it toward the seat. */
    private void speaker(Canvas c, int k, boolean playing, long now) {
        boolean bottom = driverSide(k);
        // at the front of the door, a little behind its front edge
        float x = rear(k) ? RX0 + 60 : FX0 + 60, wall = bottom ? B : T;
        r.set(x - 34, wall - 9, x + 34, wall + 9);
        fill(playing ? Ui.PRIMARY : Ui.SURFACE_TOP, 255);
        c.drawRoundRect(r, 9, 9, p);
        fill(playing ? Ui.ON_PRIMARY : Ui.ON_SURFACE_VAR, playing ? 200 : 140);
        for (int i = -2; i <= 2; i++) c.drawCircle(x + i * 12, wall, 3, p);
        if (!playing) return;
        // three chevrons, pointing into the cabin, each fading in at the wall and out at the seat
        float dir = bottom ? -1 : 1, phase = (now % 700) / 700f;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        for (int i = 0; i < 3; i++) {
            float t = (i + phase) / 3f, y = wall + dir * (20 + t * 50);
            int a = (int) (255 * Math.sin(Math.PI * t));
            stroke(Ui.PRIMARY, a, 8f);
            path.reset();
            path.moveTo(x - 26, y - dir * 12);
            path.lineTo(x, y + dir * 6);
            path.lineTo(x + 26, y - dir * 12);
            c.drawPath(path, p);
        }
        p.setStrokeCap(Paint.Cap.BUTT);
    }

    @Override
    protected void onDraw(Canvas c) {
        fit();
        c.save();
        c.translate(ox, oy);
        c.scale(scale, scale);
        c.translate(W1, 0);
        c.rotate(90);
        c.translate(-CX0, 0);
        // cropped just before the front seats and just after the rear ones: the side walls run off the top and bottom
        c.clipRect(CX0, W0, CX1, W1);
        int on = pressed >= 0 ? pressed : lit;
        // the cabin floor, a shade darker than the card, with a thin edge
        r.set(CX0 - 80, T, CX1 + 80, B);
        fill(Ui.BG, 255);
        c.drawRoundRect(r, 40, 40, p);
        stroke(Ui.ON_SURFACE_VAR, 110, 3f);
        c.drawRoundRect(r, 40, 40, p);
        // the console between the front seats
        box(c, FX0 + 10, MID - 28, FX1 + 10, MID + 28, 18, Ui.SURFACE, Ui.OUTLINE);
        stroke(Ui.OUTLINE, 255, 2f);
        c.drawCircle(FX0 + 48, MID - 2, 14, p);
        c.drawCircle(FX0 + 88, MID - 2, 14, p);
        // the seats, after the car's own top view: the two front seats, the rear bench in one piece
        // (a seat itself never lights: a sound badge sits on it)
        seat(c, FX0, FX1, TOP0, TOP1, false, false);
        seat(c, FX0, FX1, BOT0, BOT1, false, false);
        seat(c, RX0, RX1, TOP0, BOT1, false, true);
        long now = SystemClock.uptimeMillis();
        for (int k = 0; k < 4; k++) speaker(c, k, k == lit, now);
        if (lit >= 0) postInvalidateDelayed(33);
        c.restore();
        // the names beside the car, upright: the driver's side at the left, the passenger's at the right
        float d = getResources().getDisplayMetrics().density, gap = 18 * d;
        for (int k = 0; k < 4; k++) {
            boolean bottom = driverSide(k), back = rear(k);
            float x0 = back ? RX0 : FX0, x1 = back ? RX1 : FX1;
            float sy = oy + ((x0 + x1) / 2f - CX0) * scale;
            float room = bottom ? ox - gap : getWidth() - (ox + BW * scale) - gap;
            float size = Ui.fitSize(pText, names[k], 24 * d, Math.max(room, 40 * d));
            pText.setTextSize(size);
            pText.setColor(k == on ? Ui.PRIMARY : Ui.ON_SURFACE);
            pText.setTextAlign(bottom ? Paint.Align.RIGHT : Paint.Align.LEFT);
            c.drawText(names[k], bottom ? ox - gap : ox + BW * scale + gap, sy + size * 0.36f, pText);
        }
        pText.setTextAlign(Paint.Align.CENTER);
        // a balloon over the seat that plays (or is pressed)
        if (on >= 0) {
            boolean bottom = driverSide(on), back = rear(on);
            float x0 = back ? RX0 : FX0, x1 = back ? RX1 : FX1;
            float ux = x0 + (x1 - x0) * 0.3f, uy = bottom ? (BOT0 + BOT1) / 2f : (TOP0 + TOP1) / 2f;
            badge(c, ox + (W1 - uy) * scale, oy + (ux - CX0) * scale, 24 * d, on == lit);
        }
    }

    /**
     * A balloon floating over the seat at (cx, cy), radius R (as the car's own fun screens do it): an accent
     * balloon with a soft shine and its knot, a string down to the seat; it bobs gently while the sound plays.
     */
    private void badge(Canvas c, float cx, float cy, float R, boolean playing) {
        float bob = playing ? (float) Math.sin(SystemClock.uptimeMillis() / 260.0) * R * 0.08f : 0;
        float bx = cx, by = cy - R * 0.9f + bob;
        // the string, a soft S down to the seat
        stroke(Ui.ON_SURFACE_VAR, 200, Math.max(1.5f, R * 0.06f));
        path.reset();
        path.moveTo(bx, by + R * 1.18f);
        path.cubicTo(bx - R * 0.3f, by + R * 1.5f, bx + R * 0.3f, by + R * 1.75f, cx, cy + R * 0.9f);
        c.drawPath(path, p);
        // the balloon, a touch taller than wide, and its knot
        fill(Ui.PRIMARY, 255);
        r.set(bx - R, by - R * 1.12f, bx + R, by + R * 1.08f);
        c.drawOval(r, p);
        path.reset();
        path.moveTo(bx - R * 0.14f, by + R * 1.2f);
        path.lineTo(bx + R * 0.14f, by + R * 1.2f);
        path.lineTo(bx, by + R * 1.02f);
        path.close();
        c.drawPath(path, p);
        // the shine
        fill(Color.WHITE, 110);
        r.set(bx - R * 0.62f, by - R * 0.78f, bx - R * 0.22f, by - R * 0.18f);
        c.save();
        c.rotate(25, r.centerX(), r.centerY());
        c.drawOval(r, p);
        c.restore();
    }
}
