package kr.neev.soundstage;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

/**
 * 1.0.12, the easter egg's page: the cabin outline of the car's own sound-position screen (front at
 * the top, the driver at the front left, as in Korea), drawn here and cut into four: driver,
 * passenger, rear left, rear right. A tap in a quarter plays the chosen sound there; the quarter
 * shows the stock screen's blue dot with its rings while it plays, and chevrons flow to it from the
 * speaker at the front of that seat's door. (1.0.12, as first made: centred in its panel.)
 */
final class SeatMap extends View {
    interface Listener {
        void onSeat(int seat);
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF(), car = new RectF();
    private final android.graphics.Path path = new android.graphics.Path();
    private final String[] names;
    private Listener listener;
    private int lit = -1, pressed = -1;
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

    private void layoutCar() {
        float d = getResources().getDisplayMetrics().density;
        float w = Math.min(getWidth() - 16 * d, (getHeight() - 16 * d) * 1.35f), h = w / 1.35f;
        float x = (getWidth() - w) / 2f, y = (getHeight() - h) / 2f;
        car.set(x, y, x + w, y + h);
    }

    /** Where the cabin is cut (fractions of the box): the middle, and between the front and rear seats. */
    private static final float MID_X = 0.5f, MID_Y = 0.56f, TOP = 0.14f;

    /** The quarter's centre. */
    private float qx(int k) {
        boolean right = k == CabinCheck.PASSENGER || k == CabinCheck.REAR_RIGHT;
        return car.left + (right ? 0.75f : 0.25f) * car.width();
    }

    private float qy(int k) {
        boolean rear = k >= CabinCheck.REAR_LEFT;
        return car.top + (rear ? (MID_Y + 1) / 2f : (TOP + MID_Y) / 2f) * car.height();
    }

