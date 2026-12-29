package com.bitcount.cleartune;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/* loaded from: classes.dex */
public class OctaveView extends View implements View.OnTouchListener {
    private static final String[] NUMBERS = {"0", "1", "2", "3", "4", "5", "6", "7", "8", "9"};
    private OctaveDelegate delegate;
    private float mFreq;
    private String mFreqString;
    private int mOctave;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public interface OctaveDelegate {
        void octaveUpdated();
    }

    public OctaveView(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.mOctave = 3;
        this.mFreqString = "440.0 Hz";
        setOnTouchListener(this);
    }

    public void setOctave(int octave) {
        if (this.mOctave != octave) {
            this.mOctave = octave;
            invalidate();
        }
    }

    public void setFrequency(float freq) {
        if (this.mFreq != freq) {
            this.mFreq = freq;
            this.mFreqString = String.format("%#.1f Hz", Float.valueOf(freq));
            invalidate();
        }
    }

    @Override // android.view.View.OnTouchListener
    public boolean onTouch(View v, MotionEvent e) {
        int action = e.getAction();
        int height = getHeight();
        int width = getWidth();
        if (action == 0 || action == 2) {
            float y = e.getY();
            if (y > height / 6 && y < height - (height / 6)) {
                int octave = (((int) e.getX()) * 10) / width;
                if (this.mOctave != octave) {
                    this.mOctave = octave;
                    invalidate();
                    if (this.delegate != null) {
                        this.delegate.octaveUpdated();
                    }
                }
                return true;
            }
        }
        return false;
    }

    public void setDelegate(OctaveDelegate delegate) {
        this.delegate = delegate;
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        int width = getWidth();
        int height = getHeight();
        super.onDraw(canvas);
        Paint p = this.paint;
        float density = getResources().getDisplayMetrics().density;

        // Bakelite selector plate in a steel bezel, matching the meter.
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, height,
                new int[]{0xFF565E66, 0xFF33383F, 0xFF1D2025},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(new RectF(0, 0, width, height), 16f * density, 16f * density, p);
        float inset = 9f * density;
        RectF face = new RectF(inset, inset, width - inset, height - inset);
        p.setShader(new LinearGradient(0, inset, 0, height - inset,
                new int[]{0xFF2E2620, 0xFF211B16, 0xFF171310},
                new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(face, 11f * density, 11f * density, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f * density);
        p.setColor(0xFF0B0C0E);
        canvas.drawRoundRect(face, 11f * density, 11f * density, p);
        p.setStrokeWidth(density);
        p.setColor(0x2EFFFFFF);
        canvas.drawRoundRect(new RectF(inset + density, inset + density,
                        width - inset - density, height - inset - density),
                10f * density, 10f * density, p);

        // Engraved legend.
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        p.setTextSize(height / 8.5f);
        p.setLetterSpacing(0.34f);
        p.setColor(0xFFC9B88A);
        canvas.drawText("OCTAVE", width / 2f, height * 0.175f, p);
        p.setLetterSpacing(0f);

        // Row of ten machined push-buttons; selected key is pressed in
        // and backlit amber with a pilot lamp above it.
        int boxWidth = width / 10;
        float keyW = boxWidth * 0.80f;
        float keyH = height * 0.34f;
        float keyTop = height * 0.325f;
        float lampY = height * 0.275f;
        p.setTextSize(height / 5.2f);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        for (int i = 0; i < 10; i++) {
            float cx = i * boxWidth + boxWidth / 2f;
            boolean selected = this.mOctave == i;
            RectF key = new RectF(cx - keyW / 2f, keyTop, cx + keyW / 2f, keyTop + keyH);
            float rad = 7f * density;

            // Pilot lamp.
            if (selected) {
                p.setShader(new RadialGradient(cx, lampY, 7f * density,
                        new int[]{0x66FFB340, 0x00FFB340}, null, Shader.TileMode.CLAMP));
                canvas.drawCircle(cx, lampY, 7f * density, p);
                p.setShader(new RadialGradient(cx - density, lampY - density, 4f * density,
                        new int[]{0xFFFFE9A8, 0xFFFFB340, 0xFFB96A00},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            } else {
                p.setShader(new RadialGradient(cx - density, lampY - density, 4f * density,
                        new int[]{0xFF6B5A34, 0xFF3A2F1A},
                        null, Shader.TileMode.CLAMP));
            }
            p.setStyle(Paint.Style.FILL);
            canvas.drawCircle(cx, lampY, 3.2f * density, p);
            p.setShader(null);

            // Key shadow / pressed offset.
            p.setColor(0x66000000);
            float drop = selected ? 1f * density : 3f * density;
            canvas.drawRoundRect(new RectF(key.left, key.top + drop, key.right, key.bottom + drop),
                    rad, rad, p);
            // Key cap.
            if (selected) {
                p.setShader(new LinearGradient(0, key.top, 0, key.bottom,
                        new int[]{0xFFB96A00, 0xFFE08A1E, 0xFFFFC46B},
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            } else {
                p.setShader(new LinearGradient(0, key.top, 0, key.bottom,
                        new int[]{0xFF6A727C, 0xFF454C54, 0xFF2C3138},
                        new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            }
            canvas.drawRoundRect(key, rad, rad, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(density);
            p.setColor(0xFF0B0C0E);
            canvas.drawRoundRect(key, rad, rad, p);
            if (!selected) {
                // Top edge highlight on the raised key.
                p.setColor(0x59FFFFFF);
                canvas.drawLine(key.left + rad * 0.6f, key.top + density,
                        key.right - rad * 0.6f, key.top + density, p);
            }
            // Engraved numeral.
            p.setStyle(Paint.Style.FILL);
            float textY = keyTop + keyH / 2f + height / 15f;
            if (selected) {
                p.setColor(0xFF3A2403);
                canvas.drawText(NUMBERS[i], cx, textY, p);
            } else {
                p.setColor(0x66000000);
                canvas.drawText(NUMBERS[i], cx, textY + density, p);
                p.setColor(0xFFF3E9D2);
                canvas.drawText(NUMBERS[i], cx, textY, p);
            }
        }

        // Frequency readout, amber LED style.
        p.setTypeface(Typeface.MONOSPACE);
        p.setTextSize(height / 6.4f);
        p.setColor(0xFFFFC46B);
        p.setShadowLayer(6f * density, 0, 0, 0x99FFB340);
        canvas.drawText(this.mFreqString, width / 2f, height * 0.885f, p);
        p.clearShadowLayer();

        // Bezel screws.
        float screwInset = 13f * density;
        drawScrew(canvas, screwInset, screwInset, 4.5f * density, 44f, density);
        drawScrew(canvas, width - screwInset, screwInset, 4.5f * density, -27f, density);
        drawScrew(canvas, screwInset, height - screwInset, 4.5f * density, 68f, density);
        drawScrew(canvas, width - screwInset, height - screwInset, 4.5f * density, -59f, density);
    }

    private void drawScrew(Canvas c, float cx, float cy, float r,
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

    public int getOctave() {
        return this.mOctave;
    }
}
