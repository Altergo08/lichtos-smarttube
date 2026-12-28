package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.panel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Галочка у выбранного из списка. У остальных пусто. */
public class PanelTick extends PanelMark {
    private final int mCircle = ContextCompat.getColor(getContext(), R.color.panel_mark);
    private final int mSign = ContextCompat.getColor(getContext(), R.color.white);

    public PanelTick(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        mPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mTurn == 0) {
            return;
        }
        float size = getHeight();
        float half = size / 2;
        canvas.scale(mTurn, mTurn, half, half);
        mPaint.setColor(mCircle);
        canvas.drawCircle(half, half, half, mPaint);
        mPaint.setColor(mSign);
        mPaint.setStrokeWidth(size * 0.09f);
        canvas.drawLine(size * 0.32f, size * 0.52f, size * 0.45f, size * 0.65f, mPaint);
        canvas.drawLine(size * 0.45f, size * 0.65f, size * 0.69f, size * 0.38f, mPaint);
    }
}
