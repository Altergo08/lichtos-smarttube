package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.code;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Экран с кодом, который вводят на телефоне: слева что делать, справа QR-код. */
public abstract class CodeFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        return inflater.inflate(R.layout.code_screen, container, false);
    }

    protected void setTitle(@StringRes int titleResId) {
        this.<TextView>find(R.id.code_title).setText(titleResId);
    }

    /** @param hint пояснение над кодом */
    protected void setCode(CharSequence hint, @Nullable String code, @Nullable String link) {
        TextView codeView = find(R.id.code_value);
        this.<TextView>find(R.id.code_hint).setText(hint);
        codeView.setText(code);
        codeView.setVisibility(TextUtils.isEmpty(code) ? View.GONE : View.VISIBLE);
        QrView picture = find(R.id.code_picture);
        picture.setLink(link);
        picture.setVisibility(link != null ? View.VISIBLE : View.INVISIBLE);
    }

    protected void setButton(boolean isMain, @StringRes int titleResId, Runnable onClick) {
        View button = find(isMain ? R.id.code_main_button : R.id.code_second_button);
        button.<TextView>findViewById(android.R.id.title).setText(titleResId);
        button.setOnClickListener(view -> onClick.run());
        button.setVisibility(View.VISIBLE);
        if (isMain) {
            button.requestFocus();
        }
    }

    private <V extends View> V find(int id) {
        return requireView().findViewById(id);
    }
}
