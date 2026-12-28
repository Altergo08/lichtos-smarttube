package com.liskovsoft.smartyoutubetv2.common.utils;

import android.content.Context;

import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.youtubeapi.service.YouTubeSignInService;

/** Действие не вышло. На экране — что делать человеку, технические подробности — в журнале. */
public final class FailureMessage {
    private static final String TAG = FailureMessage.class.getSimpleName();

    private FailureMessage() {
    }

    public static void show(Context context, Throwable error) {
        Log.e(TAG, "Action failed: %s", error);
        if (context == null) {
            return;
        }
        MessageHelpers.showMessage(context, NetworkReturn.isOffline(context) ? R.string.failed_offline
                : !YouTubeSignInService.instance().isSigned() ? R.string.msg_signed_users_only
                : R.string.failed_try_again);
    }
}
