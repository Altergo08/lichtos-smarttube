package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.PageRow;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.RowHeaderPresenter;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.browse.RailItem;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class IconHeaderItemPresenter extends RowHeaderPresenter {
    private static final String TAG = IconHeaderItemPresenter.class.getSimpleName();
    private final int mResId;
    private final String mIconUrl;
    private final Parting mParting;
    private Drawable mDefaultIcon;

    /** Узнаёт, отделён ли раздел чертой от тех, что ниже. */
    public interface Parting {
        boolean isParted();
    }

    public IconHeaderItemPresenter(int resId, String iconUrl) {
        this(resId, iconUrl, () -> false);
    }

    public IconHeaderItemPresenter(int resId, String iconUrl, Parting parting) {
        mResId = resId;
        mIconUrl = iconUrl;
        mParting = parting;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup viewGroup) {
        LayoutInflater inflater = (LayoutInflater) viewGroup.getContext()
                .getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        mDefaultIcon = new ColorDrawable(ContextCompat.getColor(viewGroup.getContext(), R.color.lb_grey));

        View view = inflater.inflate(R.layout.icon_header_item, viewGroup, false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(Presenter.ViewHolder viewHolder, Object item) {
        HeaderItem headerItem;

        if (item instanceof PageRow) {
            headerItem = ((PageRow) item).getHeaderItem();
        } else {
            headerItem = ((ListRow) item).getHeaderItem();
        }

        View rootView = viewHolder.view;
        rootView.setFocusable(true);

        ((RailItem) rootView).setTinted(mIconUrl == null);
        ((RailItem) rootView).setTone(ContextCompat.getColor(rootView.getContext(), getTone()));
        ((RailItem) rootView).setParted(mParting.isParted());

        ImageView iconView = rootView.findViewById(R.id.header_icon);
        if (iconView != null) {
            if (mIconUrl != null) {
                Glide.with(rootView.getContext())
                        .load(mIconUrl)
                        .apply(ViewUtil.glideOptions().circleCrop().error(mDefaultIcon))
                        .listener(mErrorListener)
                        .into(iconView);

                //ViewUtil.makeMonochrome(iconView);
            } else {
                Drawable icon = mResId > 0 ? ContextCompat.getDrawable(rootView.getContext(), mResId) : mDefaultIcon;
                iconView.setImageDrawable(icon);
            }
        }

        TextView label = rootView.findViewById(R.id.header_label);
        if (label != null) {
            label.setText(headerItem.getName());
        }
    }

    private int getTone() {
        if (mResId == R.drawable.icon_subscriptions || mResId == R.drawable.icon_music) {
            return R.color.tone_rose;
        } else if (mResId == R.drawable.icon_history || mResId == R.drawable.icon_playlist) {
            return R.color.tone_sky;
        } else if (mResId == R.drawable.icon_shorts || mResId == R.drawable.icon_live) {
            return R.color.tone_coral;
        } else if (mResId == R.drawable.icon_kids_home || mResId == R.drawable.icon_channels) {
            return R.color.tone_sun;
        } else if (mResId == R.drawable.icon_sports || mResId == R.drawable.icon_notification) {
            return R.color.tone_leaf;
        } else if (mResId == R.drawable.icon_news || mResId == R.drawable.icon_blocked_channels) {
            return R.color.tone_blue;
        }
        return R.color.accent_from;
    }

    @Override
    public void onUnbindViewHolder(Presenter.ViewHolder viewHolder) {
        // NOP
    }

    // TODO: This is a temporary fix. Remove me when leanback onCreateViewHolder no longer sets the
    // mUnselectAlpha, and also assumes the xml inflation will return a RowHeaderView.
    @Override
    protected void onSelectLevelChanged(RowHeaderPresenter.ViewHolder holder) {
        ((RailItem) holder.view).setLevel(holder.getSelectLevel());
    }

    private final RequestListener<Drawable> mErrorListener = new RequestListener<Drawable>() {
        @Override
        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
            Log.e(TAG, "Glide load failed: " + e);
            return false;
        }

        @Override
        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
            return false;
        }
    };
}
