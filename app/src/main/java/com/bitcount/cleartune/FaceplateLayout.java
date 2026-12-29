package com.bitcount.cleartune;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.widget.LinearLayout;

import java.util.Random;

/**
 * Root layout styled as a machined instrument faceplate (1.7.0):
 * brushed gunmetal panel, beveled edge, corner screws, soft vignette.
 * The static panel is rendered once per size into a cached bitmap;
 * children draw on top as usual.
 */
public class FaceplateLayout extends LinearLayout {
    private Bitmap panel;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public FaceplateLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (panel != null) {
            panel.recycle();
            panel = null;
        }
        if (w > 0 && h > 0) {
            panel = renderPanel(w, h);
        }
    }

    private Bitmap renderPanel(int w, int h) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = paint;

        // Gunmetal base, lighter at top as if lit from above.
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{0xFF3B4149, 0xFF2B2F36, 0xFF1D2025, 0xFF14161A},
                new float[]{0f, 0.35f, 0.75f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);

        // Vertical brushing: many faint 1px strokes, seeded for stability.
        Random rnd = new Random(1234567L);
        p.setStrokeWidth(1f);
        for (int i = 0; i < w * 2; i++) {
            float x = rnd.nextFloat() * w;
            float y0 = rnd.nextFloat() * h * 0.4f;
            float len = h * (0.25f + rnd.nextFloat() * 0.75f);
            int alpha = 2 + rnd.nextInt(8);
            p.setColor(rnd.nextBoolean()
                    ? (alpha << 24) | 0xFFFFFF
                    : (alpha << 24) | 0x000000);
            c.drawLine(x, y0, x, Math.min(h, y0 + len), p);
        }

        // Warm pilot-light glow washing down from the top.
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(w / 2f, -h * 0.25f, h * 0.85f,
                new int[]{0x1FFFB340, 0x00FFB340},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);

        // Vignette.
        p.setShader(new RadialGradient(w / 2f, h / 2f, Math.max(w, h) * 0.75f,
                new int[]{0x00000000, 0x59000000},
                new float[]{0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);

        // Beveled edge: dark outer line, light inner line.
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(2f));
        p.setColor(0xFF0B0C0E);
        c.drawRect(dp(1f), dp(1f), w - dp(1f), h - dp(1f), p);
        p.setStrokeWidth(dp(1f));
        p.setColor(0x38FFFFFF);
        c.drawRect(dp(2.5f), dp(2.5f), w - dp(2.5f), h - dp(2.5f), p);

        // Corner screws.
        float inset = dp(13f);
        drawScrew(c, inset, inset, dp(7f), 24f);
        drawScrew(c, w - inset, inset, dp(7f), -38f);
        drawScrew(c, inset, h - inset, dp(7f), 71f);
        drawScrew(c, w - inset, h - inset, dp(7f), -12f);
        return bmp;
    }

    private void drawScrew(Canvas c, float cx, float cy, float r, float slotAngle) {
        Paint p = paint;
        // Drop shadow.
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        p.setColor(0x66000000);
        c.drawCircle(cx, cy + dp(1.5f), r, p);
        // Steel head.
        p.setShader(new RadialGradient(cx - r * 0.35f, cy - r * 0.35f, r * 1.5f,
                new int[]{0xFFD7DCE2, 0xFF8A929C, 0xFF4A5058},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1f));
        p.setColor(0xFF23262B);
        c.drawCircle(cx, cy, r, p);
        // Slot.
        double a = Math.toRadians(slotAngle);
        float dx = (float) Math.cos(a) * r * 0.78f;
        float dy = (float) Math.sin(a) * r * 0.78f;
        p.setStrokeWidth(dp(2f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFF2A2E34);
        c.drawLine(cx - dx, cy - dy, cx + dx, cy + dy, p);
        p.setColor(0x40FFFFFF);
        c.drawLine(cx - dx, cy - dy + dp(1f), cx + dx, cy + dy + dp(1f), p);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (panel != null) {
            canvas.drawBitmap(panel, 0, 0, null);
        }
        super.onDraw(canvas);
    }
}
