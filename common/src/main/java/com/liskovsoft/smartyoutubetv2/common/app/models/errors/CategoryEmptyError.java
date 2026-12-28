package com.liskovsoft.smartyoutubetv2.common.app.models.errors;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

import androidx.annotation.Nullable;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.utils.NetworkReturn;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

public class CategoryEmptyError implements ErrorFragmentData {
    private static final String TAG = CategoryEmptyError.class.getSimpleName();
    private final Context mContext;
    private final Throwable mError;
    private final boolean mOffline;

    public CategoryEmptyError(Context context, @Nullable Throwable error) {
        mContext = context;
        mError = error;
        mOffline = NetworkReturn.isOffline(context);
    }

    @Override
    public void onAction() {
        if (mOffline) {
            mContext.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } else {
            YTSignInPresenter.instance(mContext).start();
        }
    }

    @Override
    public String getMessage() {
        if (mOffline) {
            return mContext.getString(R.string.msg_offline);
        }
        if (mError != null && !Helpers.containsAny(mError.getMessage(), "fromNullable result is null")) {
            // Подробности нужны тому, кто чинит, а не тому, кто смотрит.
            Log.e(TAG, "Section isn't loaded: %s", Utils.getStackTraceAsString(mError));
            return mContext.getString(R.string.msg_youtube_silent);
        }
        return mContext.getString(R.string.msg_cant_load_content);
    }

    @Override
    public String getActionText() {
        if (mOffline) {
            return mContext.getString(R.string.action_open_wifi);
        }
        return mError != null && Helpers.startsWith(mError.getMessage(), "AuthError") ? mContext.getString(R.string.action_signin) : null;
    }
}
