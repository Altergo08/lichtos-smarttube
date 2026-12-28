package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.panel;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Тумблер «включено или нет». */
public class PanelSwitch extends PanelMark {
    private final int mOff = ContextCompat.getColor(getContext(), R.color.panel_switch_off);
    private final int mOn = ContextCompat.getColor(getContext(), R.color.panel_mark);
    private final int mThumb = ContextCompat.getColor(getContext(), R.color.white);

    public PanelSwitch(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float half = getHeight() / 2f;
        mPaint.setColor(ColorUtils.blendARGB(mOff, mOn, mTurn));
        canvas.drawRoundRect(0, 0, getWidth(), getHeight(), half, half, mPaint);
        mPaint.setColor(mThumb);
        canvas.drawCircle(half + (getWidth() - getHeight()) * mTurn, half, half * 0.78f, mPaint);
    }
}
