package com.bitcount.cleartune;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;
import android.view.MotionEvent;
import android.view.View;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/* loaded from: classes.dex */
public class GLNoteWheel extends GLSurfaceView implements View.OnTouchListener {
    private Renderer renderer;
    private int[] textures;

    public GLNoteWheel(Context context) {
        super(context);
        this.textures = new int[1];
        this.renderer = new Renderer(this, null);
        setRenderer(this.renderer);
    }

    public void run() {
    }

    @Override // android.view.View.OnTouchListener
    public boolean onTouch(View v, MotionEvent event) {
        return false;
    }

    private class Renderer implements GLSurfaceView.Renderer {
        private Renderer() {
        }

        /* synthetic */ Renderer(GLNoteWheel gLNoteWheel, Renderer renderer) {
            this();
        }

        @Override // android.opengl.GLSurfaceView.Renderer
        public void onDrawFrame(GL10 gl) {
        }

        @Override // android.opengl.GLSurfaceView.Renderer
        public void onSurfaceChanged(GL10 gl, int width, int height) throws Resources.NotFoundException {
            gl.glViewport(0, 0, width, height);
            float ratio = (float) width / height;
            gl.glMatrixMode(5889);
            gl.glLoadIdentity();
            gl.glFrustumf(-ratio, ratio, -1.0f, 1.0f, 1.0f, 10.0f);
            Bitmap bitmap = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_4444);
            Canvas canvas = new Canvas(bitmap);
            bitmap.eraseColor(0);
            Drawable background = GLNoteWheel.this.getContext().getResources().getDrawable(R.drawable.back);
            background.setBounds(0, 0, 256, 256);
            background.draw(canvas);
            Paint textPaint = new Paint();
            textPaint.setTextSize(72.0f);
            textPaint.setAntiAlias(true);
            textPaint.setARGB(255, 0, 0, 0);
            canvas.drawText("A", 112.0f, 112.0f, textPaint);
            gl.glGenTextures(1, GLNoteWheel.this.textures, 0);
            gl.glBindTexture(3553, GLNoteWheel.this.textures[0]);
            gl.glTexParameterf(3553, 10241, 9728.0f);
            gl.glTexParameterf(3553, 10240, 9729.0f);
            gl.glTexParameterf(3553, 10242, 10497.0f);
            gl.glTexParameterf(3553, 10243, 10497.0f);
            GLUtils.texImage2D(3553, 0, bitmap, 0);
            bitmap.recycle();
        }

        @Override // android.opengl.GLSurfaceView.Renderer
        public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        }
    }
}
