package com.bitcount.cleartune;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/* loaded from: classes.dex */
public class OctaveView extends View implements View.OnTouchListener {
    private static final String[] NUMBERS = {"0", "1", "2", "3", "4", "5", "6", "7", "8", "9"};
    private Paint bigTextPaint;
    private OctaveDelegate delegate;
    private int mBigFontOffsetY;
    private int mFontOffsetY;
    private float mFreq;
    private String mFreqString;
    private int mOctave;
    private Paint paint;

    public interface OctaveDelegate {
        void octaveUpdated();
    }

    public OctaveView(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.paint = new Paint();
        this.paint.setAntiAlias(true);
        this.paint.setColor(0xFF9FB0C0);
        this.paint.setStrokeWidth(2.0f);
        this.paint.setTypeface(Typeface.DEFAULT_BOLD);
        this.paint.setStyle(Paint.Style.FILL);
        this.paint.setTextAlign(Paint.Align.CENTER);
        this.bigTextPaint = new Paint();
        this.bigTextPaint.setAntiAlias(true);
        this.bigTextPaint.setColor(0xFFF2F6F9);
        this.bigTextPaint.setTypeface(Typeface.DEFAULT_BOLD);
        this.bigTextPaint.setStyle(Paint.Style.FILL);
        this.bigTextPaint.setTextAlign(Paint.Align.CENTER);
        this.bigTextPaint.setTextSize(16.0f);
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
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (changed) {
            int height = bottom - top;
            this.paint.setTextSize(height / 4.6f);
            this.paint.setStrokeWidth(Math.max(2.0f, height / 55.0f));
            this.bigTextPaint.setTextSize(height / 4.4f);
            Paint.FontMetrics metrics = this.paint.getFontMetrics();
            this.mFontOffsetY = (int) ((-metrics.ascent) / 2.0f);
            Paint.FontMetrics metrics2 = this.bigTextPaint.getFontMetrics();
            this.mBigFontOffsetY = (int) ((-metrics2.ascent) / 2.0f);
        }
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        int width = getWidth();
        int height = getHeight();
        int vertCenter = height / 2;
        int rad = (width / 14) / 2;
        int boxWidth = width / 10;
        int halfBoxWidth = boxWidth / 2;
        super.onDraw(canvas);
        canvas.drawColor(0);
        for (int i = 0; i < 10; i++) {
            int x = (i * boxWidth) + halfBoxWidth;
            if (this.mOctave == i) {
                this.paint.setStyle(Paint.Style.FILL);
                this.paint.setColor(0xFF2DD4BF);
                canvas.drawCircle(x, vertCenter, rad, this.paint);
                this.paint.setColor(0xFF05302A);
                canvas.drawText(NUMBERS[i], x, this.mFontOffsetY + vertCenter, this.paint);
            } else {
                this.paint.setStyle(Paint.Style.STROKE);
                this.paint.setColor(0xFF46586A);
                canvas.drawCircle(x, vertCenter, rad, this.paint);
                this.paint.setStyle(Paint.Style.FILL);
                this.paint.setColor(0xFF9FB0C0);
                canvas.drawText(NUMBERS[i], x, this.mFontOffsetY + vertCenter, this.paint);
            }
        }
        this.bigTextPaint.setColor(0xFF2DD4BF);
        canvas.drawText(this.mFreqString, width / 2, (height - (height / 4)) + this.mBigFontOffsetY, this.bigTextPaint);
        this.bigTextPaint.setColor(0xFF9FB0C0);
        canvas.drawText("Octave", width / 2, (height / 5) + this.mBigFontOffsetY, this.bigTextPaint);
    }

    public int getOctave() {
        return this.mOctave;
    }
}
