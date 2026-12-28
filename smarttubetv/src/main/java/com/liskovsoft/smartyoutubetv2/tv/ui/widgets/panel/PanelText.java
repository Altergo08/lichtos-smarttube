package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.panel;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Название и выбранное значение: рядом, если влезают в одну строку, иначе значение уходит под название. */
public class PanelText extends ViewGroup {
    private final int mGap = getResources().getDimensionPixelSize(R.dimen.panel_mark_gap);
    private final int mEdge = getResources().getDimensionPixelSize(R.dimen.panel_text_edge);
    private boolean mIsStacked;

    public PanelText(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        View title = getChildAt(0);
        View value = getChildAt(1);
        int width = MeasureSpec.getSize(widthSpec);
        int free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        int whole = MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST);
        int height;
        if (value.getVisibility() == GONE) {
            title.measure(whole, free);
            height = title.getMeasuredHeight();
        } else {
            title.measure(free, free);
            value.measure(free, free);
            mIsStacked = title.getMeasuredWidth() + mGap + value.getMeasuredWidth() > width;
            if (mIsStacked) {
                title.measure(whole, free);
                value.measure(whole, free);
                height = title.getMeasuredHeight() + value.getMeasuredHeight();
            } else {
                height = Math.max(title.getMeasuredHeight(), value.getMeasuredHeight());
            }
        }
        setMeasuredDimension(width, height + 2 * mEdge);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        View title = getChildAt(0);
        View value = getChildAt(1);
        boolean isMirrored = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        int height = bottom - top;
        int titleTop = mIsStacked || value.getVisibility() == GONE ? mEdge : (height - title.getMeasuredHeight()) / 2;
        place(title, isMirrored, titleTop);
        if (value.getVisibility() != GONE) {
            place(value, mIsStacked == isMirrored,
                    mIsStacked ? titleTop + title.getMeasuredHeight() : (height - value.getMeasuredHeight()) / 2);
        }
    }

    private void place(View child, boolean isAtRight, int top) {
        int left = isAtRight ? getWidth() - child.getMeasuredWidth() : 0;
        child.layout(left, top, left + child.getMeasuredWidth(), top + child.getMeasuredHeight());
    }
}
