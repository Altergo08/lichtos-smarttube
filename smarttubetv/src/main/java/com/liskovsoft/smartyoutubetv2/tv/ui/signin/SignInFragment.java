package com.liskovsoft.smartyoutubetv2.tv.ui.signin;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.SignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.SignInView;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.code.CodeFragment;

public class SignInFragment extends CodeFragment implements SignInView {
    private SignInPresenter mSignInPresenter;

    @Override
    public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);

        mSignInPresenter = SignInPresenter.instance(getContext());
        mSignInPresenter.setView(this);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);

        setTitle(R.string.signin_title);
        load();
    }

    private void load() {
        setCode(getString(R.string.signin_view_title), null, null);
        setButton(true, R.string.signin_view_action_text, mSignInPresenter::onActionClicked);
        mSignInPresenter.onViewInitialized();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mSignInPresenter.onViewDestroyed();
    }

    @Override
    public void showCode(String userCode, String signInUrl) {
        showCode(userCode, signInUrl, null);
    }

    @Override
    public void showCode(String userCode, String signInUrl, String fullSignInUrl) {
        if (getView() == null) {
            return;
        }

        // Без адреса вместо кода приходит текст ошибки, и он не для людей
        if (TextUtils.isEmpty(signInUrl) || TextUtils.isEmpty(userCode)) {
            setCode(getString(R.string.signin_failed), null, null);
            setButton(true, R.string.try_again, this::load);
            return;
        }

        String link = fullSignInUrl != null ? fullSignInUrl : signInUrl;
        setCode(getString(R.string.signin_steps, signInUrl.replace("https://", "")), userCode, link);
        setButton(false, R.string.login_from_browser, () -> Utils.openLinkExt(getContext(), link));
    }

    @Override
    public void close() {
        if (getActivity() != null) {
            getActivity().finish();
        }
    }
}
