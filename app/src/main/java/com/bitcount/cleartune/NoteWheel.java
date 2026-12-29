package com.bitcount.cleartune;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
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
    private Bitmap disc;
    private boolean discDirty = true;
    private boolean inhibitDelegateNotification;
    private boolean isPosted;
    private long lastMoveTime;
    private boolean lockedToNote;
    private float mAngle;
    private boolean mIsMovable;
    private float momentum;
    private String[] note_names;
    private int octave;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int radius;
    private float spinTargetAngle;
    private long spinTick;
    private boolean spinningTowardTargetNote;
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
        this.wheelVelocity = 0.0f;
        this.wheelAcceleration = 0.0f;
        this.note_names = STANDARD_NOTE_NAMES;
        this.mIsMovable = false;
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
        this.discDirty = true;
        invalidate();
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
        int width = r - l;
        int height = b - t;
        // Skeuomorphic geometry (1.7.0): a large machined disc whose center
        // (and hub) sits below the view, so only the top arc shows above
        // the panel cutout, notes engraved around the outer edge.
        this.radius = (int) (width * 0.80f);
        this.cx = width / 2;
        this.cy = this.radius + (int) (height * 0.04f);
        this.discDirty = true;
        invalidate();
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float angle = this.mAngle + this.transpositionAngle;
        if (angle < 0.0f) {
            angle += 360.0f;
        } else if (angle >= 360.0f) {
            angle -= 360.0f;
        }
        if (this.discDirty || this.disc == null) {
            if (this.disc != null) {
                this.disc.recycle();
            }
            this.disc = renderDisc();
            this.discDirty = false;
        }
        int w = getWidth();
        int h = getHeight();
        Paint p = this.paint;
        float density = getResources().getDisplayMetrics().density;

        // Panel cutout the disc rises through: dark slot with inner shadow.
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{0xFF0A0B0D, 0xFF14161A}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(new RectF(0, 0, w, h), 18f * density, 18f * density, p);
        p.setShader(null);

        // The brass disc itself (cached bitmap, rotated as one rigid body).
        canvas.save();
        canvas.clipRect(0, 0, w, h);
        canvas.rotate(angle, this.cx, this.cy);
        canvas.drawBitmap(this.disc, this.cx - this.radius, this.cy - this.radius, null);
        canvas.restore();

        // Fixed index line at top center, printed on the cutout glass edge:
        // red enamel line with a cream keyline, pointing into the note band.
        float topY = this.cy - this.radius;
        float indexBottom = this.cy - this.radius * 0.90f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(7f * density);
        p.setColor(0xFFF3E9D2);
        canvas.drawLine(this.cx, topY + 2f * density, this.cx, indexBottom, p);
        p.setStrokeWidth(3.5f * density);
        p.setColor(0xFFB02A1E);
        canvas.drawLine(this.cx, topY + 2f * density, this.cx, indexBottom, p);

        // Slot shadows: disc disappearing into the panel at sides/bottom,
        // plus a soft top light on the rim.
        p.setStyle(Paint.Style.FILL);
        float shadowW = w * 0.10f;
        p.setShader(new LinearGradient(0, 0, shadowW, 0,
                new int[]{0x73000000, 0x00000000}, null, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, shadowW, h, p);
        p.setShader(new LinearGradient(w, 0, w - shadowW, 0,
                new int[]{0x73000000, 0x00000000}, null, Shader.TileMode.CLAMP));
        canvas.drawRect(w - shadowW, 0, w, h, p);
        float shadowH = h * 0.22f;
        p.setShader(new LinearGradient(0, h, 0, h - shadowH,
                new int[]{0x8C000000, 0x00000000}, null, Shader.TileMode.CLAMP));
        canvas.drawRect(0, h - shadowH, w, h, p);
        p.setShader(null);
        // Cutout bevel: light line along the bottom lip, dark along the top.
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f * density);
        p.setColor(0x40FFFFFF);
        canvas.drawRoundRect(new RectF(density, density, w - density, h - density),
                18f * density, 18f * density, p);
        p.setColor(0xFF000000);
        canvas.drawRoundRect(new RectF(0, 0, w, h), 18f * density, 18f * density, p);
    }

    /**
     * Renders the full machined-brass disc once per size/note-name change:
     * knurled rim, sweep-gradient sheen, concentric turning marks, engraved
     * note letters around the outer edge, tick ring, face screws and hub.
     * Rotation then just draws this bitmap, so per-frame cost is one
     * hardware-accelerated bitmap draw.
     */
    private Bitmap renderDisc() {
        int r = Math.max(16, this.radius);
        Bitmap bmp = Bitmap.createBitmap(r * 2, r * 2, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = this.paint;
        float density = getResources().getDisplayMetrics().density;

        // Disc body: brass with a machined sweep sheen.
        p.setStyle(Paint.Style.FILL);
        p.setShader(new SweepGradient(r, r,
                new int[]{0xFF8A6414, 0xFFE3BC5E, 0xFF9A7018, 0xFFF0D488,
                        0xFF7A5510, 0xFFD9AE4A, 0xFF8A6414},
                new float[]{0f, 0.16f, 0.34f, 0.52f, 0.70f, 0.87f, 1f}));
        c.drawCircle(r, r, r, p);
        // Radial shading: bright heart, darkening toward the rim.
        p.setShader(new RadialGradient(r, r, r,
                new int[]{0x33FFF6D8, 0x00000000, 0x59000000},
                new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(r, r, r, p);
        p.setShader(null);

        // Concentric lathe-turning marks.
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, density * 0.7f));
        for (float rr = r * 0.24f; rr < r * 0.94f; rr += Math.max(3f, r / 110f)) {
            p.setColor(((int) (rr / Math.max(3f, r / 110f)) % 2 == 0)
                    ? 0x14000000 : 0x14FFFFFF);
            c.drawCircle(r, r, rr, p);
        }

        // Knurled rim: dense radial grooves in the outer band.
        p.setStrokeCap(Paint.Cap.BUTT);
        for (int i = 0; i < 240; i++) {
            double a = Math.toRadians(i * 1.5);
            float sin = (float) Math.sin(a);
            float cos = (float) Math.cos(a);
            p.setStrokeWidth(Math.max(1.2f, r / 200f));
            p.setColor(i % 2 == 0 ? 0x66000000 : 0x4DFFF2CC);
            c.drawLine(r + sin * r * 0.945f, r - cos * r * 0.945f,
                    r + sin * r * 0.998f, r - cos * r * 0.998f, p);
        }
        // Rim edge lines.
        p.setStrokeWidth(Math.max(1.5f, density));
        p.setColor(0xFF4A3408);
        c.drawCircle(r, r, r - density, p);
        p.setColor(0x66FFF2CC);
        c.drawCircle(r, r, r * 0.942f, p);

        // Engraved groove circles bounding the note band.
        drawGroove(c, r, r * 0.925f, density);
        drawGroove(c, r, r * 0.765f, density);

        // Tick ring inside the note band: 120 ticks (10 per semitone),
        // long at each note, medium at the half-semitone.
        for (int i = 0; i < 120; i++) {
            double a = Math.toRadians(i * 3.0);
            float sin = (float) Math.sin(a);
            float cos = (float) Math.cos(a);
            float outer = r * 0.758f;
            float len;
            if (i % 10 == 0) {
                len = r * 0.075f;
                p.setStrokeWidth(Math.max(2.2f, r / 130f));
            } else if (i % 5 == 0) {
                len = r * 0.052f;
                p.setStrokeWidth(Math.max(1.6f, r / 180f));
            } else {
                len = r * 0.034f;
                p.setStrokeWidth(Math.max(1.2f, r / 240f));
            }
            float inner = outer - len;
            // Engraving highlight, then the dark cut.
            p.setColor(0x59FFF2CC);
            c.drawLine(r + sin * inner, r - cos * inner + density,
                    r + sin * outer, r - cos * outer + density, p);
            p.setColor(0xE63A2806);
            c.drawLine(r + sin * inner, r - cos * inner,
                    r + sin * outer, r - cos * outer, p);
        }

        // Note letters engraved around the outer edge, radial orientation.
        float textSize = (r * 2) / 11f;
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(textSize);
        p.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        for (int i = 0; i < 12 && i < this.note_names.length; i++) {
            c.save();
            c.rotate(i * 30f, r, r);
            float y = r - r * 0.845f + textSize * 0.36f;
            p.setColor(0x73FFF2CC);
            c.drawText(this.note_names[i], r, y + Math.max(1.5f, density), p);
            p.setColor(0xFF2E1F05);
            c.drawText(this.note_names[i], r, y, p);
            c.restore();
        }

        // Face screws (rotate with the disc, as real fasteners would).
        for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60 + 15);
            float sx = r + (float) Math.sin(a) * r * 0.58f;
            float sy = r - (float) Math.cos(a) * r * 0.58f;
            drawDiscScrew(c, sx, sy, r * 0.030f, i * 47f, density);
        }

        // Center hub with a slotted cap (mostly below the cutout).
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(r - r * 0.05f, r - r * 0.05f, r * 0.24f,
                new int[]{0xFFE8EDEF, 0xFF9AA2AB, 0xFF565E66},
                new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(r, r, r * 0.17f, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, density));
        p.setColor(0xFF2E3339);
        c.drawCircle(r, r, r * 0.17f, p);
        p.setStrokeWidth(r * 0.028f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFF33383F);
        c.drawLine(r - r * 0.11f, r, r + r * 0.11f, r, p);
        return bmp;
    }

    private void drawGroove(Canvas c, float center, float radius, float density) {
        Paint p = this.paint;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f, density * 1.2f));
        p.setColor(0x8C3A2806);
        c.drawCircle(center, center, radius, p);
        p.setColor(0x59FFF2CC);
        c.drawCircle(center, center, radius + Math.max(1.5f, density * 1.2f), p);
    }

    private void drawDiscScrew(Canvas c, float cx, float cy, float r,
                               float slotAngle, float density) {
        Paint p = this.paint;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x4D000000);
        c.drawCircle(cx, cy + density, r, p);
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
        p.setStrokeWidth(Math.max(1.5f, r * 0.28f));
        p.setColor(0xFF2A2E34);
        c.drawLine(cx - dx, cy - dy, cx + dx, cy + dy, p);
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
