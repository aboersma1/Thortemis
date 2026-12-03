package com.limelight.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.format.DateFormat;
import android.view.Choreographer;
import android.view.View;

import java.util.Date;
import java.util.Locale;

/**
 * The screen saver: solid black, with (by the player's choice) the Thortemis mark bouncing around like the old
 * DVD player screensavers, a clock that drifts slowly, or rising embers. Everything moves, so no pixel stays
 * lit. The mark is our own wordmark, not Blizzard's or WoW Forever's logo.
 */
final class PadSaverView extends View {
    private static final int[] COLORS = {0xFF4FC3F7, 0xFFFFB74D, 0xFF81C784, 0xFFBA68C8, 0xFFE57373, 0xFFFFF176};
    private static final String WORD = "THORTEMIS";
    /** About 30 frames a second is plenty for something this slow, and easier on the battery. */
    private static final long FRAME_NANOS = 30_000_000L;

    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final float density;
    private String style = ActionPadSettings.SAVER_BLACK;
    private boolean running;
    private PadBounce bounce;
    private PadEmbers embers;
    private int color;
    private long last;
    private float markW, markH;
    private java.text.SimpleDateFormat clockFormat;
    private String clockText = "";
    private long clockMinute = -1;

    private final Choreographer.FrameCallback frame = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long nanos) {
            if (!running) return;
            if (last == 0 || nanos - last >= FRAME_NANOS) {
                float dt = last == 0 ? 0f : (nanos - last) / 1e9f;
                last = nanos;
                if (bounce != null && bounce.step(dt)) color = (color + 1) % COLORS.length;
                if (embers != null) embers.step(dt);
                invalidate();
            }
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    PadSaverView(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        setBackgroundColor(0xFF000000);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setTextAlign(Paint.Align.CENTER);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(2.5f * density);
        dot.setStyle(Paint.Style.FILL);
        clockFormat = new java.text.SimpleDateFormat(DateFormat.is24HourFormat(context) ? "HH:mm" : "h:mm", Locale.getDefault());
    }

    /** Starts or stops the animation. A style of "black" is a plain black screen. */
    void run(boolean on, String saverStyle) {
        style = saverStyle;
        running = on && !ActionPadSettings.SAVER_BLACK.equals(style);
        Choreographer.getInstance().removeFrameCallback(frame);
        last = 0;
        bounce = null;
        embers = null;
        if (running) {
            if (ActionPadSettings.SAVER_EMBERS.equals(style)) embers = new PadEmbers(28, System.nanoTime());
            measureMark();
            ensureBounce();
            Choreographer.getInstance().postFrameCallback(frame);
        }
        invalidate();
    }

    private boolean moving() {
        return ActionPadSettings.SAVER_LOGO.equals(style) || ActionPadSettings.SAVER_CLOCK.equals(style);
    }

    private void measureMark() {
        if (ActionPadSettings.SAVER_CLOCK.equals(style)) {
            text.setTextSize(56 * density);
            markW = text.measureText("00:00") + 24 * density;
            markH = 80 * density;
        } else {
            text.setTextSize(20 * density);
            markW = text.measureText(WORD) + 28 * density;
            markH = 44 * density;
        }
    }

    private void ensureBounce() {
        if (bounce == null && moving() && getWidth() > 0 && getHeight() > 0) {
            float speed = (ActionPadSettings.SAVER_CLOCK.equals(style) ? 9 : 55) * density;
            float x = (float) Math.random() * Math.max(1, getWidth() - markW);
            float y = (float) Math.random() * Math.max(1, getHeight() - markH);
            bounce = new PadBounce(getWidth(), getHeight(), markW, markH, speed, x, y);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        bounce = null;
        if (running) ensureBounce();
    }

    @Override
    protected void onDetachedFromWindow() {
        running = false;
        Choreographer.getInstance().removeFrameCallback(frame);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!running) return;
        if (embers != null) {
            drawEmbers(canvas);
            return;
        }
        ensureBounce();
        if (bounce == null) return;
        if (ActionPadSettings.SAVER_CLOCK.equals(style)) {
            drawClock(canvas);
        } else {
            drawLogo(canvas);
        }
    }

    private void drawLogo(Canvas canvas) {
        int c = COLORS[color];
        edge.setColor(c);
        text.setColor(c);
        box.set(bounce.x, bounce.y, bounce.x + markW, bounce.y + markH);
        canvas.drawRoundRect(box, 10 * density, 10 * density, edge);
        float baseline = box.centerY() - (text.ascent() + text.descent()) / 2f;
        canvas.drawText(WORD, box.centerX(), baseline, text);
    }

    private void drawClock(Canvas canvas) {
        long minute = System.currentTimeMillis() / 60000L;
        if (minute != clockMinute) {
            clockMinute = minute;
            clockText = clockFormat.format(new Date());
        }
        // Dim grey keeps the clock readable without being the brightest thing in the room.
        text.setColor(0xFF9E9E9E);
        float baseline = bounce.y + markH / 2f - (text.ascent() + text.descent()) / 2f;
        canvas.drawText(clockText, bounce.x + markW / 2f, baseline, text);
    }

    private void drawEmbers(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        for (int i = 0; i < embers.count(); i++) {
            float a = embers.alpha(i);
            if (a <= 0.02f) continue;
            // Orange at the bottom, shading to yellow as they rise.
            int g = 110 + (int) (100 * (1f - embers.y(i)));
            dot.setColor(((int) (255 * a) << 24) | 0xFF0000 | (g << 8) | 0x30);
            canvas.drawCircle(embers.x(i) * w, embers.y(i) * h, (1.5f + 2.5f * embers.size(i)) * density, dot);
        }
    }
}
