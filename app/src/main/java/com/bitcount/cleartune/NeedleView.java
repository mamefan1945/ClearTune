package com.bitcount.cleartune;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

/* loaded from: classes.dex */
public class NeedleView extends View implements Runnable {
    private boolean animationEnabled;
    private long animationTick;
    private float animationValue;
    private Paint bigPaint;
    private int contentHeight;
    private int contentWidth;
    private boolean isPosted;
    private Paint littlePaint;
    private int needleAlpha;
    private float needleAcceleration;
    private float needleCenter;
    private int needleHeight;
    private Paint needlePaint;
    private float needleVelocity;
    private int needleWidth;
    private int needleY;
    private float targetValue;
    private Paint tickPaint;
    private Typeface typeface;
    private float value;
    private static float ACCELERATION_DURATION = 0.3f;
    private static float NEEDLE_ACCELERATION = 200.0f;
    private static int FRAME_RATE = 25;
    private static String[] LABELS = {"-20", "-10", "0", "+10", "+20"};

    public NeedleView(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.needleAlpha = 255;
        this.typeface = Typeface.DEFAULT_BOLD;
        this.bigPaint = new Paint();
        this.bigPaint.setTextSize(24.0f);
        this.tickPaint = new Paint();
        this.tickPaint.setColor(0xFF46586A);
        this.tickPaint.setStrokeWidth(2.0f);
        this.tickPaint.setAntiAlias(true);
        this.littlePaint = new Paint();
        this.littlePaint.setTextSize(12.0f);
        this.littlePaint.setAntiAlias(true);
        this.littlePaint.setTypeface(this.typeface);
        this.littlePaint.setColor(0xFF9FB0C0);
        this.littlePaint.setTextAlign(Paint.Align.CENTER);
        this.needlePaint = new Paint();
        this.needlePaint.setColor(0xFF2DD4BF);
        this.needlePaint.setAntiAlias(true);
        this.needlePaint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setNeedleAlpha(int alpha) {
        this.needleAlpha = Math.max(0, Math.min(255, alpha));
        invalidate();
    }

    /** X position for a cents value; inset so the needle is never clipped. */
    private float xForValue(float value) {
        float margin = this.contentWidth * 0.03f;
        float usable = this.contentWidth - (2.0f * margin);
        float x = margin + ((25.0f + value) * usable) / 50.0f;
        return Math.max(margin, Math.min(this.contentWidth - margin, x));
    }

    private int calculateNeedlePos(float value) {
        return (int) xForValue(value);
    }

    public void setAnimationEnabled(boolean enabled) {
        this.animationEnabled = enabled;
    }

    @Override // android.view.View
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (changed) {
            this.contentHeight = bottom - top;
            this.contentWidth = right - left;
            this.needleWidth = Math.max(6, this.contentHeight / 16);
            this.needleHeight = this.contentHeight;
            this.needleY = 0;
            this.needleCenter = calculateNeedlePos(this.animationValue);
            this.littlePaint.setTextSize(this.contentHeight / 6.5f);
            this.littlePaint.setAntiAlias(true);
            this.littlePaint.setTypeface(this.typeface);
            this.littlePaint.setColor(0xFF9FB0C0);
            this.littlePaint.setTextAlign(Paint.Align.CENTER);
            this.tickPaint.setStrokeWidth(Math.max(2.0f, this.contentHeight / 60.0f));
            this.needlePaint.setStrokeWidth(Math.max(5.0f, this.contentHeight / 22.0f));
        }
    }

    public void setValue(float value) {
        if (!this.animationEnabled) {
            this.value = value;
            this.animationValue = value;
            this.targetValue = value;
            this.needleCenter = calculateNeedlePos(value);
            invalidate();
            return;
        }
        if (this.value != value) {
            if (value < -23.0f) {
                value = -23.0f;
            } else if (value > 23.0f) {
                value = 23.0f;
            }
            this.value = value;
            this.targetValue = value;
            if (!this.isPosted) {
                this.animationTick = System.currentTimeMillis();
                postDelayed(this, 1000 / FRAME_RATE);
                this.isPosted = true;
            }
        }
    }

    @Override // java.lang.Runnable
    public void run() {
        float fullDifference = this.targetValue - this.animationValue;
        float direction = Math.signum(fullDifference);
        long now = System.currentTimeMillis();
        float dt = (now - this.animationTick) / 1000.0f;
        this.animationTick = now;
        float decelResult = (this.needleVelocity * ACCELERATION_DURATION) + ((((NEEDLE_ACCELERATION * (-direction)) * ACCELERATION_DURATION) * ACCELERATION_DURATION) / 2.0f);
        float accelResult = (this.needleVelocity * ACCELERATION_DURATION) + ((((NEEDLE_ACCELERATION * direction) * ACCELERATION_DURATION) * ACCELERATION_DURATION) / 2.0f);
        if (Math.signum(decelResult) == direction && Math.signum(accelResult) == direction && Math.abs(decelResult) > Math.abs(fullDifference)) {
            this.needleAcceleration = NEEDLE_ACCELERATION * (-direction);
        } else {
            this.needleAcceleration = NEEDLE_ACCELERATION * direction;
        }
        this.needleVelocity += this.needleAcceleration * dt;
        if (Math.abs(this.needleVelocity * dt) > Math.abs(fullDifference)) {
            this.animationValue += fullDifference;
            this.needleVelocity = 0.0f;
        } else {
            this.animationValue += this.needleVelocity * dt;
        }
        this.needleCenter = calculateNeedlePos(this.animationValue);
        invalidate();
        if (this.needleVelocity != 0.0f) {
            postDelayed(this, 1000 / FRAME_RATE);
        } else {
            this.isPosted = false;
        }
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int bottom = this.contentHeight;
        canvas.drawColor(0);
        for (int i = -25; i < 25; i++) {
            float x = xForValue(i);
            float lineHeight;
            if (i == 0) {
                lineHeight = this.contentHeight / 2.3f;
            } else if (i % 10 == 0) {
                lineHeight = this.contentHeight / 3.07f;
            } else {
                lineHeight = this.contentHeight / 4.6f;
            }
            if (i % 10 == 0) {
                canvas.drawText(LABELS[(i / 10) + 2], x,
                        (this.contentHeight - lineHeight) - (this.littlePaint.getTextSize() * 0.45f),
                        this.littlePaint);
            }
            if (i == 0) {
                // In-tune center tick in the accent color, drawn wider.
                float w = this.tickPaint.getStrokeWidth();
                this.tickPaint.setColor(0xFF2DD4BF);
                this.tickPaint.setStrokeWidth(w * 2.2f);
                canvas.drawLine(x, bottom, x, bottom - lineHeight, this.tickPaint);
                this.tickPaint.setColor(0xFF46586A);
                this.tickPaint.setStrokeWidth(w);
            } else {
                canvas.drawLine(x, bottom, x, bottom - lineHeight, this.tickPaint);
            }
        }
        // Needle: accent line with a round hub at the base, fading with
        // signal confidence via needleAlpha (as the bitmap needle did).
        float nx = this.needleCenter;
        float top = this.contentHeight * 0.08f;
        this.needlePaint.setAlpha(this.needleAlpha);
        this.needlePaint.setStyle(Paint.Style.STROKE);
        canvas.drawLine(nx, bottom - (this.contentHeight * 0.10f), nx, top, this.needlePaint);
        this.needlePaint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(nx, bottom - (this.contentHeight * 0.10f),
                Math.max(6.0f, this.contentHeight / 18.0f), this.needlePaint);
    }
}
