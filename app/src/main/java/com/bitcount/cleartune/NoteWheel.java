package com.bitcount.cleartune;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;

/* loaded from: classes.dex */
public class NoteWheel extends View implements View.OnTouchListener, Runnable {
    private boolean animationEnabled;
    private int cx;
    private int cy;
    private NoteViewDelegate delegate;
    private int frames;
    private boolean inhibitDelegateNotification;
    private boolean isPosted;
    private long lastMoveTime;
    private long lastTime;
    private float[] lines;
    private boolean lockedToNote;
    private float mAngle;
    private boolean mIsMovable;
    private float momentum;
    private String[] note_names;
    private int octave;
    private Paint paint;
    private Paint tickPaint;
    private Paint discPaint;
    private int radius;
    private float spinTargetAngle;
    private long spinTick;
    private boolean spinningTowardTargetNote;
    private long totalTime;
    private float touchAng;
    private boolean touching;
    private int transpositionAngle;
    private float wheelAcceleration;
    private float wheelVelocity;
    public static final String[] STANDARD_NOTE_NAMES = {"A", "B♭", "B", "C", "C♯", "D", "E♭", "E", "F", "F♯", "G", "A♭"};
    private static float ACCELERATION_DURATION = 0.3f;
    private static float WHEEL_ACCELERATION = 2880.0f;
    private static int FRAME_RATE = 25;

    public interface NoteViewDelegate {
        void noteUpdated();
    }

    public NoteWheel(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.lines = new float[480];
        this.frames = 0;
        this.wheelVelocity = 0.0f;
        this.wheelAcceleration = 0.0f;
        this.note_names = STANDARD_NOTE_NAMES;
        this.paint = new Paint();
        this.paint.setColor(0xFFE6EDF3);
        this.tickPaint = new Paint();
        this.tickPaint.setColor(0xFF5B6B7A);
        this.tickPaint.setAntiAlias(true);
        this.discPaint = new Paint();
        this.discPaint.setAntiAlias(true);
        this.paint.setTextSize(38.0f);
        this.paint.setTypeface(Typeface.DEFAULT_BOLD);
        this.paint.setAntiAlias(true);
        this.paint.setStrokeWidth(2.5f);
        this.paint.setTextAlign(Paint.Align.CENTER);
        this.mIsMovable = false;
        this.frames = 0;
        this.lastTime = System.currentTimeMillis();
        this.totalTime = 0L;
        this.octave = 4;
        this.momentum = 0.0f;
        this.touching = false;
        this.lockedToNote = true;
        this.spinningTowardTargetNote = false;
        setOnTouchListener(this);
    }

    private float normalizeAngle(float angle) {
        while (angle < -180.0f) {
            angle += 360.0f;
        }
        while (angle > 180.0f) {
            angle -= 360.0f;
        }
        return angle;
    }

    public void setNoteNames(String[] names) {
        this.note_names = names;
    }

    public void setDelegate(NoteViewDelegate delegate) {
        this.delegate = delegate;
    }

    public void setOctave(int octave) {
        this.octave = octave;
    }

    public void setNote(float note) {
        if (this.animationEnabled) {
            spinToNote(note);
            return;
        }
        float ang = 360.0f - (30.0f * note);
        if (ang < 0.0f) {
            ang += 360.0f;
        } else if (ang >= 360.0f) {
            ang -= 360.0f;
        }
        this.spinningTowardTargetNote = false;
        this.spinTargetAngle = ang;
        this.mAngle = ang;
        invalidate();
    }

    public void setAnimationEnabled(boolean enabled) {
        this.animationEnabled = enabled;
    }

    public void spinToNote(float note) {
        float ang = 360.0f - (30.0f * note);
        if (ang < 0.0f) {
            ang += 360.0f;
        } else if (ang >= 360.0f) {
            ang -= 360.0f;
        }
        this.spinningTowardTargetNote = true;
        this.spinTargetAngle = ang;
        if (!this.isPosted) {
            this.isPosted = true;
            this.spinTick = System.currentTimeMillis();
            postDelayed(this, FRAME_RATE);
        }
    }

    public void setTransposition(int transposition) {
        if (transposition < 0 || transposition >= 12) {
            throw new IllegalArgumentException();
        }
        this.transpositionAngle = transposition * 30;
    }

