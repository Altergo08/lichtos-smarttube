package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.code;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.common.utils.qr.QrDrawable;
import com.liskovsoft.smartyoutubetv2.tv.R;

/** QR-код на весь размер. */
public class QrView extends View {
    private QrDrawable mCode;

    public QrView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public void setLink(@Nullable String link) {
        mCode = QrDrawable.of(link, getResources().getDimension(R.dimen.panel_corner));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mCode != null) {
            mCode.setBounds(0, 0, getWidth(), getHeight());
            mCode.draw(canvas);
        }
    }
}
