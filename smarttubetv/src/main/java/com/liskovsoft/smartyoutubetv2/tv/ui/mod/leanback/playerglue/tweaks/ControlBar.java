/*
 * Copyright (C) 2014 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;

class ControlBar extends LinearLayout {

    public interface OnChildFocusedListener {

        public void onChildFocusedListener(View child, View focused);
    }

    private final Paint mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mEdgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int mEdge;
    private int mGap;
    private OnChildFocusedListener mOnChildFocusedListener;
    // Can't set to static. Because we have two control bars.
    private int mLastFocusIndex = -1;
    // MOD: Sync focus index between rows
    private static int sSharedFocusIndex = -1;
    private boolean mIsSharedFocusEnabled = true;
    private boolean mDefaultFocusToMiddle = true;
    private boolean mFocusRecovery = true;

    public ControlBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
        resetFocus(); // MOD: reset global focus index
    }

    public ControlBar(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        init();
        resetFocus(); // MOD: reset global focus index
    }

    private void init() {
        mEdge = getResources().getDimensionPixelSize(R.dimen.player_bar_edge);
        mGap = getResources().getDimensionPixelSize(R.dimen.player_bar_gap);
        mFillPaint.setColor(ContextCompat.getColor(getContext(), R.color.player_bar));
        mEdgePaint.setColor(ContextCompat.getColor(getContext(), R.color.lb_panel_edge));
        mEdgePaint.setStyle(Paint.Style.STROKE);
        mEdgePaint.setStrokeWidth(getResources().getDimension(R.dimen.lb_panel_edge));
        mLinePaint.setColor(ContextCompat.getColor(getContext(), R.color.rail_parting));
        mLinePaint.setStrokeWidth(getResources().getDimension(R.dimen.rail_parting_width));
        setClipChildren(false);
    }

    void setDefaultFocusToMiddle(boolean defaultFocusToMiddle) {
        mDefaultFocusToMiddle = defaultFocusToMiddle;
    }

    /**
     * MOD: enable/disable focus restoration
     */
    void setFocusRecovery(boolean focusRecovery) {
        mFocusRecovery = focusRecovery;
    }

    /**
     * MOD: synced navigation between rows
     */
    void setSharedFocusEnabled(boolean enabled) {
        mIsSharedFocusEnabled = enabled;
    }

    void resetFocus() {
        setFocusIndex(-1);
    }

    int getDefaultFocusIndex() {
        for (int i = 0; i < getChildCount(); i++) {
            if (((PlayerButton) getChildAt(i)).isMain()) {
                return i;
            }
        }
        return mDefaultFocusToMiddle ? getChildCount() / 2 : 0;
    }

    @Override
    protected boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
        if (getChildCount() > 0) {
            // MOD: fix situation when rows have different length
            if (getFocusIndex() >= getChildCount()) {
                setFocusIndex(getChildCount() - 1);
            }

            int index = getFocusIndex() >= 0 && getFocusIndex() < getChildCount()
                    ? getFocusIndex() : getDefaultFocusIndex();

            if (getChildAt(index).requestFocus(direction, previouslyFocusedRect)) {
                return true;
            }
        }
        return super.onRequestFocusInDescendants(direction, previouslyFocusedRect);
    }

    @Override
    public void addFocusables(ArrayList<View> views, int direction, int focusableMode) {
        if ((direction == ViewGroup.FOCUS_UP || direction == ViewGroup.FOCUS_DOWN)) {
            if (getFocusIndex() >= 0 && getFocusIndex() < getChildCount()) {
                views.add(getChildAt(getFocusIndex()));
            } else if (getChildCount() > 0) {
                views.add(getChildAt(getDefaultFocusIndex()));
            }
        } else {
            super.addFocusables(views, direction, focusableMode);
        }
    }

    public void setOnChildFocusedListener(OnChildFocusedListener listener) {
        mOnChildFocusedListener = listener;
    }

    @Override
    public void requestChildFocus(View child, View focused) {
        super.requestChildFocus(child, focused);
        if (mFocusRecovery) {
            setFocusIndex(indexOfChild(child));
        }
        if (mOnChildFocusedListener != null) {
            mOnChildFocusedListener.onChildFocusedListener(child, focused);
        }
    }

    /** Кнопки одной группы стоят вплотную, между группами просвет. */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        for (int i = 0; i < getChildCount(); i++) {
            LayoutParams lp = (LayoutParams) getChildAt(i).getLayoutParams();
            boolean isFirst = i == 0 || groupOf(i - 1) != groupOf(i);
            boolean isLast = i == getChildCount() - 1 || groupOf(i + 1) != groupOf(i);
            lp.leftMargin = (isFirst ? mEdge : 0) + (isFirst && i > 0 ? mGap : 0);
            lp.rightMargin = isLast ? mEdge : 0;
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    /** Правая капсула прижата к правому краю. */
    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        int last = getChildCount() - 1;
        if (last < 0) {
            return;
        }
        int shift = getWidth() - getPaddingRight() - mEdge - getChildAt(last).getRight();
        for (int i = last; shift > 0 && i > 0 && groupOf(i) == PlayerButton.GROUP_CHANNEL; i--) {
            getChildAt(i).offsetLeftAndRight(shift);
        }
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        float half = mEdgePaint.getStrokeWidth() / 2;
        float corner = getHeight() / 2f;
        for (int first = 0, i = 0; i < getChildCount(); i++) {
            if (i < getChildCount() - 1 && groupOf(i + 1) == groupOf(i)) {
                continue;
            }
            float left = getChildAt(first).getLeft() - mEdge;
            float right = getChildAt(i).getRight() + mEdge;
            canvas.drawRoundRect(left, 0, right, getHeight(), corner, corner, mFillPaint);
            canvas.drawRoundRect(left + half, half, right - half, getHeight() - half, corner - half, corner - half, mEdgePaint);
            first = i + 1;
        }
        for (int i = 0; i < getChildCount() - 1; i++) {
            // Слово и значок рядом сливаются, между ними черта
            if (groupOf(i) == groupOf(i + 1) && ((PlayerButton) getChildAt(i)).isText()) {
                float x = getChildAt(i).getRight();
                canvas.drawLine(x, getHeight() * 0.32f, x, getHeight() * 0.68f, mLinePaint);
            }
        }
        super.dispatchDraw(canvas);
    }

    private int groupOf(int index) {
        return ((PlayerButton) getChildAt(index)).getGroup();
    }

    private void setFocusIndex(int index) {
        mLastFocusIndex = index;
        if (index != -1) // don't reset global focus between player launches
            sSharedFocusIndex = index;
    }

    private int getFocusIndex() {
        return mIsSharedFocusEnabled ? sSharedFocusIndex : mLastFocusIndex;
    }
}
