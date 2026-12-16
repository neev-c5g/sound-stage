package kr.neev.soundstage;

import android.content.Context;
import android.graphics.Canvas;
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
            // (while one plays, the others wait: the badge stays where the sound is)
            if (lit >= 0) return false;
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

    /*
     * The seats, traced (1.0.12) over the car's own top view, front up as on the screen: paths (M, L, C, Z only) in that
     * picture's pixels, 300 x 310 with the side walls at x 50 and 250, each with its kind: 0 shell, 2 seam, 3 headrest,
     * 4 inset. Drawn at X = -90 + 2.2 x, Y = 2 y in the upright units (0..BW across, 0..BH along); the front seat is the
     * driver's, mirrored at x 150 for the passenger's. The same in the simulator (CABIN_FRONT, CABIN_REST).
     */
    /** The driver's seat (and, mirrored, the passenger's). */
    static final String[][] CABIN_FRONT = {
            {"0", "M 50 84 L 130 84 C 132 100 131 118 126 134 C 121 145 114 149 104 149 L 74 149 C 60 149 50 140 49 124 C 48 110 49 96 50 84 Z"},
            {"2", "M 54 92 C 56 116 62 128 76 130 L 106 130 C 118 128 124 116 127 92"},
            {"0", "M 50 86 L 50 22 C 50 10 58 5 70 5 L 110 5 C 122 5 130 10 130 22 L 130 86 C 110 90 70 90 50 86 Z"},
            {"4", "M 62 12 L 120 12 L 120 64 C 120 76 112 82 100 82 L 82 82 C 70 82 62 76 62 64 Z"},
            {"3", "M 74 120 L 100 120 C 104 120 106 122 106 126 L 106 138 C 106 142 104 144 100 144 L 74 144 C 70 144 68 142 68 138 L 68 126 C 68 122 70 120 74 120 Z"},
    };
    /** The console and the rear bench. */
    static final String[][] CABIN_REST = {
            {"0", "M 136 52 C 136 47 140 45 150 45 C 160 45 164 47 164 52 L 165 112 C 165 118 160 121 150 121 C 140 121 135 118 135 112 Z"},
            {"0", "M 52 238 L 248 238 L 248 296 C 248 303 243 306 236 306 L 64 306 C 57 306 52 303 52 296 Z"},
            {"2", "M 130 242 C 128 270 128 290 130 304 M 170 242 C 172 270 172 290 170 304"},
            {"0", "M 52 244 L 52 172 C 52 163 57 159 66 159 L 234 159 C 243 159 248 163 248 172 L 248 244 C 200 240 100 240 52 244 Z"},
            {"4", "M 60 166 L 118 166 L 118 220 C 118 231 111 236 100 236 L 78 236 C 67 236 60 231 60 220 Z"},
            {"4", "M 182 166 L 240 166 L 240 220 C 240 231 233 236 222 236 L 200 236 C 189 236 182 231 182 220 Z"},
            {"2", "M 126 166 L 126 238 M 174 166 L 174 238"},
            {"3", "M 74 272 L 104 272 C 108 272 110 274 110 278 L 110 296 C 110 300 108 302 104 302 L 74 302 C 70 302 68 300 68 296 L 68 278 C 68 274 70 272 74 272 Z"},
            {"3", "M 138 274 L 162 274 C 166 274 168 276 168 280 L 168 296 C 168 300 166 302 162 302 L 138 302 C 134 302 132 300 132 296 L 132 280 C 132 276 134 274 138 274 Z"},
            {"3", "M 196 272 L 226 272 C 230 272 232 274 232 278 L 232 296 C 232 300 230 302 226 302 L 196 302 C 192 302 190 300 190 296 L 190 278 C 190 274 192 272 196 272 Z"},
    };
    /** The seats a touch smaller than traced, about the middle of the cabin. */
    static final float SHRINK = 0.92f;
    private android.graphics.Path[] cabin;
    private int[] cabinKind;

    /** The traced paths, built once in the upright units. */
    private void buildCabin() {
        int n = CABIN_FRONT.length * 2 + CABIN_REST.length, i = 0;
        cabin = new android.graphics.Path[n];
        cabinKind = new int[n];
        for (int m = 0; m < 3; m++) {
            String[][] list = m == 2 ? CABIN_REST : CABIN_FRONT;
            for (String[] q : list) {
                cabinKind[i] = Integer.parseInt(q[0]);
                cabin[i++] = parse(q[1], m == 1);
            }
        }
    }

    /** One path (M, L, C, Z, absolute) from the picture's pixels to the upright units; mirrored at x 150 when asked. */
    static android.graphics.Path parse(String d, boolean mirror) {
        android.graphics.Path out = new android.graphics.Path();
        String[] t = d.trim().split("\\s+");
        float[] v = new float[6];
        for (int i = 0; i < t.length;) {
            char cmd = t[i++].charAt(0);
            int need = cmd == 'C' ? 6 : cmd == 'Z' ? 0 : 2;
            for (int k = 0; k < need; k += 2) {
                float x = Float.parseFloat(t[i++]), y = Float.parseFloat(t[i++]);
                v[k] = 240 + SHRINK * (-330 + 2.2f * (mirror ? 300 - x : x));
                v[k + 1] = 310 + SHRINK * (2 * y - 310);
            }
            if (cmd == 'M') out.moveTo(v[0], v[1]);
            else if (cmd == 'L') out.lineTo(v[0], v[1]);
            else if (cmd == 'C') out.cubicTo(v[0], v[1], v[2], v[3], v[4], v[5]);
            else out.close();
        }
        return out;
    }

    /** The seats and the console, in the upright units (the canvas already at ox, oy and scale). */
    private void drawCabin(Canvas c) {
        if (cabin == null) buildCabin();
        p.setStrokeJoin(Paint.Join.ROUND);
        for (int i = 0; i < cabin.length; i++) {
            int k = cabinKind[i];
            if (k == 0 || k == 3) {
                fill(k == 0 ? Ui.SURFACE_HI : Ui.SURFACE_TOP, 255);
                c.drawPath(cabin[i], p);
                stroke(Ui.OUTLINE, 255, 3.5f);
            } else if (k == 4) {
                fill(Ui.ON_SURFACE_VAR, 26);
                c.drawPath(cabin[i], p);
                stroke(Ui.ON_SURFACE_VAR, 56, 2f);
            } else {
                stroke(Ui.ON_SURFACE_VAR, 60, 2f);
            }
            c.drawPath(cabin[i], p);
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
        c.restore();
        // the seats and the console (the armrest only, as in the car), traced over the car's own top view, upright
        // (a seat itself never lights: a sound badge sits on it)
        c.save();
        c.translate(ox, oy);
        c.scale(scale, scale);
        c.clipRect(0, 0, BW, BH);
        drawCabin(c);
        c.restore();
        // the speakers in the walls, over the seats
        c.save();
        c.translate(ox, oy);
        c.scale(scale, scale);
        c.translate(W1, 0);
        c.rotate(90);
        c.translate(-CX0, 0);
        c.clipRect(CX0, W0, CX1, W1);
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
        // the sound badge on the seat that plays (or is pressed): an accent disc with a speaker and its waves, a ring pulsing out
        if (on >= 0) {
            boolean bottom = driverSide(on), back = rear(on);
            float x0 = back ? RX0 : FX0, x1 = back ? RX1 : FX1;
            float ux = x0 + (x1 - x0) * 0.3f, uy = bottom ? (BOT0 + BOT1) / 2f : (TOP0 + TOP1) / 2f;
            badge(c, ox + (W1 - uy) * scale, oy + (ux - CX0) * scale, 22 * d, on == lit);
        }
    }

    /** A round sound badge at (cx, cy), radius R; pulsing while the sound plays. */
    private void badge(Canvas c, float cx, float cy, float R, boolean playing) {
        if (playing) {
            float t = (SystemClock.uptimeMillis() % 900) / 900f;
            stroke(Ui.PRIMARY, (int) (160 * (1 - t)), R * 0.1f);
            c.drawCircle(cx, cy, R * (1 + 0.6f * t), p);
        }
        fill(Ui.PRIMARY, 255);
        c.drawCircle(cx, cy, R, p);
        float gx = cx - R * 0.12f;
        fill(Ui.ON_PRIMARY, 255);
        r.set(gx - R * 0.42f, cy - R * 0.17f, gx - R * 0.2f, cy + R * 0.17f);
        c.drawRect(r, p);
        path.reset();
        path.moveTo(gx - R * 0.22f, cy - R * 0.17f);
        path.lineTo(gx + R * 0.06f, cy - R * 0.42f);
        path.lineTo(gx + R * 0.06f, cy + R * 0.42f);
        path.lineTo(gx - R * 0.22f, cy + R * 0.17f);
        path.close();
        c.drawPath(path, p);
        stroke(Ui.ON_PRIMARY, 255, R * 0.1f);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 1; i <= 2; i++) {
            float rr = R * (0.18f + 0.2f * i);
            r.set(gx + R * 0.06f - rr, cy - rr, gx + R * 0.06f + rr, cy + rr);
            c.drawArc(r, -45, 90, false, p);
        }
        p.setStrokeCap(Paint.Cap.BUTT);
    }
}
