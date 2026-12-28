package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrixColorFilter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.leanback.widget.Presenter;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

import java.util.ArrayList;
import java.util.List;

/** Плитка настроек: тёмный значок в цветном кружке, как в боковом меню. */
public class SettingsCardPresenter extends Presenter {
    private static final int[] TONES = {R.color.tone_rose, R.color.tone_sky, R.color.accent_from, R.color.tone_sun,
            R.color.tone_leaf, R.color.tone_coral, R.color.tone_blue};

    private List<SettingsItem> mItems = new ArrayList<>();

    /** По порядку плиток раздаются цвета, чтобы соседние не совпали. */
    public void setItems(List<SettingsItem> items) {
        mItems = items;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent) {
        Context context = parent.getContext();

        @SuppressLint("InflateParams")
        View container = LayoutInflater.from(context).inflate(R.layout.settings_card, null);
        TextView textView = container.findViewById(android.R.id.title);

        ViewUtil.setTextScrollSpeed(textView, MainUIData.instance(context).getCardTextScrollSpeed());

        container.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                ViewUtil.enableMarquee(textView);
            } else {
                ViewUtil.disableMarquee(textView);
            }
        });

        return new ViewHolder(container);
    }

    /** Белое на значке становится цветом light, чёрное - цветом dark: полутона внутри значка остаются видны. */
    private static ColorFilter recolor(int light, int dark) {
        return new ColorMatrixColorFilter(new float[] {
                (Color.red(light) - Color.red(dark)) / 255f, 0, 0, 0, Color.red(dark),
                0, (Color.green(light) - Color.green(dark)) / 255f, 0, 0, Color.green(dark),
                0, 0, (Color.blue(light) - Color.blue(dark)) / 255f, 0, Color.blue(dark),
                0, 0, 0, 1, 0});
    }

    @Override
    public void onBindViewHolder(ViewHolder viewHolder, Object item) {
        SettingsItem settingsItem = (SettingsItem) item;

        TextView textView = viewHolder.view.findViewById(android.R.id.title);

        textView.setText(settingsItem.title);

        if (settingsItem.imageResId > 0) {
            Context context = viewHolder.view.getContext();
            int tone = ContextCompat.getColor(context, TONES[Math.max(0, mItems.indexOf(settingsItem)) % TONES.length]);
            ImageView imageView = viewHolder.view.findViewById(R.id.settings_image);
            imageView.setBackgroundTintList(ColorStateList.valueOf(tone));
            imageView.setColorFilter(recolor(ContextCompat.getColor(context, R.color.accent_text), tone));
            imageView.setImageDrawable(ContextCompat.getDrawable(context, settingsItem.imageResId));
            imageView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onUnbindViewHolder(ViewHolder viewHolder) {
    }
}
