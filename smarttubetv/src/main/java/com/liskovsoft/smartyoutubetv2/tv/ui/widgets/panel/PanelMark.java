package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.panel;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.widget.Checkable;

import androidx.annotation.Nullable;

/** Отметка в строке панели, плавно переходит из выключенного во включённое. */
abstract class PanelMark extends View implements Checkable {
    private static final int TURN_MS = 160;

    protected final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** От 0 (выключено) до 1. */
    protected float mTurn;
    private boolean mChecked;
    private ValueAnimator mAnimator;

    PanelMark(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public void setChecked(boolean checked) {
        if (mChecked == checked) {
            return;
        }
        mChecked = checked;
        if (mAnimator != null) {
            mAnimator.cancel();
        }
        // Плавно — только в ответ на нажатие, при прокрутке строка сразу показывает своё
        View row = getRow();
        if (row == null || !row.isFocused()) {
            mTurn = checked ? 1 : 0;
            invalidate();
            return;
        }
        mAnimator = ValueAnimator.ofFloat(mTurn, checked ? 1 : 0);
        mAnimator.setDuration(TURN_MS);
        mAnimator.addUpdateListener(animation -> {
            mTurn = (float) animation.getAnimatedValue();
            invalidate();
        });
        mAnimator.start();
    }

    private View getRow() {
        for (android.view.ViewParent parent = getParent(); parent instanceof View; parent = parent.getParent()) {
            if (parent instanceof PanelRow) {
                return (View) parent;
            }
        }
        return null;
    }

    @Override
    public boolean isChecked() {
        return mChecked;
    }

    @Override
    public void toggle() {
        setChecked(!mChecked);
    }
}
