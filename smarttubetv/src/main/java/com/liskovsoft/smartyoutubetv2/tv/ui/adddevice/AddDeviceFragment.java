package com.liskovsoft.smartyoutubetv2.tv.ui.adddevice;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.AddDevicePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.AddDeviceView;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.code.CodeFragment;

public class AddDeviceFragment extends CodeFragment implements AddDeviceView {
    private AddDevicePresenter mAddDevicePresenter;

    @Override
    public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);

        mAddDevicePresenter = AddDevicePresenter.instance(getContext());
        mAddDevicePresenter.setView(this);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);

        setTitle(R.string.device_link_title);
        setCode(getString(R.string.signin_view_title), null, null);
        setButton(true, R.string.signin_view_action_text, mAddDevicePresenter::onActionClicked);
        mAddDevicePresenter.onViewInitialized();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mAddDevicePresenter.onViewDestroyed();
    }

    @Override
    public void showCode(String userCode) {
        if (getView() != null) {
            setCode(getString(R.string.device_link_steps), userCode, null);
        }
    }

    @Override
    public void close() {
        if (getActivity() != null) {
            getActivity().finish();
        }
    }
}
