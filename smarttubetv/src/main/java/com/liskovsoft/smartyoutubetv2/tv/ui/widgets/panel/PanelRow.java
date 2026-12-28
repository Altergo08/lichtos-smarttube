package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.panel;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Build;
import android.util.AttributeSet;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.leanback.widget.Halo;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Строка панели: соседние строки сложены в одну плашку, под пультом строка — светлая капсула.
 * С app:standsAlone="true" это отдельная плитка: все углы круглые, и она не раздаётся вширь.
 */
public class PanelRow extends LinearLayout {
    private static final int FOCUS_MS = 120;

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Halo mHalo = new Halo();
    private final Path mShape = new Path();
    private final RectF mPlace = new RectF();
    private final int mFill;
    private final int mFocusFill;
    private final int mTitleColor;
    private final int mTitleFocusColor;
    private final int mValueColor;
    private final int mValueFocusColor;
    private final int mHaloColor;
    private final float mHaloSpread;
    private final float mCorner;
    private final float mEndCorner;
    private final float mFocusCorner;
    private final float mFocusGrow;
    private final boolean mStandsAlone;
    private TextView mTitle;
    private TextView mValue;
    private int mShapeKey = -1;
    private float mLevel;
    private ValueAnimator mAnimator;

    public PanelRow(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        Resources res = getResources();
        mFill = ContextCompat.getColor(context, R.color.panel_row);
        mFocusFill = ContextCompat.getColor(context, R.color.card_selected_background_white);
        mTitleColor = ContextCompat.getColor(context, R.color.player_icon);
        mTitleFocusColor = ContextCompat.getColor(context, R.color.card_selected_text_grey);
        mValueColor = ContextCompat.getColor(context, R.color.accent_from);
        mValueFocusColor = ContextCompat.getColor(context, R.color.panel_value_focused);
        mHaloColor = ContextCompat.getColor(context, R.color.rail_halo);
        mHaloSpread = res.getDimension(R.dimen.player_button_halo);
        mCorner = res.getDimension(R.dimen.panel_row_corner);
        mEndCorner = res.getDimension(R.dimen.panel_row_end_corner);
        TypedArray values = context.obtainStyledAttributes(attrs, R.styleable.PanelRow);
        mStandsAlone = values.getBoolean(R.styleable.PanelRow_standsAlone, false);
        values.recycle();
        mFocusCorner = mStandsAlone ? mEndCorner : res.getDimension(R.dimen.panel_row_focus_corner);
        mFocusGrow = mStandsAlone ? 0 : res.getDimension(R.dimen.panel_row_focus_grow);
        setWillNotDraw(false);
        if (Build.VERSION.SDK_INT >= 26) {
            setDefaultFocusHighlightEnabled(false);
        }
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mTitle = findViewById(android.R.id.title);
        mValue = findViewById(android.R.id.summary);
        paintText();
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        // Вызывается и до конца раздувания разметки
        if (mTitle != null) {
            moveTo(isFocused() ? 1 : 0);
        }
    }

    private void moveTo(float level) {
        if (mAnimator != null && mAnimator.isRunning()) {
            mAnimator.cancel();
        }
        if (level == mLevel) {
            return;
        }
        if (!isLaidOut()) {
            setLevel(level);
            return;
        }
        mAnimator = ValueAnimator.ofFloat(mLevel, level);
        mAnimator.setDuration(FOCUS_MS);
        mAnimator.addUpdateListener(animation -> setLevel((float) animation.getAnimatedValue()));
        mAnimator.start();
    }

    private void setLevel(float level) {
        mLevel = level;
        paintText();
        invalidate();
    }

    private void paintText() {
        mTitle.setTextColor(ColorUtils.blendARGB(mTitleColor, mTitleFocusColor, mLevel));
        if (mValue != null) {
            mValue.setTextColor(ColorUtils.blendARGB(mValueColor, mValueFocusColor, mLevel));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mLevel < 1) {
            updateShape();
            mPaint.setColor(fade(mFill, 1 - mLevel));
            canvas.drawPath(mShape, mPaint);
        }
        if (mLevel > 0) {
            float grow = mFocusGrow * mLevel;
            float corner = Math.min(mFocusCorner, getHeight() / 2f);
            mHalo.draw(canvas, -mFocusGrow, 0, getWidth() + mFocusGrow, getHeight(), corner, mHaloSpread,
                    fade(mHaloColor, mLevel));
            mPaint.setColor(fade(mFocusFill, mLevel));
            canvas.drawRoundRect(-grow, 0, getWidth() + grow, getHeight(), corner, corner, mPaint);
        }
        super.onDraw(canvas);
    }

    private static int fade(int color, float level) {
        return ColorUtils.setAlphaComponent(color, Math.round(Color.alpha(color) * level));
    }

    /** У первой строки круглый верх, у последней — низ: вместе они одна плашка. */
    private void updateShape() {
        boolean first = true;
        boolean last = true;
        if (!mStandsAlone && getParent() instanceof RecyclerView) {
            RecyclerView list = (RecyclerView) getParent();
            int position = list.getChildAdapterPosition(this);
            first = position == 0;
            last = list.getAdapter() == null || position == list.getAdapter().getItemCount() - 1;
        }
        int key = (getWidth() << 16 | getHeight() << 2) + (first ? 1 : 0) + (last ? 2 : 0);
        if (key == mShapeKey) {
            return;
        }
        mShapeKey = key;
        float top = first ? mEndCorner : mCorner;
        float bottom = last ? mEndCorner : mCorner;
        mPlace.set(0, 0, getWidth(), getHeight());
        mShape.rewind();
        mShape.addRoundRect(mPlace, new float[] {top, top, top, top, bottom, bottom, bottom, bottom}, Path.Direction.CW);
    }
}
