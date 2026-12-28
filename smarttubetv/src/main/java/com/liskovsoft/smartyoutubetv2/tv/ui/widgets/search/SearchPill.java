package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.search;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.leanback.widget.SearchOrbView;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Строка поиска вместо круглой кнопки: видно, что сюда пишут. */
public class SearchPill extends SearchOrbView {
    private static final int FADE_MS = 150;
    private static final float GROW = 1.04f;
    private final GradientDrawable mShape = new GradientDrawable();
    private final ImageView mPillIcon;
    private final TextView mPillText;
    private final int mRest;
    private final int mFocus;
    private final int mRestText;
    private final int mFocusText;
    private float mLevel;
    private ValueAnimator mFade;

    public SearchPill(Context context, AttributeSet attrs) {
        super(context, attrs);
        mRest = ContextCompat.getColor(context, R.color.card_default_background_dark);
        mFocus = ContextCompat.getColor(context, R.color.card_selected_background_white);
        mRestText = ContextCompat.getColor(context, R.color.rail_text);
        mFocusText = ContextCompat.getColor(context, R.color.card_selected_text_grey);
        mPillIcon = findViewById(R.id.icon);
        mPillText = findViewById(R.id.search_pill_text);
        mShape.setCornerRadius(getResources().getDimension(R.dimen.search_pill_height) / 2);
        mShape.setStroke(getResources().getDimensionPixelSize(R.dimen.lb_panel_edge), ContextCompat.getColor(context, R.color.lb_panel_edge));
        findViewById(R.id.search_orb).setBackground(mShape);
        setLevel(0);
    }

    @Override
    protected int getLayoutResourceId() {
        return R.layout.search_pill;
    }

    /** Цвета у строки свои, цвет темы ей не нужен. */
    @Override
    public void setOrbColors(Colors colors) {
        if (mShape == null) { // зовёт конструктор предка
            super.setOrbColors(colors);
        }
    }

    @Override
    protected void animateOnFocus(boolean hasFocus) {
        animate().scaleX(hasFocus ? GROW : 1f).scaleY(hasFocus ? GROW : 1f).setDuration(FADE_MS).start();
        if (mFade != null) {
            mFade.cancel();
        }
        mFade = ValueAnimator.ofFloat(mLevel, hasFocus ? 1f : 0f);
        mFade.setDuration(FADE_MS);
        mFade.addUpdateListener(animation -> setLevel((Float) animation.getAnimatedValue()));
        mFade.start();
    }

    private void setLevel(float level) {
        mLevel = level;
        mShape.setColor(ColorUtils.blendARGB(mRest, mFocus, level));
        int text = ColorUtils.blendARGB(mRestText, mFocusText, level);
        mPillText.setTextColor(text);
        mPillIcon.setColorFilter(text, PorterDuff.Mode.SRC_IN);
    }
}