    /** The seat whose quarter is at (x, y), or -1 outside the cabin. */
    private int seatAt(float x, float y) {
        if (!car.contains(x, y) || y < car.top + TOP * car.height() * 0.6f) return -1;
        boolean right = x > car.left + MID_X * car.width(), rear = y > car.top + MID_Y * car.height();
        return rear ? (right ? CabinCheck.REAR_RIGHT : CabinCheck.REAR_LEFT) : (right ? CabinCheck.PASSENGER : CabinCheck.DRIVER);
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

    @Override
    protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        layoutCar();
        float w = car.width(), h = car.height(), x0 = car.left, y0 = car.top, sw = Math.max(2f, 2 * d);
        // the lit or pressed quarter, a faint fill
        int on = pressed >= 0 ? pressed : lit;
        if (on >= 0) {
            boolean right = on == CabinCheck.PASSENGER || on == CabinCheck.REAR_RIGHT, rear = on >= CabinCheck.REAR_LEFT;
            r.set(x0 + (right ? MID_X * w : 0.04f * w), y0 + (rear ? MID_Y * h : TOP * h),
                    x0 + (right ? 0.96f * w : MID_X * w), y0 + (rear ? h : MID_Y * h));
            p.setStyle(Paint.Style.FILL);
            p.setColor(Ui.PRIMARY);
            p.setAlpha(pressed >= 0 && lit < 0 ? 40 : 55);
            c.drawRect(r, p);
            p.setAlpha(255);
        }
        // the cabin: the dashboard's curve at the top, the sides with the mirrors, open at the back
        android.graphics.Path o = new android.graphics.Path();
        o.moveTo(x0 + 0.04f * w, y0 + h);
        o.lineTo(x0 + 0.04f * w, y0 + 0.40f * h);
        o.lineTo(x0, y0 + 0.33f * h);
        o.lineTo(x0 + 0.04f * w, y0 + 0.27f * h);
        o.lineTo(x0 + 0.04f * w, y0 + TOP * h);
        o.quadTo(x0 + 0.5f * w, y0 - 0.02f * h, x0 + 0.96f * w, y0 + TOP * h);
        o.lineTo(x0 + 0.96f * w, y0 + 0.27f * h);
        o.lineTo(x0 + w, y0 + 0.33f * h);
        o.lineTo(x0 + 0.96f * w, y0 + 0.40f * h);
        o.lineTo(x0 + 0.96f * w, y0 + h);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(sw);
        p.setColor(Ui.ON_SURFACE_VAR);
        c.drawPath(o, p);
        // the four quarters
        p.setStrokeWidth(Math.max(1f, d));
        p.setPathEffect(new android.graphics.DashPathEffect(new float[] {6 * d, 6 * d}, 0));
        p.setAlpha(150);
        c.drawLine(x0 + MID_X * w, y0 + 0.08f * h, x0 + MID_X * w, y0 + h, p);
        c.drawLine(x0 + 0.04f * w, y0 + MID_Y * h, x0 + 0.96f * w, y0 + MID_Y * h, p);
        p.setPathEffect(null);
        p.setAlpha(255);
        for (int k = 0; k < 4; k++) {
            float cx = qx(k), cy = qy(k) - 10 * d, dr = 15 * d;
            boolean lt = k == on;
            if (lt) {
                // the stock screen's dot: blue, two rings around it, a cross through it
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1f, 1.5f * d));
                p.setColor(Ui.PRIMARY);
                for (int ring = 1; ring <= 2; ring++) {
                    p.setAlpha(ring == 1 ? 170 : 90);
                    c.drawCircle(cx, cy, dr * (1 + 0.65f * ring), p);
                }
                p.setAlpha(120);
                c.drawLine(cx - dr * 2.6f, cy, cx + dr * 2.6f, cy, p);
                c.drawLine(cx, cy - dr * 2.6f, cx, cy + dr * 2.6f, p);
                p.setAlpha(255);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(cx, cy, dr, p);
            } else {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1f, 1.5f * d));
                p.setColor(Ui.ON_SURFACE_VAR);
                c.drawCircle(cx, cy, dr * 0.7f, p);
            }
            float size = Ui.fitSize(pText, names[k], 18 * d, w * 0.42f);
            pText.setTextSize(size);
            pText.setColor(lt ? Ui.ON_SURFACE : Ui.ON_SURFACE_VAR);
            c.drawText(names[k], cx, cy + dr * 2.9f + size * 0.5f, pText);
        }
        long now = SystemClock.uptimeMillis();
        for (int k = 0; k < 4; k++) speaker(c, d, k, k == lit, now);
        if (lit >= 0) postInvalidateDelayed(33);
    }

    /** Where the speaker at the front of seat k's door sits: on the side wall, a little behind the door's front edge. */
    private float spkY(int k) {
        return car.top + (k >= CabinCheck.REAR_LEFT ? MID_Y + 0.07f : 0.45f) * car.height();
    }

    /** The door speaker beside seat k (a small grille on the wall); while it plays, chevrons flowing from it to the dot. */
    private void speaker(Canvas c, float d, int k, boolean playing, long now) {
        boolean right = k == CabinCheck.PASSENGER || k == CabinCheck.REAR_RIGHT;
        float x = car.left + (right ? 0.96f : 0.04f) * car.width(), y = spkY(k), hh = 18 * d, hw = 5 * d;
        r.set(x - hw, y - hh, x + hw, y + hh);
        p.setStyle(Paint.Style.FILL);
        p.setColor(playing ? Ui.PRIMARY : Ui.SURFACE_TOP);
        c.drawRoundRect(r, hw, hw, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, d));
        p.setColor(playing ? Ui.PRIMARY : Ui.ON_SURFACE_VAR);
        c.drawRoundRect(r, hw, hw, p);
        if (!playing) return;
        float tx = qx(k), ty = qy(k) - 10 * d;
        float dx = tx - x, dy = ty - y, len = (float) Math.sqrt(dx * dx + dy * dy);
        dx /= len;
        dy /= len;
        float nx = -dy, ny = dx, phase = (now % 700) / 700f, run = len - 54 * d, a = 9 * d, b = 6 * d;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(3.5f * d);
        for (int i = 0; i < 3; i++) {
            float t = (i + phase) / 3f, px = x + dx * (14 * d + t * run), py = y + dy * (14 * d + t * run);
            p.setColor(Ui.PRIMARY);
            p.setAlpha((int) (255 * Math.sin(Math.PI * t)));
            path.reset();
            path.moveTo(px - dx * b + nx * a, py - dy * b + ny * a);
            path.lineTo(px + dx * b * 0.6f, py + dy * b * 0.6f);
            path.lineTo(px - dx * b - nx * a, py - dy * b - ny * a);
            c.drawPath(path, p);
        }
        p.setAlpha(255);
        p.setStrokeCap(Paint.Cap.BUTT);
    }
}
