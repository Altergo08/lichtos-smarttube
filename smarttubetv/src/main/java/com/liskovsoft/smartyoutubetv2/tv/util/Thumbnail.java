package com.liskovsoft.smartyoutubetv2.tv.util;

import android.text.TextUtils;

import androidx.annotation.Nullable;

import com.bumptech.glide.load.model.GlideUrl;

/**
 * Картинка ролика, которую хранилище узнаёт под любым её адресом.
 *
 * YouTube вписывает в адрес авторской обложки время ответа, поэтому без этого
 * одна и та же обложка скачивалась бы заново при каждом открытии ленты.
 */
public class Thumbnail extends GlideUrl {
    private static final String TIME_FIELD = "sqp=";
    /** С этих знаков начинается размер картинки, до них идёт время. */
    private static final String SIZE_MARK = "-oaymw";
    /** Кадр эфира меняется под тем же именем, для него время важно. */
    private static final String LIVE_MARK = "_live.";
    private final String mKey;

    private Thumbnail(String url) {
        super(url);
        mKey = keyOf(url);
    }

    @Nullable
    public static Thumbnail from(@Nullable String url) {
        return TextUtils.isEmpty(url) ? null : new Thumbnail(url);
    }

    @Override
    public String getCacheKey() {
        return mKey;
    }

    static String keyOf(String url) {
        int time = url.indexOf(TIME_FIELD);
        int size = url.indexOf(SIZE_MARK, Math.max(time, 0));

        if (time == -1 || size <= time + TIME_FIELD.length() || url.contains(LIVE_MARK)) {
            return url;
        }

        int end = url.indexOf('&', size);

        return url.substring(0, time) + (end == -1 ? url.substring(size) : url.substring(size, end));
    }
}
