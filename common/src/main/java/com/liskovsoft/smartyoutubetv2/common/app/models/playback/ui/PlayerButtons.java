package com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui;

import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;

import java.util.ArrayList;
import java.util.List;

/** Кнопки плеера: что под полосой, а что лежит в панели «Ещё». */
public final class PlayerButtons {
    /** Больше в капсулу не помещается, остальное уходит в «Ещё». */
    private static final int MAX_TOOLS = 7;

    private static final PlayerButton[] MOVES = {
            new PlayerButton(R.id.lb_control_skip_previous, R.string.action_previous, PlayerTweaksData.PLAYER_BUTTON_PREVIOUS),
            new PlayerButton(R.id.lb_control_play_pause, R.string.action_play_pause, PlayerTweaksData.PLAYER_BUTTON_PLAY_PAUSE),
            new PlayerButton(R.id.lb_control_skip_next, R.string.action_next, PlayerTweaksData.PLAYER_BUTTON_NEXT)
    };

    /** Порядок здесь — это порядок на экране, в «Ещё» и в настройках. */
    private static final PlayerButton[] TOOLS = {
            new PlayerButton(R.id.lb_control_high_quality, R.string.playback_settings, PlayerTweaksData.PLAYER_BUTTON_HIGH_QUALITY),
            new PlayerButton(R.id.lb_control_closed_captioning, R.string.action_subtitles, PlayerTweaksData.PLAYER_BUTTON_SUBTITLES),
            new PlayerButton(R.id.action_video_speed, R.string.action_video_speed, PlayerTweaksData.PLAYER_BUTTON_VIDEO_SPEED),
            new PlayerButton(R.id.action_playlist_add, R.string.action_playlist_add, PlayerTweaksData.PLAYER_BUTTON_ADD_TO_PLAYLIST),
            new PlayerButton(R.id.action_info, R.string.action_video_info, PlayerTweaksData.PLAYER_BUTTON_VIDEO_INFO),
            new PlayerButton(R.id.action_thumbs_up, R.string.action_like, PlayerTweaksData.PLAYER_BUTTON_LIKE, true),
            new PlayerButton(R.id.action_thumbs_down, R.string.action_dislike, PlayerTweaksData.PLAYER_BUTTON_DISLIKE, true),
            new PlayerButton(R.id.action_chat, R.string.open_chat, PlayerTweaksData.PLAYER_BUTTON_CHAT),
            new PlayerButton(R.id.action_share, R.string.share_qr_link, PlayerTweaksData.PLAYER_BUTTON_SHARE),
            new PlayerButton(R.id.action_playback_queue, R.string.action_playback_queue, PlayerTweaksData.PLAYER_BUTTON_PLAYBACK_QUEUE),
            new PlayerButton(R.id.action_repeat, R.string.action_repeat_mode, PlayerTweaksData.PLAYER_BUTTON_REPEAT_MODE),
            new PlayerButton(R.id.action_search, R.string.action_search, PlayerTweaksData.PLAYER_BUTTON_SEARCH),
            new PlayerButton(R.id.action_screen_dimming, R.string.screen_dimming, PlayerTweaksData.PLAYER_BUTTON_SCREEN_DIMMING),
            new PlayerButton(R.id.action_sound_off, R.string.action_sound_off, PlayerTweaksData.PLAYER_BUTTON_SOUND_OFF, true),
            new PlayerButton(R.id.action_video_zoom, R.string.action_video_zoom, PlayerTweaksData.PLAYER_BUTTON_VIDEO_ZOOM),
            new PlayerButton(R.id.action_content_block, R.string.content_block_provider, PlayerTweaksData.PLAYER_BUTTON_CONTENT_BLOCK),
            new PlayerButton(R.id.action_seek_interval, R.string.seek_interval, PlayerTweaksData.PLAYER_BUTTON_SEEK_INTERVAL),
            new PlayerButton(R.id.action_afr, R.string.auto_frame_rate, PlayerTweaksData.PLAYER_BUTTON_AFR, true),
            new PlayerButton(R.id.action_rotate, R.string.video_rotate, PlayerTweaksData.PLAYER_BUTTON_VIDEO_ROTATE),
            new PlayerButton(R.id.action_flip, R.string.video_flip, PlayerTweaksData.PLAYER_BUTTON_VIDEO_FLIP, true),
            new PlayerButton(R.id.action_video_stats, R.string.action_debug_info, PlayerTweaksData.PLAYER_BUTTON_VIDEO_STATS, true)
    };

    private static final PlayerButton[] CHANNEL = {
            new PlayerButton(R.id.action_subscribe, R.string.action_subscribe, PlayerTweaksData.PLAYER_BUTTON_SUBSCRIBE),
            new PlayerButton(R.id.action_channel, R.string.action_channel, PlayerTweaksData.PLAYER_BUTTON_OPEN_CHANNEL),
            new PlayerButton(R.id.action_pip, R.string.run_in_background, PlayerTweaksData.PLAYER_BUTTON_PIP)
    };

    public static final class PlayerButton {
        public final int actionId;
        public final int titleResId;
        /** Бит в настройках. */
        public final int bit;
        /** Включается и выключается, а не открывает что-то. */
        public final boolean isSwitch;

        private PlayerButton(int actionId, int titleResId, int bit) {
            this(actionId, titleResId, bit, false);
        }

        private PlayerButton(int actionId, int titleResId, int bit, boolean isSwitch) {
            this.actionId = actionId;
            this.titleResId = titleResId;
            this.bit = bit;
            this.isSwitch = isSwitch;
        }
    }

    private PlayerButtons() {
    }

    /** Назад, пауза, вперёд. */
    public static List<PlayerButton> getMoves(PlayerTweaksData settings) {
        return pick(MOVES, settings, true);
    }

    /** Инструменты, которым хватило места под полосой. */
    public static List<PlayerButton> getTools(PlayerTweaksData settings) {
        List<PlayerButton> enabled = pick(TOOLS, settings, true);
        return enabled.subList(0, Math.min(MAX_TOOLS, enabled.size()));
    }

    /** Всё про канал и окошко: правая капсула. */
    public static List<PlayerButton> getChannel(PlayerTweaksData settings) {
        return pick(CHANNEL, settings, true);
    }

    /** То, чего под полосой нет. */
    public static List<PlayerButton> getRest(PlayerTweaksData settings) {
        List<PlayerButton> result = pick(TOOLS, settings, true);
        result.removeAll(getTools(settings));
        result.addAll(pick(TOOLS, settings, false));
        result.addAll(pick(CHANNEL, settings, false));
        return result;
    }

    public static List<PlayerButton> getAll() {
        List<PlayerButton> result = new ArrayList<>();
        for (PlayerButton[] group : new PlayerButton[][] {MOVES, TOOLS, CHANNEL}) {
            for (PlayerButton button : group) {
                result.add(button);
            }
        }
        return result;
    }

    private static List<PlayerButton> pick(PlayerButton[] from, PlayerTweaksData settings, boolean enabled) {
        List<PlayerButton> result = new ArrayList<>();
        for (PlayerButton button : from) {
            if (settings.isPlayerButtonEnabled(button.bit) == enabled) {
                result.add(button);
            }
        }
        return result;
    }
}
