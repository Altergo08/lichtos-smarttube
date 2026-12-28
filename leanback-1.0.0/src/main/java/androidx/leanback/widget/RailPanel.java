package androidx.leanback.widget;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewOutlineProvider;

import androidx.core.content.ContextCompat;
import androidx.leanback.R;

/** Капсула под боковым меню. Карточки, уехавшие влево, прячутся под куском того же фона, что и на всём экране. */
public class RailPanel extends View {
    private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable mShade;
    private final int mShadeWidth;
    private final float mStart;
    private final float mTop;
    private final float mBottom;
    private final float mClosed;
    private final float mOpen;
    private final float mCorner;
    private float mOpenness;

    public RailPanel(Context context, AttributeSet attrs) {
        super(context, attrs);
        Resources res = getResources();
        mShade = ContextCompat.getDrawable(context, R.drawable.lb_rail_shade);
        mShadeWidth = res.getDimensionPixelSize(R.dimen.lb_rail_closed_width);
        mStart = res.getDimension(R.dimen.lb_rail_panel_start);
        mTop = res.getDimension(R.dimen.lb_rail_panel_top);
        mBottom = res.getDimension(R.dimen.lb_rail_panel_bottom);
        mClosed = res.getDimension(R.dimen.lb_rail_panel_closed);
        mOpen = res.getDimension(R.dimen.lb_rail_panel_open);
        mCorner = mClosed / 2;
        mFill.setColor(ContextCompat.getColor(context, R.color.lb_rail_panel));
        mEdge.setColor(ContextCompat.getColor(context, R.color.lb_panel_edge));
        mEdge.setStyle(Paint.Style.STROKE);
        mEdge.setStrokeWidth(res.getDimension(R.dimen.lb_panel_edge));
    }

    public void setOpenness(float openness) {
        if (mOpenness != openness) {
            mOpenness = openness;
            invalidate();
        }
    }

    /** Строки меню при прокрутке не вылезают за капсулу. */
    public void clip(View list) {
        list.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(Math.round(mStart), 0, Math.round(mStart + mOpen), view.getHeight(), mCorner);
            }
        });
        list.setClipToOutline(true);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        mShade.setBounds(0, 0, mShadeWidth, getHeight());
        mShade.draw(canvas);
        float right = mStart + mClosed + (mOpen - mClosed) * mOpenness;
        float bottom = getHeight() - mBottom;
        canvas.drawRoundRect(mStart, mTop, right, bottom, mCorner, mCorner, mFill);
        float half = mEdge.getStrokeWidth() / 2;
        canvas.drawRoundRect(mStart + half, mTop + half, right - half, bottom - half,
                mCorner - half, mCorner - half, mEdge);
    }

    @Override
    public boolean hasOverlappingRendering() {
        return false;
    }
}
