package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.browse;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.util.AttributeSet;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.leanback.widget.Halo;
import androidx.leanback.widget.RailRow;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Раздел в боковом меню: значок, а в раскрытом меню ещё цветной кружок, подпись и светлая таблетка под выбранным. */
public class RailItem extends LinearLayout implements RailRow {
    /** Обёртка строки и сам список меню: дальше свет держит капсула. */
    private static final int PARENTS_TO_OPEN = 2;
    private final Halo mHalo = new Halo();
    private final int mHaloColor;
    private final float mHaloSpread;
    private final Paint mPill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mCircle = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float mClosedInset;
    private final float mOpenInset;
    private final float mCircleRadius;
    private final float mIconShift;
    private final int mPartingHeight;
    private final int mFocus;
    private final int mFocusText;
    private final int mChosenFill;
    private final int mChosenText;
    private final int mText;
    private ImageView mIcon;
    private TextView mLabel;
    private int mTone;
    private boolean mTinted = true;
    private boolean mChosen;
    private float mOpenness = 1f;
    private float mLevel;

    public RailItem(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        mFocus = ContextCompat.getColor(context, R.color.card_selected_background_white);
        mFocusText = ContextCompat.getColor(context, R.color.card_selected_text_grey);
        mChosenFill = ContextCompat.getColor(context, R.color.rail_chosen);
        mChosenText = ContextCompat.getColor(context, R.color.white);
        mText = ContextCompat.getColor(context, R.color.rail_text);
        mPartingHeight = getResources().getDimensionPixelSize(R.dimen.rail_parting_height);
        mClosedInset = getResources().getDimension(R.dimen.rail_inset_closed);
        mOpenInset = getResources().getDimension(R.dimen.rail_inset_open);
        mCircleRadius = getResources().getDimension(R.dimen.rail_circle) / 2;
        mIconShift = getResources().getDimension(R.dimen.rail_icon_shift);
        mTone = ContextCompat.getColor(context, R.color.accent_from);
        mHaloColor = ContextCompat.getColor(context, R.color.rail_halo);
        mHaloSpread = getResources().getDimension(R.dimen.rail_halo);
        mLine.setColor(ContextCompat.getColor(context, R.color.rail_parting));
        mLine.setStrokeWidth(getResources().getDimension(R.dimen.rail_parting_width));
        mLine.setStrokeCap(Paint.Cap.ROUND);
        setWillNotDraw(false);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mIcon = findViewById(R.id.header_icon);
        mLabel = findViewById(R.id.header_label);
        paint();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        ViewParent parent = getParent();
        for (int i = 0; i < PARENTS_TO_OPEN && parent instanceof ViewGroup; i++) {
            ((ViewGroup) parent).setClipChildren(false);
            parent = parent.getParent();
        }
    }

    /** Портреты каналов не перекрашиваются, значки разделов — да. */
    public void setTinted(boolean tinted) {
        mTinted = tinted;
        paint();
    }

    /** Цвет кружка под значком, свой у каждого раздела. */
    public void setTone(int tone) {
        mTone = tone;
        invalidate();
    }

    /** Черта под строкой отделяет своё от остального YouTube. */
    public void setParted(boolean parted) {
        int bottom = parted ? mPartingHeight : 0;
        if (getPaddingBottom() != bottom) {
            setPadding(0, 0, 0, bottom);
            getLayoutParams().height = getResources().getDimensionPixelSize(R.dimen.rail_item_height) + bottom;
            requestLayout();
        }
    }

    /** Насколько строка сейчас под фокусом: от 0 до 1. */
    public void setLevel(float level) {
        if (mLevel != level) {
            mLevel = level;
            paint();
        }
    }

    @Override
    public void setOpenness(float openness) {
        if (mOpenness != openness) {
            mOpenness = openness;
            paint();
        }
    }

    @Override
    public void setChosen(boolean chosen) {
        if (mChosen != chosen) {
            mChosen = chosen;
            paint();
        }
    }

    private void paint() {
        int color = ColorUtils.blendARGB(mChosen ? mChosenText : mText, mFocusText, mLevel);
        mLabel.setTextColor(color);
        mLabel.setAlpha(mOpenness);
        mIcon.setTranslationX(mIconShift * mOpenness);
        if (mTinted) {
            mIcon.setColorFilter(ColorUtils.blendARGB(color, mFocusText, mOpenness), PorterDuff.Mode.SRC_IN);
        } else {
            mIcon.clearColorFilter();
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int fill = ColorUtils.blendARGB(mChosen ? mChosenFill : mChosenFill & 0xFFFFFF, mFocus, mLevel);
        float height = getHeight() - getPaddingBottom();
        if (fill >>> 24 != 0) {
            // В свёрнутом меню это кружок вокруг значка, в раскрытом — таблетка во всю строку
            float inset = mClosedInset * (1 - mOpenness);
            float left = mClosedInset + (mOpenInset - mClosedInset) * mOpenness;
            float right = left + height - 2 * mClosedInset;
            right += (getWidth() - right) * mOpenness;
            float corner = height / 2 - inset;
            mPill.setColor(fill);
            if (mLevel > 0 && mOpenness > 0) {
                mHalo.draw(canvas, mOpenInset, 0, getWidth(), height, height / 2, mHaloSpread,
                        ColorUtils.setAlphaComponent(mHaloColor, Math.round(Color.alpha(mHaloColor) * mLevel * mOpenness)));
            }
            canvas.drawRoundRect(left, inset, right, height - inset, corner, corner, mPill);
        }
        if (mTinted && mOpenness > 0) {
            mCircle.setColor(ColorUtils.setAlphaComponent(mTone, Math.round(255 * mOpenness)));
            canvas.drawCircle(mIcon.getLeft() + mIcon.getWidth() / 2f + mIcon.getTranslationX(), height / 2,
                    mCircleRadius, mCircle);
        }
        if (getPaddingBottom() > 0) {
            float y = getHeight() - getPaddingBottom() / 2f;
            canvas.drawLine(mIcon.getLeft(), y, mIcon.getRight() + (getWidth() - mIcon.getRight() - mIcon.getLeft()) * mOpenness, y, mLine);
        }
        super.onDraw(canvas);
    }

    @Override
    public boolean hasOverlappingRendering() {
        return false;
    }
}
