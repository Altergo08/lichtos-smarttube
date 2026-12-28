package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.view.ViewGroup;

import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.RowPresenter;

import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class CustomListRowPresenter extends ListRowPresenter {
    public CustomListRowPresenter() {
        super(ViewUtil.FOCUS_ZOOM_FACTOR, ViewUtil.FOCUS_DIMMER_ENABLED);
        setShadowEnabled(false);
        setSelectEffectEnabled(ViewUtil.ROW_SELECT_EFFECT_ENABLED);
    }

    /** Свет вокруг выбранной карточки выходит за её края. */
    @Override
    protected RowPresenter.ViewHolder createRowViewHolder(ViewGroup parent) {
        RowPresenter.ViewHolder holder = super.createRowViewHolder(parent);
        ((ViewHolder) holder).getGridView().setClipChildren(false);
        return holder;
    }

    /** Затемнение соседних рядов выключено, а названию ряда всё равно надо знать, выбран ли он. */
    @Override
    protected void onSelectLevelChanged(RowPresenter.ViewHolder holder) {
        super.onSelectLevelChanged(holder);
        if (holder.getHeaderViewHolder() != null && !getSelectEffectEnabled()) {
            getHeaderPresenter().setSelectLevel(holder.getHeaderViewHolder(), holder.getSelectLevel());
        }
    }
}
