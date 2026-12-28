package com.liskovsoft.smartyoutubetv2.common.utils.qr;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ImageSpan;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** QR-код на белой карточке. Рисуется прямо здесь, ссылка никуда не уходит. */
public final class QrDrawable extends Drawable {
    /** Светлая кайма вокруг кода: без неё камера его не узнаёт. */
    private static final int MARGIN = 4;
    private static final int INK = 0xFF17122B;

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean[][] mCells;
    private final float mCorner;

    private QrDrawable(boolean[][] cells, float corner) {
        mCells = cells;
        mCorner = corner;
    }

    /** @return null, если ссылка слишком длинная */
    @Nullable
    public static QrDrawable of(@Nullable String link, float corner) {
        boolean[][] cells = link != null ? QrCode.encode(link) : null;
        return cells != null ? new QrDrawable(cells, corner) : null;
    }

    /** Код внутри текста, а под ним сама ссылка. */
    public static CharSequence inText(String link, int side, float corner) {
        QrDrawable code = of(link, corner);
        if (code == null) {
            return link;
        }
        code.setBounds(0, 0, side, side);
        SpannableString text = new SpannableString(" \n\n" + link);
        text.setSpan(new ImageSpan(code), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        Rect box = getBounds();
        mPaint.setColor(Color.WHITE);
        canvas.drawRoundRect(box.left, box.top, box.right, box.bottom, mCorner, mCorner, mPaint);
        mPaint.setColor(INK);
        // Целое число точек на клетку: края чёткие, и камера не путается
        int cell = box.width() / (mCells.length + 2 * MARGIN);
        int edge = (box.width() - cell * mCells.length) / 2;
        for (int y = 0; y < mCells.length; y++) {
            for (int x = 0; x < mCells.length; x++) {
                if (mCells[y][x]) {
                    int left = box.left + edge + x * cell;
                    int top = box.top + edge + y * cell;
                    canvas.drawRect(left, top, left + cell, top + cell, mPaint);
                }
            }
        }
    }

    @Override
    public void setAlpha(int alpha) {
        // Полупрозрачный код камера не прочтёт
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter filter) {
        // Перекрашенный — тоже
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
