package com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers;

import android.content.Context;
import android.view.accessibility.CaptioningManager;
import android.view.accessibility.CaptioningManager.CaptioningChangeListener;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.BasePlayerController;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;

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
        FormatItem words = now == null || now.isDefault() 
                ? CaptionChoice.best(getPlayer().getSubtitleFormats(), getPlayerData().getLastSubtitleFormats()) : null;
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
}
