package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.panel;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.util.AttributeSet;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Заголовок, который переливается от сиреневого к голубому. */
public class PanelTitle extends AppCompatTextView {
    private float mShaded;

    public PanelTitle(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float width = getLayout() == null ? 0 : getLayout().getLineWidth(0);
        if (width != mShaded && width > 0) {
            mShaded = width;
            getPaint().setShader(new LinearGradient(0, 0, width, 0,
                    ContextCompat.getColor(getContext(), R.color.accent_from),
                    ContextCompat.getColor(getContext(), R.color.accent_to), Shader.TileMode.CLAMP));
        }
        super.onDraw(canvas);
    }
}