    public int getNote() {
        float note = Math.round((float) ((this.mAngle * 12.0d) / (-360.0d)));
        if (note >= 12.0f) {
            note -= 12.0f;
        }
        if (note < 0.0f) {
            note += 12.0f;
        }
        return (int) note;
    }

    public float getCentsOff() {
        float note = (float) ((this.mAngle * 12.0d) / (-360.0d));
        if (note >= 12.0f) {
            note -= 12.0f;
        }
        if (note < 0.0f) {
            note += 12.0f;
        }
        if (note > 11.5d) {
            note -= 12.0f;
        }
        int noteInt = Math.round(note);
        return (note - noteInt) * 100.0f;
    }

    public int getOctave() {
        if (this.octave > 9) {
            return 9;
        }
        if (this.octave < 0) {
            return 0;
        }
        return this.octave;
    }

    public void setLockedToNote(boolean lockedToNote) {
        this.lockedToNote = lockedToNote;
        if (lockedToNote) {
            this.spinTargetAngle = (getNote() * (-360.0f)) / 12.0f;
            this.spinningTowardTargetNote = true;
            this.spinTick = System.currentTimeMillis();
            if (this.octave < 0) {
                this.spinTargetAngle = 0.0f;
            }
            if (!this.isPosted) {
                this.isPosted = true;
                postDelayed(this, 1000 / FRAME_RATE);
            }
        }
    }

    private boolean isOutBounds() {
        return (this.octave == 0 && this.mAngle < 15.0f) || this.octave < 0 || (this.octave == 9 && this.mAngle < 30.0f && this.mAngle > 15.0f) || this.octave > 9;
    }

    @Override // android.view.View.OnTouchListener
    public boolean onTouch(View view, MotionEvent e) {
        int action = e.getAction();
        if (this.mIsMovable) {
            this.inhibitDelegateNotification = false;
            if (action == 0) {
                this.touchAng = (float) ((Math.atan2(e.getY() - this.cy, e.getX() - this.cx) * 180.0d) / 3.141592653589793d);
                this.momentum = 0.0f;
                this.lastMoveTime = System.currentTimeMillis();
                this.touching = true;
                return true;
            }
            if (this.mIsMovable && action == 2) {
                float curAngle = (float) ((Math.atan2(e.getY() - this.cy, e.getX() - this.cx) * 180.0d) / 3.141592653589793d);
                long currentMoveTime = System.currentTimeMillis();
                float deltaAng = curAngle - this.touchAng;
                if (isOutBounds()) {
                    deltaAng /= 8.0f;
                }
                adjustAngle(deltaAng);
                this.momentum = ((0.1f * deltaAng) * 1000.0f) / (currentMoveTime - this.lastMoveTime);
                if (this.momentum >= 160.0f) {
                    this.momentum = 160.0f;
                }
                if (this.momentum <= -160.0f) {
                    this.momentum = -160.0f;
                }
                this.touchAng = curAngle;
                this.lastMoveTime = System.currentTimeMillis();
                return true;
            }
            if (action == 1) {
                if (this.momentum < 2.0f && this.momentum > -2.0f && Math.abs(e.getEventTime() - e.getDownTime()) < 150) {
                    this.touchAng = (float) ((Math.atan2(e.getY() - this.cy, e.getX() - this.cx) * 180.0d) / 3.141592653589793d);
                    int note = Math.round((this.mAngle - (this.touchAng + 90.0f)) / (-30.0f));
                    if (note >= 12) {
                        note -= 12;
                    }
                    if (note < 0) {
                        note += 12;
                    }
                    this.spinTargetAngle = note * (-30);
                    this.touching = false;
                    this.spinningTowardTargetNote = true;
                    this.spinTick = System.currentTimeMillis();
                    if (!this.isPosted) {
                        this.isPosted = true;
                        post(this);
                    }
                } else {
                    this.touching = false;
                    this.spinningTowardTargetNote = false;
                    if (!this.isPosted) {
                        this.isPosted = true;
                        post(this);
                    }
                }
                return true;
            }
            try {
                Thread.sleep(30L);
            } catch (InterruptedException e2) {
            }
            return false;
        }
        return true;
    }

