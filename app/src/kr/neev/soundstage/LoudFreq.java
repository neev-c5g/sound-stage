package kr.neev.soundstage;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/**
 * 1.0.11: the Loudness page's second graph: what the lift adds over frequency at the volume now
 * (the bass and treble shelves, drawn with the filter's formulas, XDesign). Only draws.
 */
final class LoudFreq extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private int lo, hi, bassHz = 200, trebleHz = 10000, topDb = 6;
    private boolean on = true;
    private String title = "";

    LoudFreq(Context c) {
        super(c);
    }

    /** The lift playing now (0.01 dB) and its shelves; top: the graph's top in dB (both graphs share it). */
    void setValues(boolean on, int lo, int hi, int bassHz, int trebleHz, int topDb, String title) {
        if (on == this.on && lo == this.lo && hi == this.hi && bassHz == this.bassHz && trebleHz == this.trebleHz
                && topDb == this.topDb && title.equals(this.title)) return;
        this.on = on;
        this.lo = lo;
        this.hi = hi;
        this.bassHz = bassHz;
        this.trebleHz = trebleHz;
        this.topDb = Math.max(6, topDb);
        this.title = title;
        invalidate();
    }

    private double lift(double f) {
        double r = 48000;
        double v = 0;
        if (lo > 0) v += XDesign.db(XDesign.coefs(new int[] {EqSettings.X_LOW_SHELF, bassHz * 100, lo, 0}, r), f, r);
        if (hi > 0) v += XDesign.db(XDesign.coefs(new int[] {EqSettings.X_HIGH_SHELF, trebleHz * 100, hi, 0}, r), f, r);
        return v;
    }

    @Override
    protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float w = getWidth(), h = getHeight();
        float x0 = 34 * d, x1 = w - 8 * d, y0 = 28 * d, y1 = h - 26 * d;
        if (x1 <= x0 || y1 <= y0) return;
        t.setTextSize(15 * d);
        t.setFakeBoldText(true);
        t.setColor(Ui.ON_SURFACE);
        t.setTextAlign(Paint.Align.LEFT);
        c.drawText(title, x0, 18 * d, t);
        t.setFakeBoldText(false);
        t.setTextSize(13 * d);
        // grid and dB labels
        int step = topDb > 8 ? 4 : 2;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(d);
        for (int db = 0; db <= topDb; db += step) {
            float y = y1 - (y1 - y0) * db / topDb;
            p.setColor(Ui.OUTLINE);
            c.drawLine(x0, y, x1, y, p);
            t.setColor(Ui.ON_SURFACE_VAR);
            t.setTextAlign(Paint.Align.RIGHT);
            c.drawText("+" + db, x0 - 5 * d, y + 4 * d, t);
        }
        // frequency labels (20 Hz .. 20 kHz, log)
        int[] fs = {20, 100, 1000, 10000, 20000};
        String[] fn = {"20", "100", "1k", "10k", "20k"};
        t.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < fs.length; i++) {
            float x = x0 + (float) (Math.log10(fs[i] / 20.0) / 3) * (x1 - x0);
            c.drawText(fn[i], Math.min(x, x1 - 10 * d), h - 8 * d, t);
        }
        // the curve, filled under
        path.reset();
        for (float x = x0; x <= x1; x += 2 * d) {
            double f = 20 * Math.pow(1000, (x - x0) / (x1 - x0));
            float v = (float) Math.max(0, Math.min(topDb, on ? lift(f) : 0));
            float y = y1 - (y1 - y0) * v / topDb;
            if (x == x0) path.moveTo(x, y);
            else path.lineTo(x, y);
        }
        p.setColor(on ? Ui.PRIMARY : Ui.ON_SURFACE_VAR);
        p.setStrokeWidth(2.5f * d);
        c.drawPath(path, p);
        path.lineTo(x1, y1);
        path.lineTo(x0, y1);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setAlpha(36);
        c.drawPath(path, p);
        p.setAlpha(255);
    }
}
