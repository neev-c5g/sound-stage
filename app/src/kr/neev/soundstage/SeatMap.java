package kr.neev.soundstage;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

/**
 * 1.0.12, the easter egg's page: the four seats in the style of the car's own seat screen (light seats
 * seen from above and a little behind: headrest, backrest, cushion, a small accent dot), front at the
 * top, the driver at the front left; only the cabin, cropped close (no dashboard, no boot) and large,
 * the seats close to the doors. A speaker at the front of each door, a little behind the seat's front
 * edge. A tap on a seat (or anywhere in its quarter) plays the chosen sound there; while it plays,
 * chevrons flow from that door's speaker to the seat. Drawn in units of a 584 x 730 box scaled to the view.
 */
final class SeatMap extends View {
    interface Listener {
        void onSeat(int seat);
    }

    private static final float BW = 584, BH = 730;
    /** the door walls, the seat columns (centres), a seat's half width and height, the rows (tops) */
    private static final float WALL_L = 20, WALL_R = 564, HW = 112, SH = 280;
    private static final float LEFT = WALL_L + 24 + HW, RIGHT = WALL_R - 24 - HW, FRONT = 20, REAR = 380;
    /** the speakers' tops, a little behind each seat's front (headrest) edge */
    private static final float SPK_DROP = 34;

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
        scale = Math.min(getWidth() / BW, getHeight() / BH);
        ox = (getWidth() - BW * scale) / 2f;
        oy = (getHeight() - BH * scale) / 2f;
    }

    private static boolean leftSide(int k) {
        return k == CabinCheck.DRIVER || k == CabinCheck.REAR_LEFT;
    }

    private static boolean rear(int k) {
        return k >= CabinCheck.REAR_LEFT;
    }

    private static float cx(int k) {
        return leftSide(k) ? LEFT : RIGHT;
    }

    private static float top(int k) {
        return rear(k) ? REAR : FRONT;
    }

    /** The seat whose quarter is at (x, y), or -1. */
    private int seatAt(float x, float y) {
        fit();
        float ux = (x - ox) / scale, uy = (y - oy) / scale;
        if (ux < 0 || ux > BW || uy < 0 || uy > BH) return -1;
        boolean right = ux > BW / 2f, back = uy > REAR - 20;
        return back ? (right ? CabinCheck.REAR_RIGHT : CabinCheck.REAR_LEFT) : (right ? CabinCheck.PASSENGER : CabinCheck.DRIVER);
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
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        p.setAlpha(alpha);
    }

    private void stroke(int color, int alpha, float w) {
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        p.setColor(color);
        p.setAlpha(alpha);
    }

    /** A rounded part with a soft vertical gradient (light at the top) and an edge. */
    private void part(Canvas c, float l, float t, float rr, float b, float rad, int light, int dark, int edge, float ew) {
        r.set(l, t, rr, b);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xff000000);
        p.setShader(new LinearGradient(0, t, 0, b, light, dark, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, p);
        stroke(edge, 255, ew);
        c.drawRoundRect(r, rad, rad, p);
    }

    /** One seat, seen from above and a little behind: headrest, backrest, cushion with bolsters, the accent dot. */
    private void seat(Canvas c, int k, boolean on, boolean playing) {
        float x = cx(k), y = top(k), v = SH / 250f;
        boolean white = Ui.light;
        int light = white ? 0xfffbfbfc : 0xfff2f3f6, mid = white ? 0xffe3e4e8 : 0xffd2d5dc;
        int dark = white ? 0xffcfd0d5 : 0xffaeb2bc, edge = on ? Ui.PRIMARY : (white ? 0xffbfc0c6 : 0xff8d919b);
        int inner = white ? 0xffd3d4d9 : 0xffb9bcc5;
        float ew = on ? 5 : 2.5f;
        // cushion first (it is lowest), its bolsters darker, a lighter centre panel
        part(c, x - HW, y + 140 * v, x + HW, y + SH, 48, mid, dark, edge, ew);
        part(c, x - HW + 32, y + 152 * v, x + HW - 32, y + SH - 16, 32, light, mid, inner, 2);
        // backrest over it
        part(c, x - HW + 6, y + 30 * v, x + HW - 6, y + 166 * v, 50, light, mid, edge, ew);
        part(c, x - HW + 38, y + 46 * v, x + HW - 38, y + 152 * v, 34, 0xffffffff, light, inner, 2);
        // headrest
        part(c, x - 54, y, x + 54, y + 46 * v, 22, 0xffffffff, mid, edge, ew);
        // the dot
        float dy = y + 104 * v;
        if (playing) {
            fill(Ui.PRIMARY, 60);
            c.drawCircle(x, dy, 32, p);
            fill(Ui.PRIMARY, 110);
            c.drawCircle(x, dy, 22, p);
        }
        fill(Ui.PRIMARY, 255);
        c.drawCircle(x, dy, playing ? 14 : 11, p);
    }

    /** The speaker at the front of the door beside seat k; while it plays, chevrons flowing from it to the seat's dot. */
    private void speaker(Canvas c, int k, boolean playing, long now) {
        boolean left = leftSide(k);
        float x = left ? WALL_L : WALL_R, y = top(k) + SPK_DROP;
        r.set(x - 14, y, x + 14, y + 84);
        fill(playing ? Ui.PRIMARY : Ui.SURFACE_TOP, 255);
        c.drawRoundRect(r, 14, 14, p);
        fill(playing ? Ui.ON_PRIMARY : Ui.ON_SURFACE_VAR, playing ? 200 : 150);
        for (int i = 0; i < 5; i++) c.drawCircle(x, y + 14 + i * 14, 4, p);
        if (!playing) return;
        float sx = x, sy = y + 42, tx = cx(k), ty = top(k) + 104 * SH / 250f;
        float dx = tx - sx, dy = ty - sy, len = (float) Math.sqrt(dx * dx + dy * dy);
        dx /= len;
        dy /= len;
        float nx = -dy, ny = dx, phase = (now % 700) / 700f, run = len - 50;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        for (int i = 0; i < 3; i++) {
            float t = (i + phase) / 3f, px = sx + dx * (20 + t * run), py = sy + dy * (20 + t * run);
            stroke(Ui.PRIMARY, (int) (255 * Math.sin(Math.PI * t)), 12f);
            path.reset();
            path.moveTo(px - dx * 16 + nx * 28, py - dy * 16 + ny * 28);
            path.lineTo(px + dx * 10, py + dy * 10);
            path.lineTo(px - dx * 16 - nx * 28, py - dy * 16 - ny * 28);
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
        int on = pressed >= 0 ? pressed : lit;
        // the door walls, faint
        stroke(Ui.ON_SURFACE_VAR, 70, 3f);
        c.drawLine(WALL_L, 6, WALL_L, BH - 6, p);
        c.drawLine(WALL_R, 6, WALL_R, BH - 6, p);
        for (int k = 0; k < 4; k++) seat(c, k, k == on, k == lit);
        // the names under the seats
        for (int k = 0; k < 4; k++) {
            float size = Ui.fitSize(pText, names[k], 40, 2 * HW + 20);
            pText.setTextSize(size);
            pText.setColor(k == on ? Ui.PRIMARY : Ui.ON_SURFACE);
            c.drawText(names[k], cx(k), top(k) + SH + 16 + size * 0.8f, pText);
        }
        long now = SystemClock.uptimeMillis();
        for (int k = 0; k < 4; k++) speaker(c, k, k == lit, now);
        if (lit >= 0) postInvalidateDelayed(33);
        c.restore();
    }
}
