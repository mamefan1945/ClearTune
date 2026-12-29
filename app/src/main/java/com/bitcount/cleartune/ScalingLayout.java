package com.bitcount.cleartune;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.RemoteViews;

@RemoteViews.RemoteView
/* loaded from: classes.dex */
public class ScalingLayout extends ViewGroup {
    private int _virtualHeight;
    private int _virtualWidth;

    public ScalingLayout(Context context) {
        super(context);
    }

    public ScalingLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.ScalingLayout, 0, 0);
        this._virtualWidth = a.getInt(R.styleable.ScalingLayout_virtualWidth, 100);
        this._virtualHeight = a.getInt(R.styleable.ScalingLayout_virtualHeight, 100);
        a.recycle();
    }

    public ScalingLayout(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.ScalingLayout, defStyle, 0);
        this._virtualWidth = a.getInt(R.styleable.ScalingLayout_virtualWidth, 100);
        this._virtualHeight = a.getInt(R.styleable.ScalingLayout_virtualHeight, 100);
        a.recycle();
    }

    @Override // android.view.View
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width;
        int height;
        double aspect = (double) View.MeasureSpec.getSize(widthMeasureSpec) / View.MeasureSpec.getSize(heightMeasureSpec);
        double virtualAspect = (double) this._virtualWidth / this._virtualHeight;
        measureChildren(widthMeasureSpec, heightMeasureSpec);
        if (aspect > virtualAspect) {
            height = View.MeasureSpec.getSize(heightMeasureSpec);
            width = (int) (height * virtualAspect);
        } else {
            width = View.MeasureSpec.getSize(widthMeasureSpec);
            height = (int) (width / virtualAspect);
        }
        setMeasuredDimension(width, height);
    }

    @Override // android.view.ViewGroup
    protected ViewGroup.LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(-1, -1, 0, 0);
    }

    @Override // android.view.ViewGroup, android.view.View
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        double factor = (double) (right - left) / this._virtualWidth;
        int nchildren = getChildCount();
        for (int i = 0; i < nchildren; i++) {
            View child = getChildAt(i);
            LayoutParams lp = (LayoutParams) child.getLayoutParams();
            int childWidth = child.getMeasuredWidth();
            int childHeight = child.getMeasuredHeight();
            if (child instanceof TextView) {
                // TextViews wrap/ellipsize their text at measure time using
                // the unscaled virtual width, then get stretched here, which
                // clips the text on high-density screens. Re-measure at the
                // stretched size so the text layout uses the real width.
                int stretchedWidth = (int) (childWidth * factor);
                int stretchedHeight = (int) (childHeight * factor);
                child.measure(View.MeasureSpec.makeMeasureSpec(stretchedWidth, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(stretchedHeight, View.MeasureSpec.EXACTLY));
                child.layout((int) (lp.x * factor), (int) (lp.y * factor),
                        (int) (lp.x * factor) + stretchedWidth,
                        (int) (lp.y * factor) + stretchedHeight);
            } else {
                child.layout((int) (lp.x * factor), (int) (lp.y * factor), (int) ((lp.x + childWidth) * factor), (int) ((lp.y + childHeight) * factor));
            }
        }
    }

    @Override // android.view.ViewGroup
    public ViewGroup.LayoutParams generateLayoutParams(AttributeSet attrs) {
        return new LayoutParams(getContext(), attrs);
    }

    @Override // android.view.ViewGroup
    protected boolean checkLayoutParams(ViewGroup.LayoutParams p) {
        return p instanceof LayoutParams;
    }

    @Override // android.view.ViewGroup
    protected ViewGroup.LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        return new LayoutParams(p);
    }

    public static class LayoutParams extends ViewGroup.LayoutParams {
        public int x;
        public int y;

        public LayoutParams(int width, int height, int x, int y) {
            super(width, height);
            this.x = x;
            this.y = y;
        }

        public LayoutParams(Context c, AttributeSet attrs) {
            super(c, attrs);
            TypedArray a = c.obtainStyledAttributes(attrs, R.styleable.ScalingLayout);
            this.x = a.getInteger(R.styleable.ScalingLayout_layout_x, 0);
            this.y = a.getInteger(R.styleable.ScalingLayout_layout_y, 0);
            a.recycle();
        }

        public LayoutParams(ViewGroup.LayoutParams source) {
            super(source);
        }

        protected static String sizeToString(int size) {
            if (size == -2) {
                return "wrap-content";
            }
            if (size == -1) {
                return "match-parent";
            }
            return String.valueOf(size);
        }

        public String debug(String output) {
            return String.valueOf(output) + "Absolute.LayoutParams={width=" + sizeToString(this.width) + ", height=" + sizeToString(this.height) + " x=" + this.x + " y=" + this.y + "}";
        }
    }
}
