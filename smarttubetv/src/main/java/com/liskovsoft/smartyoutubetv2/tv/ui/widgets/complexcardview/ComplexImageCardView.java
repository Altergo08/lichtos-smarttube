package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.widget.ImageView.ScaleType;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.leanback.widget.Halo;
import androidx.leanback.widget.ImageCardView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class ComplexImageCardView extends ImageCardView {
    private static final long HALO_DELAY_MS = 170;
    private static final long HALO_MS = 220;
    private ComplexImageView mComplexImageView;
    private Handler mHandler;
    private boolean mIsCardTextAutoScrollEnabled;
    private boolean mIsBadgeEnabled;
    private final Paint mRing = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float mRingWidth;
    private float mRingGap;
    private float mCorner;
    private int mRingColor;
    private int mGapColor;
    private final Halo mHalo = new Halo();
    private float mHaloSpread;
    private int mHaloColor;
    private float mHaloLevel;
    private ValueAnimator mLighting;

    public ComplexImageCardView(Context context) {
        super(context);

        init();
    }

    public ComplexImageCardView(Context context, AttributeSet attrs) {
        super(context, attrs);

        init();
    }

    public ComplexImageCardView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        init();
    }

    private void init() {
        mComplexImageView = findViewById(R.id.main_image_wrapper);
        mHandler = new Handler(Looper.getMainLooper());
        mRing.setStyle(Paint.Style.STROKE);
        mRingWidth = getResources().getDimension(R.dimen.card_ring_width);
        mRingGap = getResources().getDimension(R.dimen.card_ring_gap);
        mCorner = getResources().getDimension(R.dimen.card_picture_corner);
        mRingColor = ContextCompat.getColor(getContext(), R.color.card_ring);
        mHaloSpread = getResources().getDimension(R.dimen.card_halo);
        mHaloColor = ContextCompat.getColor(getContext(), R.color.card_halo);
        mGapColor = ContextCompat.getColor(getContext(), R.color.youtube_background);
    }

    /** Рамка ложится на край картинки, а не вокруг: за границами карточки её срезала бы анимация. */
    @Override
    protected void dispatchDraw(Canvas canvas) {
        if (mHaloLevel > 0) {
            mHalo.draw(canvas, mComplexImageView.getLeft(), mComplexImageView.getTop(), mComplexImageView.getRight(),
                    mComplexImageView.getBottom(), Math.min(mCorner, mComplexImageView.getHeight() / 2f), mHaloSpread,
                    ColorUtils.setAlphaComponent(mHaloColor, Math.round(Color.alpha(mHaloColor) * mHaloLevel)));
        }
        super.dispatchDraw(canvas);
        if (isSelected()) {
            drawFrame(canvas, mRingWidth, mRingGap, mGapColor);
            drawFrame(canvas, 0, mRingWidth, mRingColor);
        }
    }

    private void drawFrame(Canvas canvas, float inset, float width, int color) {
        float half = inset + width / 2;
        float corner = Math.max(0, Math.min(mCorner, mComplexImageView.getHeight() / 2f) - half);
        mRing.setStrokeWidth(width);
        mRing.setColor(color);
        canvas.drawRoundRect(mComplexImageView.getLeft() + half, mComplexImageView.getTop() + half,
                mComplexImageView.getRight() - half, mComplexImageView.getBottom() - half, corner, corner, mRing);
    }

    /** Свет загорается, когда карточка уже выросла: пока она растёт, всё за её краями срезано. */
    private void light(boolean on) {
        if (mLighting != null) {
            mLighting.cancel();
            mLighting = null;
        }
        if (!on) {
            mHaloLevel = 0;
            return;
        }
        mLighting = ValueAnimator.ofFloat(mHaloLevel, 1);
        mLighting.setStartDelay(HALO_DELAY_MS);
        mLighting.setDuration(HALO_MS);
        mLighting.addUpdateListener(animation -> {
            mHaloLevel = (float) animation.getAnimatedValue();
            invalidate();
        });
        mLighting.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        light(false);
    }

    private void enableTitleAnimation(boolean enable) {
        enableTextAnimation(findViewById(R.id.title_text), enable);
    }

    private void enableContentAnimation(boolean enable) {
        enableTextAnimation(findViewById(R.id.content_text), enable);
    }

    private void enableTextAnimation(TextView view, boolean enable) {
        if (view == null) {
            return;
        }

        if (enable) {
            Runnable enableMarquee = () -> ViewUtil.enableMarquee(view);

            mHandler.postDelayed(enableMarquee, 1_000);

            view.setTag(enableMarquee);
        } else {
            if (view.getTag() instanceof Runnable) {
                mHandler.removeCallbacks((Runnable) view.getTag());
                view.setTag(null);
            }

            ViewUtil.disableMarquee(view);
        }
    }

    /**
     * Sets the badge text.
     */
    public void setBadgeText(String text) {
        if (mIsBadgeEnabled) {
            mComplexImageView.setBadgeText(text);
        }
    }

    /** Отметка «Новое» в углу картинки. */
    public void setNew(boolean isNew) {
        mComplexImageView.setNew(isNew);
    }

    public void setBadgeColor(int color) {
        mComplexImageView.setBadgeColor(color);
    }

    /**
     * Sets the progress.
     */
    public void setProgress(int percent) {
        mComplexImageView.setProgress(percent);
    }

    @Override
    public void setSelected(boolean selected) {
        if (selected != isSelected()) {
            light(selected);
        }
        super.setSelected(selected);
        invalidate();

        if (mIsCardTextAutoScrollEnabled) {
            enableTitleAnimation(selected);
            enableContentAnimation(selected);
        }

        enableVideoPreview(selected);
    }

    @Override
    public boolean performClick() {
        mComplexImageView.stopPlayback(true);

        return super.performClick();
    }

    @Override
    public boolean performLongClick() {
        mComplexImageView.stopPlayback(true);

        return super.performLongClick();
    }

    private void enableVideoPreview(boolean selected) {
        if (selected) {
            mComplexImageView.startPlayback();
        } else {
            mComplexImageView.stopPlayback();
        }
    }

    public void setPreview(Video video) {
        mComplexImageView.setPreview(video);
    }

    public void setMute(boolean muted) {
        mComplexImageView.setMute(muted);
    }

    public void setTitleLinesNum(int lines) {
        TextView titleView = findViewById(R.id.title_text);

        if (titleView == null || lines <= 0) {
            return;
        }

        titleView.setMaxLines(lines);
    }

    public void setContentLinesNum(int lines) {
        TextView contentView = findViewById(R.id.content_text);

        if (contentView == null || lines <= 0) {
            return;
        }

        contentView.setMaxLines(lines);
    }

    public void enableBadge(boolean enabled) {
        mIsBadgeEnabled = enabled;
    }

    public void enableTextAutoScroll(boolean enabled) {
        mIsCardTextAutoScrollEnabled = enabled;
    }

    public void setTextScrollSpeed(float speed) {
        ViewUtil.setTextScrollSpeed(findViewById(R.id.title_text), speed);
        ViewUtil.setTextScrollSpeed(findViewById(R.id.content_text), speed);
    }

    public void enableTitle(boolean enabled) {
        ViewUtil.enableView(findViewById(R.id.title_text), enabled);
    }

    public void enableContent(boolean enabled) {
        ViewUtil.enableView(findViewById(R.id.content_text), enabled);
    }

    /**
     * Enables or disables adjustment of view bounds on the main image.
     */
    @Override
    public void setMainImageAdjustViewBounds(boolean adjustViewBounds) {
        super.setMainImageAdjustViewBounds(adjustViewBounds);
        mComplexImageView.setMainImageAdjustViewBounds(adjustViewBounds);
    }

    /**
     * Sets the ScaleType of the main image.
     */
    @Override
    public void setMainImageScaleType(ScaleType scaleType) {
        super.setMainImageScaleType(scaleType);
        mComplexImageView.setMainImageScaleType(scaleType);
    }

    /**
     * Sets the layout dimensions of the ImageView.
     */
    @Override
    public void setMainImageDimensions(int width, int height) {
        super.setMainImageDimensions(width, height);
        mComplexImageView.setMainImageDimensions(width, height);
    }
}
