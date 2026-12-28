package androidx.leanback.widget;

import android.os.SystemClock;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/**
 * Делает карточки и следующий ряд заранее, пока пользователь ничего не нажимает.
 * Иначе они создаются прямо во время прокрутки, и на слабой приставке это заметный рывок.
 */
public final class GridWarmer {
    /** Анимация выбора карточки идёт меньше этого времени: работа не должна попасть на неё. */
    private static final long QUIET_MS = 300;
    /** Между карточками остаётся место хотя бы для одного кадра. */
    private static final long STEP_MS = 24;
    /** Запас в пуле, в рядах. */
    private static final int SPARE_ROWS = 2;
    /** Больше этого не создаём: дальше хватает карточек от ушедших рядов. */
    private static final int MAX_MADE_ROWS = 4;
    private static final int MAX_MADE_CONTAINERS = 3;

    private final VerticalGridView mGrid;
    private final boolean mLayoutAhead;
    private final Runnable mStep = this::step;
    private long mLastMove;
    private boolean mScheduled;
    private boolean mAhead;
    private int mMadeCards;
    private int mMadeContainers;

    /**
     * @param layoutAhead раскладывать ли следующий ряд за нижним краем, пока сетка стоит
     */
    public static void attach(VerticalGridView grid, boolean layoutAhead) {
        new GridWarmer(grid, layoutAhead).listen();
    }

    private GridWarmer(VerticalGridView grid, boolean layoutAhead) {
        mGrid = grid;
        mLayoutAhead = layoutAhead;
    }

    private void listen() {
        mGrid.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView view, int state) {
                if (state != RecyclerView.SCROLL_STATE_IDLE) {
                    // В движении добавляется только то, что уже видно
                    mGrid.mLayoutManager.setSpaceAhead(0);
                    mAhead = false;
                }
                moved();
            }
        });
        mGrid.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
            @Override
            public void onChildViewAttachedToWindow(@NonNull View view) {
                moved();
            }

            @Override
            public void onChildViewDetachedFromWindow(@NonNull View view) {
            }
        });
        mGrid.mLayoutManager.setFocusMoveListener(this::moved);
    }

    private void moved() {
        mLastMove = SystemClock.uptimeMillis();
        schedule(QUIET_MS);
    }

    private void schedule(long delay) {
        if (!mScheduled) {
            mScheduled = true;
            mGrid.postDelayed(mStep, delay);
        }
    }

    private void step() {
        mScheduled = false;
        // Без фокуса окна поверх уже открывается ролик или диалог: главный поток нужен им
        if (!mGrid.isAttachedToWindow() || !mGrid.isShown() || !mGrid.hasWindowFocus()) {
            return;
        }
        long quiet = SystemClock.uptimeMillis() - mLastMove;
        if (quiet < QUIET_MS) {
            schedule(QUIET_MS - quiet);
        } else if (mGrid.getScrollState() == RecyclerView.SCROLL_STATE_IDLE && !mGrid.isComputingLayout()
                && (warmCard() || warmContainer() || layOutNext())) {
            schedule(STEP_MS);
        }
    }

    private boolean warmCard() {
        for (int i = 0; i < mGrid.getChildCount(); i++) {
            RecyclerView.ViewHolder holder = mGrid.getChildViewHolder(mGrid.getChildAt(i));
            ListRowPresenter.ViewHolder row = rowOf(holder);
            HorizontalGridView cards = row != null ? row.getGridView() : null;
            if (cards != null && cards.getChildCount() > 0
                    && make(cards, cards.getChildCount(), cards.getChildViewHolder(cards.getChildAt(0)))) {
                return true;
            }
        }
        return false;
    }

    private boolean make(HorizontalGridView cards, int perRow, RecyclerView.ViewHolder sample) {
        RecyclerView.RecycledViewPool pool = cards.getRecycledViewPool();
        int type = sample.getItemViewType();
        if (mMadeCards >= perRow * MAX_MADE_ROWS || pool.getRecycledViewCount(type) >= perRow * SPARE_ROWS) {
            return false;
        }
        mMadeCards++;
        return put(cards, pool, type);
    }

    private boolean warmContainer() {
        int last = mGrid.getChildCount() - 1;
        if (last < 0 || mMadeContainers >= MAX_MADE_CONTAINERS) {
            return false;
        }
        RecyclerView.ViewHolder holder = mGrid.getChildViewHolder(mGrid.getChildAt(last));
        RecyclerView.RecycledViewPool pool = mGrid.getRecycledViewPool();
        if (rowOf(holder) == null || pool.getRecycledViewCount(holder.getItemViewType()) > 0) {
            return false;
        }
        mMadeContainers++;
        return put(mGrid, pool, holder.getItemViewType());
    }

    private static boolean put(RecyclerView view, RecyclerView.RecycledViewPool pool, int type) {
        RecyclerView.Adapter<?> adapter = view.getAdapter();
        if (adapter == null) {
            return false;
        }
        int before = pool.getRecycledViewCount(type);
        pool.putRecycledView(adapter.createViewHolder(view, type));
        // Пул полон и карточку не взял: дальше стараться незачем
        return pool.getRecycledViewCount(type) > before;
    }

    private boolean layOutNext() {
        int last = mGrid.getChildCount() - 1;
        if (!mLayoutAhead || mAhead || last < 0) {
            return false;
        }
        mAhead = true;
        int hidden = mGrid.getChildAt(last).getBottom() - mGrid.getHeight();
        if (hidden < 0) {
            return false;
        }
        mGrid.mLayoutManager.setSpaceAhead(hidden + 1);
        mGrid.requestLayout();
        return true;
    }

    private static ListRowPresenter.ViewHolder rowOf(RecyclerView.ViewHolder holder) {
        if (!(holder instanceof ItemBridgeAdapter.ViewHolder)) {
            return null;
        }
        ItemBridgeAdapter.ViewHolder bridge = (ItemBridgeAdapter.ViewHolder) holder;
        if (!(bridge.getPresenter() instanceof RowPresenter)) {
            return null;
        }
        RowPresenter.ViewHolder row = ((RowPresenter) bridge.getPresenter()).getRowViewHolder(bridge.getViewHolder());
        return row instanceof ListRowPresenter.ViewHolder ? (ListRowPresenter.ViewHolder) row : null;
    }
}
