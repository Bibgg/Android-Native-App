/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package org.schabi.newpipe.fragments.list;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.ListExtractor;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.kiosk.KioskInfo;
import org.schabi.newpipe.extractor.search.SearchInfo;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;
import org.schabi.newpipe.fragments.list.kiosk.DefaultKioskFragment;
import org.schabi.newpipe.info_list.InfoListAdapter;
import org.schabi.newpipe.info_list.ItemViewMode;
import org.schabi.newpipe.player.playqueue.SinglePlayQueue;
import org.schabi.newpipe.util.ExtractorHelper;
import org.schabi.newpipe.util.NavigationHelper;
import org.schabi.newpipe.util.StreamTypeUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

/**
 * Native YouTube-style Home feed. Full-width video cards keep thumbnails and metadata
 * together in one vertical feed; Shorts remain a shelf inside this same scroll surface.
 */
public class HomeFeedFragment extends DefaultKioskFragment {
    private Disposable shortsRequest;
    private SwipeRefreshLayout homeSwipeRefreshLayout;

    /** Use full-width thumbnail cards like the YouTube Home feed, independent of global list mode. */
    @Override
    protected ItemViewMode getItemViewMode() {
        return ItemViewMode.CARD;
    }

    @Override
    protected void initViews(@NonNull final View rootView,
                             @Nullable final Bundle savedInstanceState) {
        super.initViews(rootView, savedInstanceState);
        homeSwipeRefreshLayout = rootView.findViewById(R.id.home_swipe_refresh);
        if (homeSwipeRefreshLayout != null) {
            homeSwipeRefreshLayout.setOnRefreshListener(this::reloadContent);
        }
    }

    @Override
    public void handleResult(@NonNull final KioskInfo result) {
        super.handleResult(result);
        stopHomeRefresh();
    }

    @Override
    public void handleError() {
        super.handleError();
        stopHomeRefresh();
    }

    private void stopHomeRefresh() {
        if (homeSwipeRefreshLayout != null) {
            homeSwipeRefreshLayout.setRefreshing(false);
        }
    }

    /**
     * The Home surface is a videos-only discovery feed. Live streams belong exclusively
     * to the dedicated Subscriptions/Live tab, never to Home or its Shorts shelf.
     */
    @Override
    public void handleResult(@NonNull final KioskInfo result) {
        result.setRelatedItems(withoutLiveStreams(result.getRelatedItems()));
        super.handleResult(result);
    }

    @Override
    public void handleNextItems(
            @NonNull final ListExtractor.InfoItemsPage<StreamInfoItem> result) {
        final List<StreamInfoItem> videos = withoutLiveStreams(result.getItems());
        super.handleNextItems(new ListExtractor.InfoItemsPage<>(
                videos, result.getNextPage(), result.getErrors()));

        // A page containing only live streams must not create a dead end in Home.
        // Continue with the next page until regular videos arrive or the source ends.
        if (videos.isEmpty() && hasMoreItems()) {
            loadMoreItems();
        }
    }

    @NonNull
    private List<StreamInfoItem> withoutLiveStreams(
            @NonNull final List<StreamInfoItem> items) {
        final List<StreamInfoItem> videos = new ArrayList<>();
        for (final StreamInfoItem item : items) {
            if (!StreamTypeUtil.isLiveStream(item.getStreamType())) {
                videos.add(item);
            }
        }
        return videos;
    }

    @Nullable
    @Override
    protected Supplier<View> getListHeaderSupplier() {
        return this::createHomeHeader;
    }

    private View createHomeHeader() {
        final int padding = dp(16);
        final LinearLayout header = new LinearLayout(requireContext());
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(0, dp(8), 0, dp(8));

        final TextView title = new TextView(requireContext());
        title.setText("Shorts");
        title.setTextSize(20);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setPadding(padding, dp(8), padding, dp(8));
        title.setCompoundDrawablePadding(dp(8));
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        header.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final LinearLayout row = new LinearLayout(requireContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setOrientation(LinearLayout.HORIZONTAL);

        final ProgressBar progress = new ProgressBar(requireContext());
        final TextView status = new TextView(requireContext());
        status.setText("Loading Shorts…");
        status.setPadding(padding, dp(12), padding, dp(12));
        row.addView(progress, new LinearLayout.LayoutParams(dp(36), dp(36)));
        row.addView(status, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        header.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final RecyclerView shortsList = new RecyclerView(requireContext());
        shortsList.setLayoutManager(new LinearLayoutManager(
                requireContext(), RecyclerView.HORIZONTAL, false));
        shortsList.setNestedScrollingEnabled(false);
        shortsList.setOverScrollMode(View.OVER_SCROLL_NEVER);
        shortsList.setVisibility(View.GONE);
        header.addView(shortsList, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));

        final InfoListAdapter shortsAdapter = new InfoListAdapter(requireContext()) {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(
                    @NonNull final ViewGroup parent, final int viewType) {
                final RecyclerView.ViewHolder holder = super.onCreateViewHolder(parent, viewType);
                holder.itemView.setLayoutParams(new RecyclerView.LayoutParams(
                        dp(220), ViewGroup.LayoutParams.MATCH_PARENT));
                return holder;
            }
        };
        shortsAdapter.setItemViewMode(ItemViewMode.CARD);
        shortsAdapter.setOnStreamSelectedListener(item -> {
            NavigationHelper.openVideoDetailFragment(requireContext(), getFM(),
                    item.getServiceId(), item.getUrl(), item.getName(),
                    new SinglePlayQueue(Collections.singletonList(item), 0), false, true);
        });
        shortsList.setAdapter(shortsAdapter);

        if (shortsRequest != null) {
            shortsRequest.dispose();
        }
        shortsRequest = ExtractorHelper.searchFor(ServiceList.YouTube.getServiceId(),
                        "#shorts", Collections.singletonList("videos"), "")
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe((@NonNull final SearchInfo result) -> {
                    if (!isAdded() || getView() == null) {
                        return;
                    }
                    final List<InfoItem> shorts = new ArrayList<>();
                    for (final InfoItem item : result.getRelatedItems()) {
                        if (item instanceof StreamInfoItem
                                && !StreamTypeUtil.isLiveStream(
                                ((StreamInfoItem) item).getStreamType())) {
                            shorts.add(item);
                        }
                    }
                    progress.setVisibility(View.GONE);
                    if (shorts.isEmpty()) {
                        status.setText("Shorts are unavailable right now");
                    } else {
                        status.setVisibility(View.GONE);
                        shortsList.setVisibility(View.VISIBLE);
                        shortsAdapter.addInfoItemList(shorts);
                    }
                }, error -> {
                    progress.setVisibility(View.GONE);
                    status.setText("Shorts could not be loaded. Pull down to refresh.");
                });

        return header;
    }

    private int dp(final int value) {
        return (int) (value * requireContext().getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onDestroyView() {
        stopHomeRefresh();
        if (homeSwipeRefreshLayout != null) {
            homeSwipeRefreshLayout.setOnRefreshListener(null);
            homeSwipeRefreshLayout = null;
        }
        if (shortsRequest != null) {
            shortsRequest.dispose();
            shortsRequest = null;
        }
        super.onDestroyView();
    }
}
