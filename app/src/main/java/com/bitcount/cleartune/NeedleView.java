package com.bitcount.cleartune;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

/* loaded from: classes.dex */
public class NeedleView extends View implements Runnable {
    private boolean animationEnabled;
    private long animationTick;
    private float animationValue;
    private int contentHeight;
    private int contentWidth;
    private Bitmap dial;
    private boolean dialDirty = true;
    private boolean isPosted;
    private int needleAlpha;
    private float needleAcceleration;
    private float needleCenter;
    private float needleVelocity;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float targetValue;
    private float value;
    private static float ACCELERATION_DURATION = 0.3f;
    private static float NEEDLE_ACCELERATION = 200.0f;
    private static int FRAME_RATE = 25;

    public NeedleView(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.needleAlpha = 255;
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
            this.needleCenter = calculateNeedlePos(this.animationValue);
            this.dialDirty = true;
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
        if (this.dialDirty || this.dial == null) {
            if (this.dial != null) {
                this.dial.recycle();
            }
            this.dial = renderDial();
            this.dialDirty = false;
        }
        canvas.drawBitmap(this.dial, 0, 0, null);

        // Physical needle: tapered, pivoting below the dial, with a
        // counterweight tail and a soft shadow on the dial face. Fades
        // with signal confidence via needleAlpha, as before.
        float w = this.contentWidth;
        float h = this.contentHeight;
        float density = getResources().getDisplayMetrics().density;
        float pivotX = w / 2f;
        float pivotY = h * 1.92f;
        float angleDeg = (this.animationValue / 25f) * maxAngleDeg();
        double a = Math.toRadians(angleDeg);
        float sin = (float) Math.sin(a);
        float cos = (float) Math.cos(a);
        float tipLen = h * 1.80f;
        float tailLen = h * 0.55f;
        float tipX = pivotX + sin * tipLen;
        float tipY = pivotY - cos * tipLen;
        float tailX = pivotX - sin * tailLen;
        float tailY = pivotY + cos * tailLen;
        float halfW = Math.max(2.2f * density, h / 55f);
        // Perpendicular for the taper.
        float px = cos * halfW;
        float py = sin * halfW;

        Paint p = this.paint;
        p.setStyle(Paint.Style.FILL);
        // Shadow, offset down-right on the face.
        Path shadow = new Path();
        shadow.moveTo(tipX + 3f * density, tipY + 4f * density);
        shadow.lineTo(pivotX + px + 3f * density, pivotY + py + 4f * density);
        shadow.lineTo(tailX + 3f * density, tailY + 4f * density);
        shadow.lineTo(pivotX - px + 3f * density, pivotY - py + 4f * density);
        shadow.close();
        p.setColor(0x2E000000);
        p.setAlpha(Math.min(this.needleAlpha, 90));
        canvas.drawPath(shadow, p);

        // Needle body: blued black steel with a red tip section.
        Path needle = new Path();
        needle.moveTo(tipX, tipY);
        needle.lineTo(pivotX + px, pivotY + py);
        needle.lineTo(tailX, tailY);
        needle.lineTo(pivotX - px, pivotY - py);
        needle.close();
        p.setColor(0xFF1C1E22);
        p.setAlpha(this.needleAlpha);
        canvas.drawPath(needle, p);
        float redFrom = 0.82f;
        float rx = pivotX + sin * tipLen * redFrom;
        float ry = pivotY - cos * tipLen * redFrom;
        Path redTip = new Path();
        redTip.moveTo(tipX, tipY);
        redTip.lineTo(rx + px * (1f - redFrom), ry + py * (1f - redFrom));
        redTip.lineTo(rx - px * (1f - redFrom), ry - py * (1f - redFrom));
        redTip.close();
        p.setColor(0xFFB02A1E);
        p.setAlpha(this.needleAlpha);
        canvas.drawPath(redTip, p);
        p.setAlpha(255);

        // Pivot housing hinted at the bottom lip of the dial.
        float housingR = h * 0.11f;
        p.setShader(new RadialGradient(pivotX, h - housingR * 0.25f, housingR * 1.4f,
                new int[]{0xFF565E66, 0xFF23262B},
                null, Shader.TileMode.CLAMP));
        canvas.drawCircle(pivotX, h + housingR * 0.55f, housingR, p);
        p.setShader(null);

        // Glass: diagonal highlight sweep + top sheen, over the needle.
        p.setShader(new LinearGradient(0, 0, w * 0.75f, h,
                new int[]{0x2EFFFFFF, 0x08FFFFFF, 0x00FFFFFF, 0x14FFFFFF},
                new float[]{0f, 0.35f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(new RectF(0, 0, w, h), 16f * density, 16f * density, p);
        p.setShader(new LinearGradient(0, 0, 0, h * 0.30f,
                new int[]{0x24FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(new RectF(0, 0, w, h * 0.30f), 16f * density, 16f * density, p);
        p.setShader(null);
    }

    /** Half-angle of the scale: ±25 cents reaches near the dial edges. */
    private float maxAngleDeg() {
        float w = this.contentWidth;
        float h = this.contentHeight;
        float reach = (w / 2f) - h * 0.16f;
        double s = reach / (h * 1.80f);
        if (s > 0.92) {
            s = 0.92;
        }
        return (float) Math.toDegrees(Math.asin(s));
    }

    /**
     * Static meter face, rendered once per size: steel bezel with screws,
     * cream printed dial, arc tick scale with red/green zones and labels.
     */
    private Bitmap renderDial() {
        int w = Math.max(16, this.contentWidth);
        int h = Math.max(16, this.contentHeight);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = this.paint;
        float density = getResources().getDisplayMetrics().density;

        // Bezel: machined steel frame.
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{0xFF565E66, 0xFF33383F, 0xFF1D2025},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(0, 0, w, h), 16f * density, 16f * density, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(density);
        p.setColor(0xFF0B0C0E);
        c.drawRoundRect(new RectF(density / 2, density / 2, w - density / 2, h - density / 2),
                16f * density, 16f * density, p);
        p.setColor(0x40FFFFFF);
        c.drawRoundRect(new RectF(density * 1.5f, density * 1.5f,
                        w - density * 1.5f, h - density * 1.5f),
                15f * density, 15f * density, p);

        // Cream dial face, inset with a shadowed lip.
        float inset = 9f * density;
        RectF face = new RectF(inset, inset, w - inset, h - inset);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, inset, 0, h - inset,
                new int[]{0xFFF8F0DC, 0xFFF1E3C2, 0xFFE4D2A6},
                new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(face, 11f * density, 11f * density, p);
        p.setShader(new RadialGradient(w / 2f, h * 0.35f, w * 0.72f,
                new int[]{0x00FFFFFF, 0x2E7A5A14},
                new float[]{0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(face, 11f * density, 11f * density, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f * density);
        p.setColor(0xFF14161A);
        c.drawRoundRect(face, 11f * density, 11f * density, p);
        p.setStrokeWidth(density);
        p.setColor(0x33FFFFFF);
        c.drawRoundRect(new RectF(inset + density, inset + density,
                        w - inset - density, h - inset - density),
                10f * density, 10f * density, p);

        float pivotX = w / 2f;
        float pivotY = h * 1.92f;
        float maxAng = maxAngleDeg();

        // Printed zones along the scale arc: green in-tune, red extremes.
        drawZone(c, pivotX, pivotY, h * 1.735f, -3f, 3f, maxAng, 0xFF2E7D32,
                Math.max(3f * density, h / 34f));
        drawZone(c, pivotX, pivotY, h * 1.735f, -25f, -20f, maxAng, 0xFFB02A1E,
                Math.max(3f * density, h / 34f));
        drawZone(c, pivotX, pivotY, h * 1.735f, 20f, 25f, maxAng, 0xFFB02A1E,
                Math.max(3f * density, h / 34f));

        // Ticks: every cent, longer at 5/10, longest red center line.
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.BUTT);
        for (int i = -25; i <= 25; i++) {
            double a = Math.toRadians((i / 25f) * maxAng);
            float sin = (float) Math.sin(a);
            float cos = (float) Math.cos(a);
            float outer = h * 1.80f;
            float len;
            if (i == 0) {
                len = h * 0.30f;
                p.setStrokeWidth(Math.max(2.6f * density, h / 42f));
                p.setColor(0xFFB02A1E);
            } else if (i % 10 == 0) {
                len = h * 0.20f;
                p.setStrokeWidth(Math.max(2.2f * density, h / 52f));
                p.setColor(0xFF33270F);
            } else if (i % 5 == 0) {
                len = h * 0.14f;
                p.setStrokeWidth(Math.max(1.6f * density, h / 70f));
                p.setColor(0xFF4A3A18);
            } else {
                len = h * 0.09f;
                p.setStrokeWidth(Math.max(1.1f * density, h / 110f));
                p.setColor(0xFF6B5626);
            }
            float inner = outer - len;
            c.drawLine(pivotX + sin * inner, pivotY - cos * inner,
                    pivotX + sin * outer, pivotY - cos * outer, p);
        }

        // Scale labels, upright along the arc.
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        p.setTextSize(h / 7.4f);
        p.setColor(0xFF33270F);
        for (int i = -20; i <= 20; i += 10) {
            double a = Math.toRadians((i / 25f) * maxAng);
            float labelR = h * 1.47f;
            float lx = pivotX + (float) Math.sin(a) * labelR;
            float ly = pivotY - (float) Math.cos(a) * labelR + h / 18f;
            String label = i == 0 ? "0" : (i > 0 ? "+" + i : "" + i);
            c.drawText(label, lx, ly, p);
        }

        // Printed dial legends.
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        p.setTextSize(h / 9.5f);
        p.setLetterSpacing(0.32f);
        p.setColor(0xFF6B5626);
        c.drawText("CENTS", pivotX, h * 0.68f, p);
        p.setTextSize(h / 13f);
        p.setLetterSpacing(0.22f);
        p.setColor(0xFF8A743F);
        c.drawText("CLEARTUNE", pivotX, h * 0.845f, p);
        p.setLetterSpacing(0f);

        // Bezel screws.
        float screwInset = 13f * density;
        drawBezelScrew(c, screwInset, screwInset, 4.5f * density, 30f, density);
        drawBezelScrew(c, w - screwInset, screwInset, 4.5f * density, -52f, density);
        drawBezelScrew(c, screwInset, h - screwInset, 4.5f * density, 83f, density);
        drawBezelScrew(c, w - screwInset, h - screwInset, 4.5f * density, -18f, density);
        return bmp;
    }

    private void drawZone(Canvas c, float pivotX, float pivotY, float radius,
                          float fromCents, float toCents, float maxAng,
                          int color, float strokeWidth) {
        Paint p = this.paint;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(strokeWidth);
        p.setColor(color);
        RectF oval = new RectF(pivotX - radius, pivotY - radius,
                pivotX + radius, pivotY + radius);
        float start = -90f + (fromCents / 25f) * maxAng;
        float sweep = ((toCents - fromCents) / 25f) * maxAng;
        c.drawArc(oval, start, sweep, false, p);
    }

    private void drawBezelScrew(Canvas c, float cx, float cy, float r,
                                float slotAngle, float density) {
        Paint p = this.paint;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx - r * 0.35f, cy - r * 0.35f, r * 1.5f,
                new int[]{0xFFD7DCE2, 0xFF8A929C, 0xFF4A5058},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);
        p.setShader(null);
        double a = Math.toRadians(slotAngle);
        float dx = (float) Math.cos(a) * r * 0.75f;
        float dy = (float) Math.sin(a) * r * 0.75f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1.2f * density, r * 0.3f));
        p.setColor(0xFF23262B);
        c.drawLine(cx - dx, cy - dy, cx + dx, cy + dy, p);
    }
}
