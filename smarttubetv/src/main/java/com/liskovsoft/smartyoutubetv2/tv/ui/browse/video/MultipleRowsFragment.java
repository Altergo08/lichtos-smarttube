package com.liskovsoft.smartyoutubetv2.tv.ui.browse.video;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.leanback.app.RowsSupportFragment;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.ClassPresenterSelector;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.OnItemViewSelectedListener;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.Row;
import androidx.leanback.widget.RowPresenter;
import androidx.leanback.widget.RowPresenter.ViewHolder;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.ChannelHeaderPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.ChannelHeaderPresenter.ChannelHeaderCallback;
import com.liskovsoft.smartyoutubetv2.tv.presenter.ShortsCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.CustomListRowPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.RefreshHeaderPresenter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.OnItemLongPressedListener;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.interfaces.VideoSection;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.UriBackgroundManager;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public abstract class MultipleRowsFragment extends RowsSupportFragment implements VideoSection {
    private static final String TAG = MultipleRowsFragment.class.getSimpleName();
    private UriBackgroundManager mBackgroundManager;
    private ArrayObjectAdapter mRowsAdapter;
    private ListRowPresenter mRowPresenter;
    private Map<Integer, VideoGroupObjectAdapter> mVideoGroupAdapters;
    private final List<VideoGroup> mPendingUpdates = new ArrayList<>();
    private VideoGroupPresenter mMainPresenter;
    private VideoCardPresenter mCardPresenter;
    private ShortsCardPresenter mShortsPresenter;
    private RefreshHeaderPresenter mHeaderPresenter;
    /** Ряды прошлой ленты. Они стоят после свежих, пока те не займут их места. */
    private final Set<VideoGroupObjectAdapter> mOutdated = new HashSet<>();
    private boolean mIsRefreshing;
    private int mSelectedRowIndex = -1;
    private ChannelHeaderCallback mChannelHeaderCallback;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        mMainPresenter = getMainPresenter();
        mCardPresenter = new VideoCardPresenter();
        mShortsPresenter = new ShortsCardPresenter();
        mBackgroundManager = ((LeanbackActivity) getActivity()).getBackgroundManager();

        setupAdapter();
        setupEventListeners();
        applyPendingUpdates();
    }

    protected void addHeader(ChannelHeaderCallback callback) {
        mChannelHeaderCallback = callback;
    }

    protected abstract VideoGroupPresenter getMainPresenter();

    private void applyPendingUpdates() {
        // prevent modification within update method
        List<VideoGroup> copyArray = new ArrayList<>(mPendingUpdates);

        mPendingUpdates.clear();

        for (VideoGroup group : copyArray) {
            update(group);
        }

        showRefreshing(mIsRefreshing);
    }

    private void setupAdapter() {
        if (mVideoGroupAdapters == null) {
            mVideoGroupAdapters = new HashMap<>();
        }

        if (mRowsAdapter == null) {
            mRowPresenter = new CustomListRowPresenter();
            mRowPresenter.enableChildRoundedCorners(false);
            mHeaderPresenter = new RefreshHeaderPresenter();
            mRowPresenter.setHeaderPresenter(mHeaderPresenter);

            ClassPresenterSelector presenterSelector = new ClassPresenterSelector();
            presenterSelector.addClassPresenter(ListRow.class, mRowPresenter);
            presenterSelector.addClassPresenter(ChannelHeaderCallback.class, new ChannelHeaderPresenter());

            mRowsAdapter = new ArrayObjectAdapter(presenterSelector);
            setAdapter(mRowsAdapter);
        }
    }

    private void setupEventListeners() {
        setOnItemViewClickedListener(new ItemViewClickedListener());
        setOnItemViewSelectedListener(new ItemViewSelectedListener());
        mCardPresenter.setOnItemViewLongPressedListener(new ItemViewLongPressedListener());
        mShortsPresenter.setOnItemViewLongPressedListener(new ItemViewLongPressedListener());
    }

    @Override
    public void clear() {
        if (mRowsAdapter != null) {
            mRowsAdapter.clear();
            if (mChannelHeaderCallback != null) {
                mRowsAdapter.add(mChannelHeaderCallback);
            }
        }

        if (mVideoGroupAdapters != null) {
            mVideoGroupAdapters.clear();
        }

        mOutdated.clear();

        // Reset the position (bug appeared after fragment been reused)
        setPosition(mChannelHeaderCallback != null ? 1 : 0);
    }

    private void removeByIndex(int idx) {
        if (mRowsAdapter != null && mRowsAdapter.size() > idx) {
            ListRow row = (ListRow) mRowsAdapter.get(idx);
            mRowsAdapter.remove(row);
            VideoGroupObjectAdapter group = (VideoGroupObjectAdapter) row.getAdapter();
            mVideoGroupAdapters.values().remove(group);
        }
    }

    private void removeById(int id) {
        if (mRowsAdapter != null) {
            VideoGroupObjectAdapter needed = mVideoGroupAdapters.get(id);
            for (int i = 0; i < mRowsAdapter.size(); i++) {
                Object row = mRowsAdapter.get(i);

                if (row instanceof ListRow) {
                    VideoGroupObjectAdapter adapter = (VideoGroupObjectAdapter) ((ListRow) row).getAdapter();
                    if (adapter == needed) {
                        mRowsAdapter.remove(row);
                        mVideoGroupAdapters.remove(id);
                    }
                }
            }
        }
    }

    private int findPositionById(int id) {
        if (mRowsAdapter != null) {
            VideoGroupObjectAdapter needed = mVideoGroupAdapters.get(id);
            for (int i = 0; i < mRowsAdapter.size(); i++) {
                Object row = mRowsAdapter.get(i);

                if (row instanceof ListRow) {
                    VideoGroupObjectAdapter adapter = (VideoGroupObjectAdapter) ((ListRow) row).getAdapter();
                    if (adapter == needed) {
                        return i;
                    }
                }
            }
        }

        return -1;
    }

    private boolean isComputingLayout(VideoGroup group) {
        int action = group.getAction();

        // Attempt to fix: IllegalStateException: Cannot call this method while RecyclerView is computing a layout or scrolling
        if ((action == VideoGroup.ACTION_SYNC || action == VideoGroup.ACTION_REPLACE) && getVerticalGridView() != null) {
            if (getVerticalGridView().isComputingLayout()) {
                return true;
            }
            int position = findPositionById(group.getId());
            if (position != -1) {
                RecyclerView.ViewHolder viewHolder = getVerticalGridView().findViewHolderForAdapterPosition(position);
                if (viewHolder != null) {
                    Object nestedRecyclerView = Helpers.getField(viewHolder, "mNestedRecyclerView");
                    if (nestedRecyclerView instanceof WeakReference) {
                        Object recyclerView = ((WeakReference<?>) nestedRecyclerView).get();
                        return recyclerView instanceof RecyclerView && ((RecyclerView) recyclerView).isComputingLayout();
                    }
                }
            }
        }

        return false;
    }

    @Override
    public boolean isEmpty() {
        if (mRowsAdapter == null) {
            return mPendingUpdates.isEmpty();
        }

        return mRowsAdapter.size() == 0;
    }

    @Override
    public void update(VideoGroup group) {
        if (isComputingLayout(group)) {
            return;
        }

        if (mVideoGroupAdapters == null) {
            mPendingUpdates.add(group);
            return;
        }

        // Correct position depending on the search bar presence
        if (group.getPosition() != -1 && mChannelHeaderCallback != null) {
            group.setPosition(group.getPosition() + 1);
        }

        int action = group.getAction();

        if (action == VideoGroup.ACTION_REPLACE) {
            if (group.getPosition() == -1) {
                clear();
            } else {
                removeById(group.getId());
            }
        } else if (action == VideoGroup.ACTION_REMOVE) {
            VideoGroupObjectAdapter adapter = mVideoGroupAdapters.get(group.getId());
            if (adapter != null) {
                adapter.remove(group);
            }
            return;
        } else if (action == VideoGroup.ACTION_SYNC) {
            VideoGroupObjectAdapter adapter = mVideoGroupAdapters.get(group.getId());
            if (adapter != null) {
                freeze(true);
                adapter.sync(group);
                freeze(false);
            }
            return;
        } else if (action == VideoGroup.ACTION_OUTDATE) {
            outdateRows();
            return;
        } else if (action == VideoGroup.ACTION_DROP_OUTDATED) {
            dropOutdatedRows();
            return;
        } else if (action == VideoGroup.ACTION_REDRAW) {
            for (VideoGroupObjectAdapter adapter : mVideoGroupAdapters.values()) {
                adapter.redraw(group);
            }
            return;
        }

        if (group.isEmpty()) {
            return;
        }

        VideoGroupObjectAdapter existingAdapter = GridFragmentHelper.findRelatedAdapter(getFreshAdapters(), group, this::freeze);

        int outdatedIndex = existingAdapter == null ? findOutdatedRow(group) : -1;

        if (outdatedIndex != -1) {
            replaceOutdatedRow(outdatedIndex, group);
        } else if (existingAdapter == null) {
            ListRow row = createRow(group);

            if (group.getPosition() == -1 || group.getPosition() > mRowsAdapter.size()) {
                mRowsAdapter.add(row);
            } else {
                mRowsAdapter.add(group.getPosition(), row);
            }
        } else {
            Log.d(TAG, "Continue row %s %s", group.getTitle(), System.currentTimeMillis());

            freeze(true);

            existingAdapter.add(group); // continue

            freeze(false);
        }

        restorePosition();
    }

    /** Дополнять можно только свежие ряды: прошлые вот-вот заменят. */
    private Map<Integer, VideoGroupObjectAdapter> getFreshAdapters() {
        if (mOutdated.isEmpty()) {
            return mVideoGroupAdapters;
        }

        Map<Integer, VideoGroupObjectAdapter> result = new HashMap<>(mVideoGroupAdapters);
        result.values().removeAll(mOutdated);
        return result;
    }

    private ListRow createRow(VideoGroup group) {
        HeaderItem rowHeader = new HeaderItem(group.getTitle());
        int videoGroupId = group.getId(); // Create unique int from category.

        VideoGroupObjectAdapter videoGroupAdapter = new VideoGroupObjectAdapter(group, group.isShorts() ? mShortsPresenter : mCardPresenter);

        mVideoGroupAdapters.put(videoGroupId, videoGroupAdapter);

        return new ListRow(rowHeader, videoGroupAdapter);
    }

    private void outdateRows() {
        mOutdated.clear();
        mOutdated.addAll(mVideoGroupAdapters.values());

        // Пока пульт не в ленте, обновлённая она открывается с начала
        if (!isContentFocused() && mRowsAdapter.size() > 0) {
            int first = mChannelHeaderCallback != null ? 1 : 0;
            setPosition(first);
            ViewHolder row = getRowViewHolder(first);
            if (row instanceof ListRowPresenter.ViewHolder) {
                ((ListRowPresenter.ViewHolder) row).getGridView().setSelectedPosition(0);
            }
        }
    }

    /**
     * Прошлый ряд, на место которого встанет свежий. Ряд под пультом годится, только если карточка в нём не сменится,
     * иначе он стоит, где стоял, а свежие ложатся вокруг.
     */
    private int findOutdatedRow(VideoGroup group) {
        if (mOutdated.isEmpty()) {
            return -1;
        }

        ItemBridgeAdapter.ViewHolder focused = getFocusedRow();
        int free = -1;

        for (int i = 0; i < mRowsAdapter.size(); i++) {
            Object item = mRowsAdapter.get(i);

            if (!(item instanceof ListRow) || !isOutdated((ListRow) item)) {
                continue;
            }

            if (focused == null || focused.getItem() != item) {
                free = free == -1 ? i : free;
            } else if (getCards(focused) != null && (isSameRow((ListRow) item, group) || isAtStart(i, getCards(focused)) && isSameKind((ListRow) item, group))) {
                return i;
            }
        }

        return free;
    }

    private static boolean isSameRow(ListRow row, VideoGroup group) {
        return Helpers.equals(row.getHeaderItem().getName(), group.getTitle()) && isSameKind(row, group);
    }

    private static boolean isSameKind(ListRow row, VideoGroup group) {
        VideoGroupObjectAdapter adapter = (VideoGroupObjectAdapter) row.getAdapter();
        return !adapter.isEmpty() && ((Video) adapter.get(0)).isShorts == group.isShorts();
    }

    /** Человек ещё никуда не ушёл с начала ленты, там и останется, даже если первый ряд теперь другой. */
    private boolean isAtStart(int index, ListRowPresenter.ViewHolder cards) {
        return cards.getGridView().getSelectedPosition() <= 0 && index == (mChannelHeaderCallback != null ? 1 : 0);
    }

    private boolean isOutdated(ListRow row) {
        return row.getAdapter() instanceof VideoGroupObjectAdapter && mOutdated.contains((VideoGroupObjectAdapter) row.getAdapter());
    }

    /** Ставит свежий ряд на место прошлого так, чтобы карточка под пультом не сдвинулась и не сменилась. */
    private void replaceOutdatedRow(int index, VideoGroup group) {
        ListRow row = (ListRow) mRowsAdapter.get(index);
        VideoGroupObjectAdapter adapter = (VideoGroupObjectAdapter) row.getAdapter();
        ItemBridgeAdapter.ViewHolder focused = getFocusedRow();
        ListRowPresenter.ViewHolder selected = focused != null && focused.getItem() == row ? getCards(focused) : null;
        boolean isSameRow = isSameRow(row, group);

        forgetOutdated(adapter);

        if (selected == null && !isSameRow) {
            mRowsAdapter.replace(index, createRow(group));
            return;
        }

        mVideoGroupAdapters.put(group.getId(), adapter);

        if (selected == null) {
            adapter.refresh(group);
            return;
        }

        int selectedCard = Math.max(0, selected.getGridView().getSelectedPosition());
        group.putFirst(new ArrayList<>(adapter.getAll().subList(0, Math.min(selectedCard + 1, adapter.size()))));
        mRowPresenter.freeze(selected, true);
        adapter.refresh(group);
        mRowPresenter.freeze(selected, false);

        if (!isSameRow) {
            row.setHeaderItem(new HeaderItem(group.getTitle()));
            if (selected.getHeaderViewHolder() != null) {
                mHeaderPresenter.onBindViewHolder(selected.getHeaderViewHolder(), row);
            }
        }
    }

    /** Свежая лента вся на экране. Из прошлой остаётся только ряд, в котором сейчас человек. */
    private void dropOutdatedRows() {
        ItemBridgeAdapter.ViewHolder focused = getFocusedRow();
        Object focusedRow = focused != null ? focused.getItem() : null;

        for (int i = mRowsAdapter.size() - 1; i >= 0; i--) {
            Object row = mRowsAdapter.get(i);
            if (row instanceof ListRow && isOutdated((ListRow) row) && row != focusedRow) {
                forgetOutdated((VideoGroupObjectAdapter) ((ListRow) row).getAdapter());
                mRowsAdapter.remove(row);
            }
        }

        mOutdated.clear();
    }

    private void forgetOutdated(VideoGroupObjectAdapter adapter) {
        mOutdated.remove(adapter);
        mVideoGroupAdapters.values().remove(adapter);
    }

    /** Ряд под пультом. Номер выбранного ряда не годится: пока новые ряды не разложены на экране, он указывает мимо. */
    private @Nullable ItemBridgeAdapter.ViewHolder getFocusedRow() {
        View row = getVerticalGridView() != null ? getVerticalGridView().getFocusedChild() : null;
        return row != null ? (ItemBridgeAdapter.ViewHolder) getVerticalGridView().getChildViewHolder(row) : null;
    }

    private static @Nullable ListRowPresenter.ViewHolder getCards(ItemBridgeAdapter.ViewHolder row) {
        ViewHolder cards = ((RowPresenter) row.getPresenter()).getRowViewHolder(row.getViewHolder());
        return cards instanceof ListRowPresenter.ViewHolder ? (ListRowPresenter.ViewHolder) cards : null;
    }

    private boolean isContentFocused() {
        return getVerticalGridView() != null && getVerticalGridView().hasFocus();
    }

    /** Колечко у названия первого ряда. */
    public void showRefreshing(boolean show) {
        mIsRefreshing = show;

        if (mHeaderPresenter == null || mRowsAdapter == null) {
            return;
        }

        Row marked = mHeaderPresenter.getRefreshing(); // за время обновления мог уехать с первого места
        Object first = mRowsAdapter.size() > 0 ? mRowsAdapter.get(0) : null;
        mHeaderPresenter.setRefreshing(show && first instanceof Row ? (Row) first : null);

        redrawHeader(marked);
        redrawHeader(first);
    }

    private void redrawHeader(@Nullable Object row) {
        int index = row != null ? mRowsAdapter.indexOf(row) : -1;
        ViewHolder holder = index != -1 && getVerticalGridView() != null ? getRowViewHolder(index) : null;

        if (holder != null && holder.getHeaderViewHolder() != null) {
            mHeaderPresenter.onBindViewHolder(holder.getHeaderViewHolder(), row);
        }
    }

    private void restorePosition() {
        setPosition(mSelectedRowIndex);

        // Maybe we don't need to load next group since all rows already fetched?
    }

    @Override
    public int getPosition() {
        return getSelectedPosition();
    }

    @Override
    public void setPosition(int index) {
        if (index < 0) {
            return;
        }

        if (mRowsAdapter != null && index < mRowsAdapter.size()) {
            setSelectedPosition(index, false);
            mSelectedRowIndex = -1;
        } else {
            mSelectedRowIndex = index;
        }
    }

    @Override
    public void selectItem(Video item) {
        // NOP
    }

    /**
     * Disable scrolling on partially updated rows. This prevent cards from misbehaving.
     */
    private void freeze(boolean freeze) {
        // Disable scrolling on partially updated rows. This prevent controls from misbehaving.
        if (mRowPresenter != null) {
            ViewHolder vh = getRowViewHolder(getSelectedPosition());
            if (vh instanceof ListRowPresenter.ViewHolder) {
                mRowPresenter.freeze(vh, freeze);
            }
        }
    }

    private MainUIData getMainUIData() {
        return MainUIData.instance(getContext());
    }

    private final class ItemViewLongPressedListener implements OnItemLongPressedListener {
        @Override
        public void onItemLongPressed(Presenter.ViewHolder itemViewHolder, Object item) {

            if (item instanceof Video) {
                mMainPresenter.onVideoItemLongClicked((Video) item);
            } else {
                Toast.makeText(getActivity(), item.toString(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private final class ItemViewClickedListener implements androidx.leanback.widget.OnItemViewClickedListener {
        @Override
        public void onItemClicked(Presenter.ViewHolder itemViewHolder, Object item,
                                  RowPresenter.ViewHolder rowViewHolder, Row row) {

            if (item instanceof Video) {
                mMainPresenter.onVideoItemClicked((Video) item);
            } else {
                Toast.makeText(getActivity(), item.toString(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private final class ItemViewSelectedListener implements OnItemViewSelectedListener {
        @Override
        public void onItemSelected(Presenter.ViewHolder itemViewHolder, Object item,
                                   RowPresenter.ViewHolder rowViewHolder, Row row) {
            if (item instanceof Video) {
                mBackgroundManager.setBackgroundFrom((Video) item);

                mMainPresenter.onVideoItemSelected((Video) item);

                checkScrollEnd((Video)item);
            }
        }

        private void checkScrollEnd(Video item) {
            for (VideoGroupObjectAdapter adapter : mVideoGroupAdapters.values()) {
                int index = adapter.indexOf(item);

                if (index != -1) {
                    int size = adapter.size();
                    if (index > (size - ViewUtil.ROW_SCROLL_CONTINUE_NUM)) {
                        mMainPresenter.onScrollEnd((Video) adapter.get(size - 1));
                    }
                    break;
                }
            }
        }
    }
}
