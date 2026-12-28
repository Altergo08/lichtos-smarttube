package com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers;

import android.content.Context;
import android.view.accessibility.CaptioningManager;
import android.view.accessibility.CaptioningManager.CaptioningChangeListener;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.BasePlayerController;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.track.SubtitleTrack;

import java.util.List;
import java.util.Locale;

/**
 * Приставка включила субтитры на минутку: человек отмотал назад, потому что не расслышал. Показывает их
 * и убирает вместе с приставкой. Свой выбор субтитров в настройках YouTube при этом не меняется.
 */
public class CaptionGlimpseController extends BasePlayerController {
    private CaptioningManager mCaptions;
    /** Субтитры включены здесь, значит, здесь же и выключаются. */
    private boolean mShown;
    private final CaptioningChangeListener mListener = new CaptioningChangeListener() {
        @Override
        public void onEnabledChanged(boolean enabled) {
            if (enabled) {
                show();
            } else {
                hide();
            }
        }
    };

    @Override
    public void onEngineInitialized() {
        if (mCaptions == null && getContext() != null) {
            mCaptions = (CaptioningManager) getContext().getApplicationContext().getSystemService(Context.CAPTIONING_SERVICE);
            mCaptions.addCaptioningChangeListener(mListener);
        }
    }

    @Override
    public void onEngineReleased() {
        mShown = false;
        if (mCaptions != null) {
            mCaptions.removeCaptioningChangeListener(mListener);
            mCaptions = null;
        }
    }

    private void show() {
        if (getPlayer() == null) {
            return;
        }
        FormatItem now = getPlayer().getSubtitleFormat();
        FormatItem words = now == null || now.isDefault() ? choose(getPlayer().getSubtitleFormats()) : null;
        if (words != null) {
            getPlayer().setFormat(words);
            mShown = true;
        }
    }

    private void hide() {
        if (mShown && getPlayer() != null) {
            getPlayer().setFormat(FormatItem.SUBTITLE_NONE);
        }
        mShown = false;
    }

    /** Сначала те, что человек уже включал, потом на его языке, потом перевод на него, потом хоть какие-то. */
    private FormatItem choose(List<FormatItem> all) {
        if (all == null) {
            return null;
        }
        for (FormatItem last : getPlayerData().getLastSubtitleFormats()) {
            if (!last.isDefault() && all.contains(last)) {
                return last;
            }
        }
        FormatItem best = null;
        int bestRank = 0;
        for (FormatItem one : all) {
            int rank = one.isDefault() ? 0 : rank(one.getLanguage());
            if (rank > bestRank) {
                best = one;
                bestRank = rank;
            }
        }
        return best;
    }

    private static int rank(String name) {
        if (name == null) {
            return 0;
        }
        boolean translated = SubtitleTrack.isAuto(name);
        Locale own = Locale.getDefault();
        String low = name.toLowerCase(own);
        if (low.startsWith(own.getDisplayLanguage(own).toLowerCase(own))
                || low.startsWith(own.getDisplayLanguage(Locale.ENGLISH).toLowerCase(own))) {
            return translated ? 3 : 4;
        }
        return translated ? 1 : 2;
    }
}
