package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.browse;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.util.AttributeSet;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.leanback.widget.RailRow;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Раздел в боковом меню: значок, подпись и светлая таблетка под выбранным. */
public class RailItem extends LinearLayout implements RailRow {
    private final Paint mPill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int mFocus;
    private final int mFocusText;
    private final int mChosenFill;
    private final int mChosenText;
    private final int mText;
    private ImageView mIcon;
    private TextView mLabel;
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
        setWillNotDraw(false);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mIcon = findViewById(R.id.header_icon);
        mLabel = findViewById(R.id.header_label);
        paint();
    }

    /** Портреты каналов не перекрашиваются, значки разделов — да. */
    public void setTinted(boolean tinted) {
        mTinted = tinted;
        paint();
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
        if (mTinted) {
            mIcon.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        } else {
            mIcon.clearColorFilter();
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int fill = ColorUtils.blendARGB(mChosen ? mChosenFill : mChosenFill & 0xFFFFFF, mFocus, mLevel);
        if (fill >>> 24 != 0) {
            float height = getHeight();
            float width = height + (getWidth() - height) * mOpenness;
            mPill.setColor(fill);
            canvas.drawRoundRect(0, 0, width, height, height / 2, height / 2, mPill);
        }
        super.onDraw(canvas);
    }

    @Override
    public boolean hasOverlappingRendering() {
        return false;
    }
}
