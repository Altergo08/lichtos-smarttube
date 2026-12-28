package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.Row;
import androidx.leanback.widget.RowHeaderPresenter;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.browse.RefreshRing;

/** Название ряда, рядом с которым может крутиться колечко обновления. */
public class RefreshHeaderPresenter extends RowHeaderPresenter {
    private Row mRefreshing;

    public RefreshHeaderPresenter() {
        setNullItemVisibilityGone(true);
    }

    /** Ряд с колечком или null, если обновлять нечего. */
    public void setRefreshing(Row row) {
        mRefreshing = row;
    }

    public Row getRefreshing() {
        return mRefreshing;
    }

    @Override
    public void onBindViewHolder(Presenter.ViewHolder viewHolder, Object item) {
        super.onBindViewHolder(viewHolder, item);

        TextView title = viewHolder.view.findViewById(R.id.row_header);
        if (title == null) {
            return;
        }
        light(title, ((ViewHolder) viewHolder).getSelectLevel());

        boolean refreshing = item != null && item == mRefreshing;
        if (refreshing) {
            title.setCompoundDrawablePadding(title.getResources().getDimensionPixelSize(R.dimen.refresh_ring_gap));
        }
        title.setCompoundDrawablesRelative(null, null, refreshing ? new RefreshRing(title.getContext()) : null, null);
    }

    @Override
    protected void onSelectLevelChanged(ViewHolder holder) {
        TextView title = holder.view.findViewById(R.id.row_header);
        if (title != null) {
            light(title, holder.getSelectLevel());
        }
    }

    /** Название ряда под пультом переливается, остальные спокойные. */
    private void light(TextView title, float level) {
        float width = title.getPaint().measureText(title.getText().toString());
        boolean lit = level > 0.5f && width > 0;
        if (lit || title.getPaint().getShader() != null) {
            title.getPaint().setShader(lit ? new LinearGradient(0, 0, width, 0,
                    ContextCompat.getColor(title.getContext(), R.color.accent_from),
                    ContextCompat.getColor(title.getContext(), R.color.accent_to), Shader.TileMode.CLAMP) : null);
            title.invalidate();
        }
    }
}
