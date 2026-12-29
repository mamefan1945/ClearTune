package com.bitcount.cleartune;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.util.AttributeSet;
import android.util.Log;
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
    private BitmapDrawable needle;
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
        this.needle = null;
        this.typeface = Typeface.DEFAULT_BOLD;
        this.bigPaint = new Paint();
        this.bigPaint.setTextSize(24.0f);
        this.tickPaint = new Paint();
        this.tickPaint.setColor(-12303292);
        this.tickPaint.setStrokeWidth(2.0f);
        this.tickPaint.setAntiAlias(true);
        this.littlePaint = new Paint();
        this.littlePaint.setTextSize(12.0f);
        this.littlePaint.setAntiAlias(true);
        this.littlePaint.setTypeface(this.typeface);
        this.littlePaint.setColor(-16777216);
        this.needlePaint = new Paint();
        this.needle = (BitmapDrawable) getResources().getDrawable(R.drawable.needle);
        if (this.needle != null) {
            this.needleWidth = this.needle.getIntrinsicWidth();
            this.needleHeight = this.needle.getIntrinsicHeight();
        } else {
            Log.d("Cleartune", "Couldn't load needle!");
        }
    }

    public void setNeedleAlpha(int alpha) {
        this.needle.setAlpha(alpha);
        invalidate();
    }

    private int calculateNeedlePos(float value) {
        int width = this.contentWidth;
        int needlePos = (int) (((25.0f + value) * width) / 50.0f);
        if (needlePos < 0) {
            return 0;
        }
        if (needlePos > width) {
            return width;
        }
        return needlePos;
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
            this.needleY = this.contentHeight - this.needleHeight;
            this.needleCenter = calculateNeedlePos(0.0f);
            this.littlePaint.setTextSize(this.contentHeight / 7.7f);
            this.littlePaint.setAntiAlias(true);
            this.littlePaint.setTypeface(this.typeface);
            this.littlePaint.setColor(-16777216);
        }
    }

    public void setValue(float value) {
        if (!this.animationEnabled) {
            int height = getHeight();
            int l = (int) (this.needleCenter - (this.needleWidth / 2));
            int r = calculateNeedlePos(value);
            this.value = value;
            this.animationValue = value;
            this.targetValue = value;
            this.needleCenter = r;
            this.needle.setBounds((int) (this.needleCenter - (this.needleWidth / 2)), this.needleY, (int) (this.needleCenter + (this.needleWidth / 2)), this.needleY + this.needleHeight);
            if (l > r) {
                invalidate(r - this.needleWidth, 0, this.needleWidth + l, height);
                return;
            } else {
                invalidate(l - this.needleWidth, 0, this.needleWidth + r, height);
                return;
            }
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
        int height = getHeight();
        int l = (int) (this.needleCenter - (this.needleWidth / 2));
        int r = calculateNeedlePos(this.animationValue);
        this.needleCenter = r;
        this.needle.setBounds((int) (this.needleCenter - (this.needleWidth / 2)), this.needleY, (int) (this.needleCenter + (this.needleWidth / 2)), this.needleY + this.needleHeight);
        if (l > r) {
            invalidate(r - this.needleWidth, 0, this.needleWidth + l, height);
        } else {
            invalidate(l - this.needleWidth, 0, this.needleWidth + r, height);
        }
        if (this.needleVelocity != 0.0f) {
            postDelayed(this, 1000 / FRAME_RATE);
        } else {
            this.isPosted = false;
        }
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        float lineHeight;
        super.onDraw(canvas);
        int bottom = this.contentHeight;
        canvas.drawColor(0);
        for (int i = -25; i < 25; i++) {
            int x = (this.contentWidth * (i + 25)) / 50;
            if (i == 0) {
                lineHeight = this.contentHeight / 2.3f;
            } else if (i % 10 == 0) {
                lineHeight = this.contentHeight / 3.07f;
            } else {
                lineHeight = this.contentHeight / 4.6f;
            }
            if (i % 10 == 0) {
                canvas.drawText(LABELS[(i / 10) + 2], x - 5, (this.contentHeight - lineHeight) - 20.0f, this.littlePaint);
            }
            canvas.drawLine(x, bottom, x, bottom - lineHeight, this.tickPaint);
        }
        if (this.needle != null) {
            this.needle.draw(canvas);
        }
    }
}
