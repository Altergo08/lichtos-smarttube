package com.liskovsoft.youtubeapi.app.models.cached;

import androidx.annotation.NonNull;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.youtubeapi.videoinfo.models.TranslationLanguage;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Языки, на которые YouTube переводит субтитры. Список один на все ролики и почти не меняется, поэтому живёт между запусками.
 */
public class TranslationLanguagesCached {
    private static final String DELIM = "%tlc%";
    private static final long FRESH_MS = TimeUnit.DAYS.toMillis(7);
    private final String mUiLanguage; // на нём написаны названия
    private final long mTimeMs;
    private final List<TranslationLanguage> mItems;

    private static class Item extends TranslationLanguage {
        private final String mCode;
        private final String mName;

        private Item(String code, String name) {
            mCode = code;
            mName = name;
        }

        @Override
        public String getLanguageCode() {
            return mCode;
        }

        @Override
        public String getLanguageName() {
            return mName;
        }
    }

    public TranslationLanguagesCached(String uiLanguage, List<TranslationLanguage> items) {
        this(uiLanguage, System.currentTimeMillis(), items);
    }

    private TranslationLanguagesCached(String uiLanguage, long timeMs, List<TranslationLanguage> items) {
        mUiLanguage = uiLanguage;
        mTimeMs = timeMs;
        mItems = items;
    }

    public static TranslationLanguagesCached fromString(String spec) {
        if (spec == null) {
            return null;
        }

        String[] split = Helpers.split(spec, DELIM);
        List<TranslationLanguage> items = new ArrayList<>();

        for (int i = 2; i + 1 < split.length; i += 2) {
            String code = Helpers.parseStr(split, i);

            if (code != null) {
                items.add(new Item(code, Helpers.parseStr(split, i + 1)));
            }
        }

        return items.isEmpty() ? null : new TranslationLanguagesCached(Helpers.parseStr(split, 0), Helpers.parseLong(split, 1), items);
    }

    @NonNull
    @Override
    public String toString() {
        List<Object> parts = new ArrayList<>();
        parts.add(mUiLanguage);
        parts.add(mTimeMs);

        for (TranslationLanguage item : mItems) {
            parts.add(item.getLanguageCode());
            parts.add(item.getLanguageName());
        }

        return Helpers.merge(DELIM, parts.toArray());
    }

    public List<TranslationLanguage> getItems() {
        return mItems;
    }

    public boolean isIn(String uiLanguage) {
        return Helpers.equals(mUiLanguage, uiLanguage);
    }

    public boolean isFresh() {
        long ageMs = System.currentTimeMillis() - mTimeMs;

        return ageMs >= 0 && ageMs < FRESH_MS;
    }
}