    @Override // android.view.View
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        float f;
        float f2;
        int width = r - l;
        int height = b - t;
        int n = 0;
        // Responsive geometry (1.6.0): radius from width, not height, so the
        // wheel keeps its proportions on tall screens. Center sits just
        // below the view; only the top arc of the disc is visible, as before.
        this.radius = (int) (width * 0.78f);
        this.cx = width / 2;
        this.cy = this.radius + (int) (height * 0.04f);
        for (int i = 0; i < 240; i += 2) {
            if (i % 20 == 0) {
                f = this.radius;
                f2 = 6.0f;
            } else if (i % 10 == 0) {
                f = this.radius;
                f2 = 8.6f;
            } else if (i % 5 == 0) {
                f = this.radius;
                f2 = 7.2f;
            } else {
                f = this.radius;
                f2 = 12.0f;
            }
            float len = f / f2;
            this.lines[n] = (((float) Math.sin(((6.283185307179586d * i) / 240.0d) - 3.141592653589793d)) * this.radius) + this.cx;
            this.lines[n + 1] = (((float) Math.cos(((6.283185307179586d * i) / 240.0d) - 3.141592653589793d)) * this.radius) + this.cy;
            this.lines[n + 2] = (((float) Math.sin(((6.283185307179586d * i) / 240.0d) - 3.141592653589793d)) * (this.radius - len)) + this.cx;
            this.lines[n + 3] = (((float) Math.cos(((6.283185307179586d * i) / 240.0d) - 3.141592653589793d)) * (this.radius - len)) + this.cy;
            n += 4;
        }
        this.paint.setColor(0xFFE6EDF3);
        this.paint.setTextSize(width / 9.5f);
        this.tickPaint.setStrokeWidth(Math.max(2.0f, this.radius / 110.0f));
        this.paint.setTypeface(Typeface.DEFAULT_BOLD);
        this.paint.setAntiAlias(true);
        this.paint.setStrokeWidth(height / 86.0f);
        this.paint.setTextAlign(Paint.Align.CENTER);
        invalidate();
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long tick = System.currentTimeMillis();
        float angle = this.mAngle + this.transpositionAngle;
        if (angle < 0.0f) {
            angle += 360.0f;
        } else if (angle >= 360.0f) {
            angle -= 360.0f;
        }
        // Subtle disc behind the top arc of the wheel.
        this.discPaint.setStyle(Paint.Style.FILL);
        this.discPaint.setColor(0xFF171F29);
        canvas.drawCircle(this.cx, this.cy, this.radius, this.discPaint);
        this.discPaint.setStyle(Paint.Style.STROKE);
        this.discPaint.setStrokeWidth(Math.max(2.0f, this.radius / 90.0f));
        this.discPaint.setColor(0xFF2B3A4A);
        canvas.drawCircle(this.cx, this.cy, this.radius, this.discPaint);
        canvas.save();
        canvas.rotate(angle, this.cx, this.cy);
        int startIndex = ((((int) angle) - 60) * 120) / 360;
        int endIndex = ((((int) angle) + 60) * 120) / 360;
        if (startIndex < 0) {
            canvas.drawLines(this.lines, (startIndex + 120) << 2, (-startIndex) << 2, this.tickPaint);
            canvas.drawLines(this.lines, 0, endIndex << 2, this.tickPaint);
        } else if (endIndex >= 120) {
            canvas.drawLines(this.lines, startIndex << 2, (120 - startIndex) << 2, this.tickPaint);
            canvas.drawLines(this.lines, 0, (endIndex - 120) << 2, this.tickPaint);
        } else {
            canvas.drawLines(this.lines, startIndex << 2, (endIndex - startIndex) << 2, this.tickPaint);
        }
        int startIndex2 = ((((int) angle) - 30) * 120) / 360;
        int endIndex2 = ((((int) angle) + 30) * 120) / 360;
        int currentAngle = (int) angle;
        int accumRotation = 0;
        for (int i = 0; i < 12; i++) {
            if (currentAngle > 270 || currentAngle < 90) {
                if (accumRotation != 0) {
                    canvas.rotate(accumRotation, this.cx, this.cy);
                }
                canvas.drawText(this.note_names[i], this.cx, this.cy - (this.radius * 0.72f), this.paint);
                accumRotation = 30;
            } else {
                accumRotation += 30;
            }
            currentAngle += 30;
            if (currentAngle >= 360) {
                currentAngle -= 360;
            }
        }
        canvas.restore();
        long now = System.currentTimeMillis();
        this.totalTime += now - tick;
        this.frames++;
        if (now - this.lastTime > 3000) {
            this.lastTime = now;
            this.totalTime = 0L;
            this.frames = 0;
        }
    }

    private void adjustAngle(float amount) {
        float oldAng = this.mAngle;
        float newAng = this.mAngle + amount;
        if (oldAng > 15.0f && newAng <= 15.0f) {
            this.octave++;
        } else if ((oldAng <= 15.0f && newAng > 15.0f) || (oldAng < 360.0f && newAng > 375.0f)) {
            this.octave--;
        }
        if (newAng < 0.0f) {
            this.mAngle = newAng + 360.0f;
        } else if (newAng >= 360.0f) {
            this.mAngle = newAng - 360.0f;
        } else {
            this.mAngle = newAng;
        }
        if (!this.inhibitDelegateNotification) {
            this.delegate.noteUpdated();
        }
        invalidate();
    }

    public void setMovable(boolean b) {
        this.mIsMovable = b;
    }

    @Override // java.lang.Runnable
    public void run() {
        if (this.touching) {
            this.isPosted = false;
            return;
        }
        boolean reschedule = true;
        if (this.spinningTowardTargetNote) {
            float fullDifference = normalizeAngle(this.spinTargetAngle - this.mAngle);
            float direction = Math.signum(fullDifference);
            long now = System.currentTimeMillis();
            float dt = (now - this.spinTick) / 1000.0f;
            this.spinTick = now;
            float decelResult = (this.wheelVelocity * ACCELERATION_DURATION) + ((((WHEEL_ACCELERATION * (-direction)) * ACCELERATION_DURATION) * ACCELERATION_DURATION) / 2.0f);
            float accelResult = (this.wheelVelocity * ACCELERATION_DURATION) + ((((WHEEL_ACCELERATION * direction) * ACCELERATION_DURATION) * ACCELERATION_DURATION) / 2.0f);
            if (Math.signum(decelResult) == direction && Math.signum(accelResult) == direction && Math.abs(decelResult) > Math.abs(fullDifference)) {
                this.wheelAcceleration = WHEEL_ACCELERATION * (-direction);
            } else {
                this.wheelAcceleration = WHEEL_ACCELERATION * direction;
            }
            this.wheelVelocity += this.wheelAcceleration * dt;
            if (Math.abs(this.wheelVelocity * dt) > Math.abs(fullDifference)) {
                adjustAngle(fullDifference);
                this.wheelVelocity = 0.0f;
                this.spinningTowardTargetNote = false;
                if (this.octave > 9) {
                    this.octave = 9;
                } else if (this.octave < 0) {
                    this.octave = 0;
                }
                this.momentum = 0.0f;
                reschedule = false;
            } else {
                adjustAngle(this.wheelVelocity * dt);
            }
        } else {
            boolean outBounds = isOutBounds();
            Log.d("WHEEL", "momentum=" + this.momentum);
            if (outBounds) {
                if (this.momentum > 15.0f) {
                    this.momentum = 15.0f;
                }
                this.momentum /= 8.0f;
            }
            adjustAngle(this.momentum);
            this.momentum = (float) (this.momentum * 0.7d);
            if (Math.abs(this.momentum) < 5.0f && (this.lockedToNote || outBounds)) {
                this.spinTargetAngle = (getNote() * (-360.0f)) / 12.0f;
                this.spinningTowardTargetNote = true;
                this.spinTick = System.currentTimeMillis();
                if (outBounds) {
                    if (this.octave >= 9) {
                        this.spinTargetAngle = 30.0f;
                    } else {
                        this.spinTargetAngle = 0.0f;
                    }
                }
            } else if (Math.abs(this.momentum) < 0.1f) {
                this.momentum = 0.0f;
                reschedule = false;
            }
        }
        if (reschedule) {
            postDelayed(this, 1000 / FRAME_RATE);
        } else {
            this.isPosted = false;
        }
    }
}
