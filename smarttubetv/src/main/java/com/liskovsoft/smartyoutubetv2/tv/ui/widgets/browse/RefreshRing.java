package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.browse;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.SweepGradient;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Маленькое колечко: на экране прошлая лента, а свежая уже едет. */
public class RefreshRing extends Drawable {
    private static final long TURN_MS = 900;
    private static final float ARC = 250;
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int mSize;

    public RefreshRing(Context context) {
        mSize = context.getResources().getDimensionPixelSize(R.dimen.refresh_ring_size);
        float width = context.getResources().getDimension(R.dimen.refresh_ring_width);
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeCap(Paint.Cap.ROUND);
        mPaint.setStrokeWidth(width);
        int from = ContextCompat.getColor(context, R.color.accent_from);
        int to = ContextCompat.getColor(context, R.color.accent_to);
        mPaint.setShader(new SweepGradient(0, 0, new int[] {from, to, from}, null));
        setBounds(0, 0, mSize, mSize);
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        float half = (Math.min(getBounds().width(), getBounds().height()) - mPaint.getStrokeWidth()) / 2;
        canvas.save();
        canvas.translate(getBounds().exactCenterX(), getBounds().exactCenterY());
        canvas.rotate(360f * (SystemClock.uptimeMillis() % TURN_MS) / TURN_MS);
        canvas.drawArc(-half, -half, half, half, 0, ARC, false, mPaint);
        canvas.restore();
        // Крутится, только пока его видно: без рисования нет и следующего кадра
        invalidateSelf();
    }

    @Override
    public int getIntrinsicWidth() {
        return mSize;
    }

    @Override
    public int getIntrinsicHeight() {
        return mSize;
    }

    @Override
    public void setAlpha(int alpha) {
        mPaint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter filter) {
        mPaint.setColorFilter(filter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
