/*
 * Copyright (C) 2017 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build.VERSION;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import androidx.annotation.RestrictTo;
import androidx.core.content.ContextCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.leanback.widget.Halo;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.SeekBarSegment;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static androidx.annotation.RestrictTo.Scope.LIBRARY_GROUP;

/**
 * Replacement of SeekBar, has two bar heights and two thumb size when focused/not_focused.
 * The widget does not deal with KeyEvent, it's client's responsibility to set a key listener.
 * @hide
 */
@RestrictTo(LIBRARY_GROUP)
public final class SeekBar extends View {
    /**
     * @hide
     */
    @RestrictTo(LIBRARY_GROUP)
    public abstract static class AccessibilitySeekListener {
        /**
         * Called to perform AccessibilityNodeInfoCompat.ACTION_SCROLL_FORWARD
         */
        public abstract boolean onAccessibilitySeekForward();
        /**
         * Called to perform AccessibilityNodeInfoCompat.ACTION_SCROLL_BACKWARD
         */
        public abstract boolean onAccessibilitySeekBackward();
        /**
         * Touch event handling
         */
        public abstract boolean onAccessibilitySeekProgress(int progress);
    }

    /** Цветной отрезок поверх полосы, в долях её длины. */
    private static class Span {
        private final float start;
        private final float end;
        private final int color;

        private Span(float start, float end, int color) {
            this.start = start;
            this.end = end;
            this.color = color;
        }
    }

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mPlayedPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Halo mHalo = new Halo();
    private final Matrix mShade = new Matrix();
    private final Rect mWaveSource = new Rect();
    private final RectF mWavePlace = new RectF();
    private final int mPlayedFrom;
    private final int mPlayedTo;
    private final int mRestColor;
    private final int mHandleColor;
    private final int mHaloColor;
    private final float mHaloSpread;
    private final float mThickness;
    private final float mFocusedThickness;
    private final float mHandleWidth;
    private final float mHandleHeight;
    private final float mFocusedHandleHeight;
    private final float mHandleGap;
    private final float mChapterGap;

    private int mProgress;
    private int mSecondProgress;
    private int mMax;
    private int mBufferColor;

    private final List<Span> mSpans = new ArrayList<>();
    private final List<Float> mGaps = new ArrayList<>();

    private AccessibilitySeekListener mAccessibilitySeekListener;

    private static final int FLAT_MS = 300;
    private static final int WAVE_MS = 1200;
    private static final int NO_COLOR = 0;
    private final Path mWave = new Path();
    /** Готовая волна во всю полосу: в кадре только сдвигается, иначе видеочип чертил бы её заново. */
    private Bitmap mWaveStrip;
    private final float mWaveLength;
    private final float mWaveSwing;
    private boolean mPlaying;
    private long mPlayingChangedMs;
    private boolean mAsleep;
    private final ViewTreeObserver.OnPreDrawListener mWaker = () -> {
        if (mAsleep && isSeen()) {
            mAsleep = false;
            invalidate();
        }
        return true;
    };

