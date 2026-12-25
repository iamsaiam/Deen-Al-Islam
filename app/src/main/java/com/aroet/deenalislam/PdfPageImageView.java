package com.aroet.deenalislam;

import android.content.Context;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatImageView;

/** Keeps an A4 page's space reserved before its bitmap has finished rendering. */
public class PdfPageImageView extends AppCompatImageView {
    private static final float A4_HEIGHT_TO_WIDTH = 840.247f / 593.814f;

    public PdfPageImageView(Context context) {
        super(context);
    }

    public PdfPageImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public PdfPageImageView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (width <= 0 || MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            return;
        }

        int height = Math.round(width * A4_HEIGHT_TO_WIDTH);
        int heightMode = MeasureSpec.getMode(heightMeasureSpec);
        if (heightMode == MeasureSpec.AT_MOST) {
            height = Math.min(height, MeasureSpec.getSize(heightMeasureSpec));
        } else if (heightMode == MeasureSpec.EXACTLY) {
            height = MeasureSpec.getSize(heightMeasureSpec);
        }
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    }
}
