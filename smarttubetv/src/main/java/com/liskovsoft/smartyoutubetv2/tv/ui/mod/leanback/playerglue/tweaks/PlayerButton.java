package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.os.Build;
import android.util.AttributeSet;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.Halo;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.SubscribeAction;
import com.liskovsoft.smartyoutubetv2.tv.ui.playback.actions.TwoStateAction;

/** Кнопка под полосой плеера: значок или слово, под пультом светлая, включённая — в цветном кружке. */
public class PlayerButton extends FrameLayout {
    static final int GROUP_MOVES = 0;
    static final int GROUP_TOOLS = 1;
    static final int GROUP_CHANNEL = 2;
    private static final int FOCUS_MS = 120;

    private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Halo mHalo = new Halo();
    private final int mFocusFill;
    private final int mFocusIcon;
    private final int mOnFill;
    private final int mOnIcon;
    private final int mIconColor;
    private final int mHaloColor;
    private final float mHaloSpread;
    private final float mMainCorner;
    private final float mInset;
    private final int mTextPadding;
    private ImageView mIcon;
    private TextView mLabel;
    private boolean mMain;
    private boolean mOn;
    private int mGroup;
    private float mLevel;
    private ValueAnimator mAnimator;

    public PlayerButton(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        Resources res = getResources();
        mFocusFill = ContextCompat.getColor(context, R.color.card_selected_background_white);
        mFocusIcon = ContextCompat.getColor(context, R.color.card_selected_text_grey);
        mOnFill = ContextCompat.getColor(context, R.color.rail_chosen);
        mOnIcon = ContextCompat.getColor(context, R.color.accent_from);
        mIconColor = ContextCompat.getColor(context, R.color.player_icon);
        mHaloColor = ContextCompat.getColor(context, R.color.rail_halo);
        mHaloSpread = res.getDimension(R.dimen.player_button_halo);
        mMainCorner = res.getDimension(R.dimen.player_main_corner);
        mInset = res.getDimension(R.dimen.player_button_inset);
        mTextPadding = res.getDimensionPixelSize(R.dimen.player_text_padding);
        setWillNotDraw(false);
        if (Build.VERSION.SDK_INT >= 26) {
            setDefaultFocusHighlightEnabled(false);
        }
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mIcon = findViewById(R.id.icon);
        mLabel = findViewById(R.id.label);
    }

    public void bind(Action action) {
        long id = action.getId();
        mMain = id == R.id.lb_control_play_pause;
        mOn = action instanceof TwoStateAction && ((TwoStateAction) action).getIndex() == TwoStateAction.INDEX_ON;
        mGroup = mMain || id == R.id.lb_control_skip_previous || id == R.id.lb_control_skip_next ? GROUP_MOVES
                : id == R.id.action_subscribe || id == R.id.action_channel || id == R.id.action_pip ? GROUP_CHANNEL
                : GROUP_TOOLS;
        boolean isText = isText(action);
        mIcon.setVisibility(isText ? GONE : VISIBLE);
        mLabel.setVisibility(isText ? VISIBLE : GONE);
        if (isText) {
            mLabel.setText(mOn ? R.string.action_subscribed : R.string.action_subscribe);
            mLabel.setPadding(mTextPadding, 0, mTextPadding, 0);
        } else {
            mIcon.setImageDrawable(action.getIcon());
        }
        setMinimumWidth(getResources().getDimensionPixelSize(isText ? R.dimen.player_button_width
                : mMain ? R.dimen.player_main_width
                : mGroup == GROUP_MOVES ? R.dimen.player_move_width : R.dimen.player_button_width));
        paint();
    }

    /** Подписка понятнее словом: что сейчас, видно без догадок. */
    public static boolean isText(Action action) {
        return action instanceof SubscribeAction;
    }

    /** Кнопка понятна без подсказки. */
    public static boolean isPlain(Action action) {
        long id = action.getId();
        return isText(action) || id == R.id.lb_control_play_pause || id == R.id.lb_control_skip_previous
                || id == R.id.lb_control_skip_next || id == R.id.action_more;
    }

    int getGroup() {
        return mGroup;
    }

    boolean isMain() {
        return mMain;
    }

    boolean isText() {
        return mLabel.getVisibility() == VISIBLE;
    }

    @Override
    protected void onFocusChanged(boolean gainFocus, int direction, @Nullable Rect previouslyFocusedRect) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
        if (mAnimator != null) {
            mAnimator.cancel();
        }
        mAnimator = ValueAnimator.ofFloat(mLevel, gainFocus ? 1 : 0);
        mAnimator.setDuration(FOCUS_MS);
        mAnimator.addUpdateListener(animation -> {
            mLevel = (float) animation.getAnimatedValue();
            paint();
        });
        mAnimator.start();
    }

    private void paint() {
        int color = ColorUtils.blendARGB(mOn && !isText() ? mOnIcon : mIconColor, mFocusIcon, mLevel);
        mIcon.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        mLabel.setTextColor(color);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        boolean filled = mMain || mOn && !isText();
        int fill = ColorUtils.blendARGB(filled ? mOnFill : mFocusFill & 0xFFFFFF, mFocusFill, mLevel);
        if (fill >>> 24 != 0) {
            float inset = mMain ? 0 : mInset;
            float height = getHeight() - 2 * inset;
            // Кружок, слово или большая средняя кнопка
            float width = mMain ? getWidth() : isText() ? getWidth() - 2 * inset : height;
            float left = (getWidth() - width) / 2;
            float corner = mMain ? mMainCorner : height / 2;
            mFill.setColor(fill);
            mHalo.draw(canvas, left, inset, left + width, inset + height, corner, mHaloSpread,
                    ColorUtils.setAlphaComponent(mHaloColor, Math.round(Color.alpha(mHaloColor) * mLevel)));
            canvas.drawRoundRect(left, inset, left + width, inset + height, corner, corner, mFill);
        }
        super.onDraw(canvas);
    }

    @Override
    public boolean hasOverlappingRendering() {
        return false;
    }
}