    public SeekBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWillNotDraw(false);
        Resources res = getResources();
        mPlayedFrom = ContextCompat.getColor(context, R.color.accent_from);
        mPlayedTo = ContextCompat.getColor(context, R.color.accent_to);
        mRestColor = ContextCompat.getColor(context, R.color.player_rest);
        mHandleColor = ContextCompat.getColor(context, R.color.white);
        mHaloColor = ContextCompat.getColor(context, R.color.rail_halo);
        mHaloSpread = res.getDimension(R.dimen.player_button_halo);
        mThickness = res.getDimension(R.dimen.player_line);
        mFocusedThickness = res.getDimension(R.dimen.player_line_focused);
        mHandleWidth = res.getDimension(R.dimen.player_handle_width);
        mHandleHeight = res.getDimension(R.dimen.player_handle_height);
        mFocusedHandleHeight = res.getDimension(R.dimen.player_handle_height_focused);
        mHandleGap = res.getDimension(R.dimen.player_handle_gap);
        mChapterGap = res.getDimension(R.dimen.player_chapter_gap);
        mWaveLength = res.getDimension(R.dimen.player_wave_length);
        mWaveSwing = res.getDimension(R.dimen.player_wave_swing);
        mPlayedPaint.setStrokeCap(Paint.Cap.ROUND);
        mPlayedPaint.setShader(new LinearGradient(0, 0, 1, 0, mPlayedFrom, mPlayedTo, Shader.TileMode.CLAMP));
    }

    /** Пока видео идёт, пройденная часть полосы бежит волной, на паузе распрямляется. */
    public void setPlaying(boolean playing) {
        if (mPlaying != playing) {
            mPlaying = playing;
            mPlayingChangedMs = SystemClock.uptimeMillis();
            invalidate();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(mWaker);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(mWaker);
        super.onDetachedFromWindow();
    }

    /** Панель плеера прячется прозрачностью, поэтому обычной проверки видимости мало. */
    private boolean isSeen() {
        if (!isShown()) {
            return false;
        }
        for (ViewParent view = getParent(); view instanceof View; view = view.getParent()) {
            if (((View) view).getAlpha() == 0) {
                return false;
            }
        }
        return getAlpha() > 0;
    }

    private float getThickness() {
        return isFocused() ? mFocusedThickness : mThickness;
    }

    /** Концы полосы не прижаты к краям: иначе ручку в начале и в конце срезало бы. */
    private float toX(float part) {
        float edge = mHandleWidth / 2;
        return edge + part * (getWidth() - 2 * edge);
    }

    public float getHandleX() {
        return toX(mMax > 0 ? mProgress / (float) mMax : 0);
    }

    private void drawPlayed(Canvas canvas, float end) {
        float half = getThickness() / 2;
        float middle = getHeight() / 2f;
        long now = SystemClock.uptimeMillis();
        float turn = Math.min(1, (now - mPlayingChangedMs) / (float) FLAT_MS);
        float swing = mWaveSwing * (mPlaying ? turn : 1 - turn);
        if (end > 0) {
            mShade.setScale(end, 1);
            mPlayedPaint.getShader().setLocalMatrix(mShade);
            if (swing == 0) {
                mPlayedPaint.setStyle(Paint.Style.FILL);
                canvas.drawRoundRect(0, middle - half, end, middle + half, half, half, mPlayedPaint);
            } else {
                float phase = (1 - now % WAVE_MS / (float) WAVE_MS) * mWaveLength; // бежит вперёд, как видео
                if (swing == mWaveSwing) {
                    drawStrip(canvas, phase, end, middle);
                } else {
                    drawCurve(canvas, phase, end, middle, swing);
                }
                // Обрезанные края волны закругляются так же, как концы полосы
                mPlayedPaint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(half, waveAt(half + phase, swing) + middle, half, mPlayedPaint);
                canvas.drawCircle(end - half, waveAt(end - half + phase, swing) + middle, half, mPlayedPaint);
            }
        }
        if (swing > 0 || mPlaying) {
            // Под скрытой панелью волна спит: иначе она занимала бы процессор весь фильм
            mAsleep = !isSeen();
            if (!mAsleep) {
                postInvalidateOnAnimation();
            }
        }
    }

    /** Высота волны над серединой полосы. */
    private float waveAt(float x, float swing) {
        float half = mWaveLength / 2;
        float turn = x / half;
        float part = turn - (float) Math.floor(turn);
        return (((int) Math.floor(turn) & 1) == 0 ? 1 : -1) * swing * 4 * part * (1 - part);
    }

    private void drawStrip(Canvas canvas, float phase, float end, float middle) {
        float half = getThickness() / 2;
        if (mWaveStrip == null) {
            mWaveStrip = Bitmap.createBitmap((int) (getWidth() + 2 * mWaveLength), getHeight(), Bitmap.Config.ALPHA_8);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(getThickness());
            fillWave(0, mWaveStrip.getWidth(), middle, mWaveSwing);
            new Canvas(mWaveStrip).drawPath(mWave, paint);
        }
        int from = (int) (half + phase);
        float shift = half + phase - from;
        int width = (int) Math.ceil(end - 2 * half);
        if (width <= 0) {
            return;
        }
        mWaveSource.set(from, 0, from + width + 1, mWaveStrip.getHeight());
        mWavePlace.set(half - shift, 0, half - shift + width + 1, getHeight());
        int saved = canvas.save();
        canvas.clipRect(half, 0, end - half, getHeight());
        canvas.drawBitmap(mWaveStrip, mWaveSource, mWavePlace, mPlayedPaint);
        canvas.restoreToCount(saved);
    }

    private void drawCurve(Canvas canvas, float phase, float end, float middle, float swing) {
        float half = getThickness() / 2;
        fillWave(-phase, end, middle, swing);
        mPlayedPaint.setStyle(Paint.Style.STROKE);
        mPlayedPaint.setStrokeWidth(getThickness());
        int saved = canvas.save();
        canvas.clipRect(half, 0, end - half, getHeight());
        canvas.drawPath(mWave, mPlayedPaint);
        canvas.restoreToCount(saved);
    }

    private void fillWave(float from, float to, float middle, float swing) {
        float half = mWaveLength / 2;
        mWave.rewind();
        mWave.moveTo(from, middle);
        for (int side = 1; from < to; side = -side) {
            mWave.rQuadTo(half / 2, side * swing * 2, half, 0);
            from += half;
        }
    }

    /** Непройденная часть, разрезанная по главам. */
    private void drawRest(Canvas canvas, float start) {
        float from = start;
        for (float gap : mGaps) {
            float x = toX(gap);
            if (x - mChapterGap / 2 > from) {
                drawRestPart(canvas, from, x - mChapterGap / 2);
            }
            from = Math.max(from, x + mChapterGap / 2);
        }
        drawRestPart(canvas, from, getWidth());
    }

    private void drawRestPart(Canvas canvas, float from, float to) {
        if (to <= from) {
            return;
        }
        float half = getThickness() / 2;
        float middle = getHeight() / 2f;
        mPaint.setColor(mRestColor);
        canvas.drawRoundRect(from, middle - half, to, middle + half, half, half, mPaint);
        float loaded = Math.min(to, mMax > 0 ? toX(mSecondProgress / (float) mMax) : 0);
        if (loaded > from + 6 * half) {
            mPaint.setColor(mBufferColor);
            canvas.drawRoundRect(from, middle - half, loaded, middle + half, half, half, mPaint);
        }
    }

    @Override
    protected void onFocusChanged(boolean gainFocus,
            int direction, Rect previouslyFocusedRect) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect);
        mWaveStrip = null;
        invalidate();
    }

    @Override
    protected void onSizeChanged(final int w, final int h, final int oldw, final int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        mWaveStrip = null;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float middle = getHeight() / 2f;
        float x = getHandleX();
        float reach = mHandleWidth / 2 + mHandleGap;
        drawRest(canvas, x + reach);
        drawPlayed(canvas, x - reach);

        float half = getThickness() / 2;
        for (Span span : mSpans) {
            mPaint.setColor(span.color);
            float left = toX(span.start);
            canvas.drawRoundRect(left, middle - half, Math.max(toX(span.end), left + 2 * half), middle + half,
                    half, half, mPaint);
        }

        float height = (isFocused() ? mFocusedHandleHeight : mHandleHeight) / 2;
        float width = mHandleWidth / 2;
        mHalo.draw(canvas, x - width, middle - height, x + width, middle + height, width, mHaloSpread,
                isFocused() ? mHaloColor : NO_COLOR);
        mPaint.setColor(mHandleColor);
        canvas.drawRoundRect(x - width, middle - height, x + width, middle + height, width, width, mPaint);
    }

    /**
     * Set progress within 0 and {@link #getMax()}
     */
    public void setProgress(int progress) {
        if (progress > mMax) {
            progress = mMax;
        } else if (progress < 0) {
            progress = 0;
        }
        mProgress = progress;
        invalidate();
    }

    /**
     * Set secondary progress within 0 and {@link #getMax()}
     */
    public void setSecondaryProgress(int progress) {
        if (progress > mMax) {
            progress = mMax;
        } else if (progress < 0) {
            progress = 0;
        }
        mSecondProgress = progress;
        invalidate();
    }

    /**
     * Get progress within 0 and {@link #getMax()}
     */
    public int getProgress() {
        return mProgress;
    }

    /**
     * Get secondary progress within 0 and {@link #getMax()}
     */
    public int getSecondProgress() {
        return mSecondProgress;
    }

    /**
     * Get max value.
     */
    public int getMax() {
        return mMax;
    }

    /**
     * Set max value.
     */
    public void setMax(int max) {
        this.mMax = max;
        invalidate();
    }

    /**
     * Set color for second progress which is usually for buffering indication.
     */
    public void setSecondaryProgressColor(int color) {
        mBufferColor = color;
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        return SeekBar.class.getName();
    }

    public void setAccessibilitySeekListener(AccessibilitySeekListener listener) {
        mAccessibilitySeekListener = listener;
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle arguments) {
        if (mAccessibilitySeekListener != null) {
            switch (action) {
                case AccessibilityNodeInfoCompat.ACTION_SCROLL_FORWARD:
                    return mAccessibilitySeekListener.onAccessibilitySeekForward();
                case AccessibilityNodeInfoCompat.ACTION_SCROLL_BACKWARD:
                    return mAccessibilitySeekListener.onAccessibilitySeekBackward();
            }
        }
        return super.performAccessibilityAction(action, arguments);
    }

    /** Отрезки добавляются к прежним: главы и спонсорские вставки приходят порознь. */
    public void setSegments(List<SeekBarSegment> segments) {
        if (segments == null) {
            mSpans.clear();
            mGaps.clear();
        } else {
            for (SeekBarSegment segment : segments) {
                if (segment.endProgress < 0 || segment.startProgress < 0 || segment.startProgress >= 1) {
                    continue;
                }
                if (segment.isGap) {
                    mGaps.add(segment.startProgress);
                } else {
                    mSpans.add(new Span(segment.startProgress, Math.min(1, segment.endProgress), segment.color));
                }
            }
            Collections.sort(mGaps);
        }
        invalidate();
    }

    // Touch interceptor

    private int mScaledTouchSlop;
    private int mPaddingLeft;
    private int mPaddingRight;
    private int mTouchProgressOffset;
    private float mTouchDownX;
    private boolean mIsDragging;

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                mTouchDownX = event.getX();
                startDrag(event);
                break;

            case MotionEvent.ACTION_MOVE:
                if (mIsDragging) {
                    trackTouchEvent(event);
                } else {
                    final float x = event.getX();
                    if (Math.abs(x - mTouchDownX) > mScaledTouchSlop) {
                        startDrag(event);
                    }
                }
                break;

            case MotionEvent.ACTION_UP:
                if (mIsDragging) {
                    trackTouchEvent(event);
                    onStopTrackingTouch();
                    setPressed(false);
                } else {
                    // Touch up when we never crossed the touch slop threshold should
                    // be interpreted as a tap-seek to that location.
                    onStartTrackingTouch();
                    trackTouchEvent(event);
                    onStopTrackingTouch();
                }
                // ProgressBar doesn't know to repaint the thumb drawable
                // in its inactive state when the touch stops (because the
                // value has not apparently changed)
                invalidate();
                break;

            case MotionEvent.ACTION_CANCEL:
                if (mIsDragging) {
                    onStopTrackingTouch();
                    setPressed(false);
                }
                invalidate(); // see above explanation
                break;
        }
        return true;
    }

    private void startDrag(MotionEvent event) {
        setPressed(true);

        onStartTrackingTouch();
        trackTouchEvent(event);
        attemptClaimDrag();
    }

    private void setHotspot(float x, float y) {
        if (VERSION.SDK_INT < 21) {
            return;
        }

        final Drawable bg = getBackground();
        if (bg != null) {
            bg.setHotspot(x, y);
        }
    }
    
    private void trackTouchEvent(MotionEvent event) {
        final int x = Math.round(event.getX());
        final int y = Math.round(event.getY());
        final int width = getWidth();
        final int availableWidth = width;

        final float scale;
        float progress = 0.0f;
        if (x < mPaddingLeft) {
            scale = 0.0f;
        } else if (x > width - mPaddingRight) {
            scale = 1.0f;
        } else {
            scale = (x - mPaddingLeft) / (float) availableWidth;
            progress = mTouchProgressOffset;
        }

        final int range = getMax() - getMin();
        progress += scale * range + getMin();

        setHotspot(x, y);
        setProgress(Math.round(progress));
        if (mAccessibilitySeekListener != null) {
            mAccessibilitySeekListener.onAccessibilitySeekProgress(mProgress);
        }
    }

    /**
     * Tries to claim the user's drag motion, and requests disallowing any
     * ancestors from stealing events in the drag.
     */
    private void attemptClaimDrag() {
        //if (mParent != null) {
        //    mParent.requestDisallowInterceptTouchEvent(true);
        //}
    }

    /**
     * This is called when the user has started touching this widget.
     */
    void onStartTrackingTouch() {
        mIsDragging = true;
    }

    /**
     * This is called when the user either releases his touch or the touch is
     * canceled.
     */
    void onStopTrackingTouch() {
        mIsDragging = false;
    }

    public synchronized int getMin() {
        return 0;
    }
}
