package androidx.leanback.widget;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.LruCache;

/**
 * Свет вокруг выбранного. Размывается один раз в маленькую картинку, а на экран только растягивается:
 * размытие в каждом кадре слабому видеочипу не по силам.
 */
public final class Halo {
    /** Во сколько раз картинка мельче: она размытая, и этого не видно. */
    private static final float PART = 4;
    private static final LruCache<Long, Bitmap> READY = new LruCache<>(12);

    private final Paint mPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF mPlace = new RectF();

    /** @param spread на сколько свет выходит за края */
    public void draw(Canvas canvas, float left, float top, float right, float bottom, float corner, float spread,
            int color) {
        if (color >>> 24 == 0 || right <= left || bottom <= top) {
            return;
        }
        mPaint.setColor(color);
        mPlace.set(left - spread, top - spread, right + spread, bottom + spread);
        canvas.drawBitmap(get(right - left, bottom - top, corner, spread), null, mPlace, mPaint);
    }

    private static Bitmap get(float width, float height, float corner, float spread) {
        int w = Math.round((width + 2 * spread) / PART);
        int h = Math.round((height + 2 * spread) / PART);
        long key = ((long) w << 42) | ((long) h << 21) | (Math.round(corner / PART) << 10) | Math.round(spread / PART);
        Bitmap ready = READY.get(key);
        if (ready == null) {
            ready = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            // Размытие расходится в обе стороны от края, поэтому сама форма чуть больше выбранного
            float blur = spread / PART * 0.62f;
            float inset = spread / PART * 0.72f;
            paint.setMaskFilter(new BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL));
            new Canvas(ready).drawRoundRect(inset, inset, w - inset, h - inset, corner / PART, corner / PART, paint);
            READY.put(key, ready);
        }
        return ready;
    }
}
