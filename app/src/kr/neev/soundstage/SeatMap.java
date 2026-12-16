package kr.neev.soundstage;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

/**
 * 1.0.12, the easter egg's page: the car seen from above (its front at the top, the driver at the
 * front left, as in Korea), drawn here; a tap on a seat (or anywhere in its quarter of the car) plays
 * the chosen sound there, and the seat lights up while it plays.
 */
final class SeatMap extends View {
    interface Listener {
        void onSeat(int seat);
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF(), car = new RectF();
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
        float h = getHeight() - 16 * d, w = Math.min(getWidth() - 16 * d, h * 0.58f);
        h = Math.min(h, w / 0.58f);
        float x = (getWidth() - w) / 2f, y = (getHeight() - h) / 2f;
        car.set(x, y, x + w, y + h);
    }

    /** The seat's rectangle (fractions of the car), front left first. */
    private void seat(int k, RectF out) {
        float w = car.width(), h = car.height();
        boolean right = k == Whoopee.PASSENGER || k == Whoopee.REAR_RIGHT, rear = k >= Whoopee.REAR_LEFT;
        float x0 = right ? 0.55f : 0.13f, y0 = rear ? 0.64f : 0.38f;
        out.set(car.left + x0 * w, car.top + y0 * h, car.left + (x0 + 0.32f) * w, car.top + (y0 + 0.2f) * h);
    }

    /** The seat whose quarter of the car is at (x, y), or -1 outside the car. */
    private int seatAt(float x, float y) {
        if (!car.contains(x, y)) return -1;
        boolean right = x > car.centerX(), rear = y > car.top + 0.61f * car.height();
        if (y < car.top + 0.3f * car.height()) return -1; // (the hood and the dashboard)
        return rear ? (right ? Whoopee.REAR_RIGHT : Whoopee.REAR_LEFT) : (right ? Whoopee.PASSENGER : Whoopee.DRIVER);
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
        float w = car.width(), h = car.height(), sw = Math.max(2f, 2 * d);
        // the body
        p.setStyle(Paint.Style.FILL);
        p.setColor(Ui.SURFACE_HI);
        c.drawRoundRect(car, w * 0.32f, w * 0.24f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(sw);
        p.setColor(Ui.ON_SURFACE_VAR);
        c.drawRoundRect(car, w * 0.32f, w * 0.24f, p);
        // windscreen and rear window (glass: a darker band), the dashboard
        p.setStyle(Paint.Style.FILL);
        p.setColor(Ui.BG);
        r.set(car.left + 0.1f * w, car.top + 0.2f * h, car.right - 0.1f * w, car.top + 0.28f * h);
        c.drawRoundRect(r, 0.06f * w, 0.06f * w, p);
        r.set(car.left + 0.14f * w, car.top + 0.89f * h, car.right - 0.14f * w, car.top + 0.94f * h);
        c.drawRoundRect(r, 0.05f * w, 0.05f * w, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(Ui.ON_SURFACE_VAR);
        c.drawLine(car.left + 0.08f * w, car.top + 0.32f * h, car.right - 0.08f * w, car.top + 0.32f * h, p);
        // mirrors
        p.setStyle(Paint.Style.FILL);
        r.set(car.left - 0.07f * w, car.top + 0.27f * h, car.left + 0.01f * w, car.top + 0.31f * h);
        c.drawRoundRect(r, 0.02f * w, 0.02f * w, p);
        r.set(car.right - 0.01f * w, car.top + 0.27f * h, car.right + 0.07f * w, car.top + 0.31f * h);
        c.drawRoundRect(r, 0.02f * w, 0.02f * w, p);
        // the seats
        float rad = Ui.pleos ? 14 : 8 * d;
        for (int k = 0; k < 4; k++) {
            seat(k, r);
            boolean on = k == lit || k == pressed;
            p.setStyle(Paint.Style.FILL);
            p.setColor(on ? Ui.PRIMARY : Ui.SURFACE_TOP);
            c.drawRoundRect(r, rad, rad, p);
            // the seat back: a bar at the seat's rear
            RectF back = new RectF(r.left + 0.08f * r.width(), r.bottom - 0.2f * r.height(), r.right - 0.08f * r.width(), r.bottom - 0.06f * r.height());
            p.setColor(on ? Ui.PRIMARY_PRESSED : Ui.OUTLINE);
            c.drawRoundRect(back, back.height() / 2, back.height() / 2, p);
            float size = Ui.fitSize(pText, names[k], 17 * d, r.width() - 10 * d);
            pText.setTextSize(size);
            pText.setColor(on ? Ui.ON_PRIMARY : Ui.ON_SURFACE);
            c.drawText(names[k], r.centerX(), r.top + 0.42f * r.height() + size * 0.36f, pText);
        }
        // the steering wheel, in front of the driver
        seat(Whoopee.DRIVER, r);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(sw * 1.3f);
        p.setColor(Ui.ON_SURFACE);
        float wr = 0.09f * w, wy = car.top + 0.32f * h;
        c.drawArc(new RectF(r.centerX() - wr, wy - wr * 0.55f, r.centerX() + wr, wy + wr * 0.55f), 180, 180, false, p);
    }
}
