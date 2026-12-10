/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package org.schabi.newpipe.fragments.list;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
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

import org.schabi.newpipe.R;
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
import org.schabi.newpipe.util.HomeFeedLocationHelper;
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
    private static final int LOCATION_PERMISSION_REQUEST = 731;

    private Disposable shortsRequest;
    private SwipeRefreshLayout homeSwipeRefreshLayout;
    private ProgressBar localVideosProgress;
    private TextView localVideosStatus;
    private RecyclerView localVideosList;
    private InfoListAdapter localVideosAdapter;
    private Disposable localVideosRequest;
    private String resolvedLocality;
    private boolean locationPermissionRequested;

    /** Use full-width thumbnail cards like the YouTube Home feed. */
    // Keep this independent of the global list mode.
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
        requestHomeFeedLocation();
    }

    private void requestHomeFeedLocation() {
        if (HomeFeedLocationHelper.hasPermission(requireContext())) {
            resolveHomeFeedLocation();
        } else if (!locationPermissionRequested) {
            locationPermissionRequested = true;
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION_REQUEST);
        }
    }

    private void resolveHomeFeedLocation() {
        HomeFeedLocationHelper.resolveLocality(requireContext(), locality -> {
            if (!isAdded() || getView() == null) {
                return;
            }
            if (locality == null || locality.trim().isEmpty()) {
                showLocalVideosUnavailable();
                return;
            }
            resolvedLocality = locality;
            loadLocalVideos(locality);
        });
    }

    @Override
    public void onRequestPermissionsResult(final int requestCode,
                                           @NonNull final String[] permissions,
                                           @NonNull final int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                resolveHomeFeedLocation();
            } else {
                showLocalVideosUnavailable();
            }
        }
    }

    private void showLocalVideosUnavailable() {
        if (localVideosProgress != null) {
            localVideosProgress.setVisibility(View.GONE);
        }
        if (localVideosStatus != null) {
            localVideosStatus.setText("Allow approximate location to discover nearby videos");
        }
    }

    private void loadLocalVideos(@NonNull final String locality) {
        if (localVideosAdapter == null || localVideosStatus == null) {
            return;
        }
        if (localVideosRequest != null) {
            localVideosRequest.dispose();
        }
        localVideosStatus.setText("Videos near " + locality);
        localVideosProgress.setVisibility(View.VISIBLE);
        localVideosList.setVisibility(View.GONE);
        localVideosRequest = ExtractorHelper.searchFor(ServiceList.YouTube.getServiceId(),
                        locality + " Hindi Nepali", Collections.singletonList("videos"), "")
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe((@NonNull final SearchInfo result) -> {
                    if (!isAdded() || getView() == null) {
                        return;
                    }
                    final List<InfoItem> localVideos = new ArrayList<>();
                    for (final InfoItem item : result.getRelatedItems()) {
                        if (item instanceof StreamInfoItem
                                && !StreamTypeUtil.isLiveStream(
                                ((StreamInfoItem) item).getStreamType())) {
                            localVideos.add(item);
                        }
                    }
                    localVideosProgress.setVisibility(View.GONE);
                    if (localVideos.isEmpty()) {
                        localVideosStatus.setText("No nearby Hindi or Nepali videos found");
                    } else {
                        localVideosStatus.setText("Videos near " + locality);
                        localVideosList.setVisibility(View.VISIBLE);
                        localVideosAdapter.addInfoItemList(localVideos);
                    }
                }, error -> {
                    if (isAdded() && getView() != null) {
                        localVideosProgress.setVisibility(View.GONE);
                        localVideosStatus.setText("Nearby videos could not be loaded");
                    }
                });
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
        stopHomeRefresh();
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

        final TextView localTitle = new TextView(requireContext());
        localTitle.setText("Nearby videos");
        localTitle.setTextSize(20);
        localTitle.setGravity(Gravity.CENTER_VERTICAL);
        localTitle.setPadding(padding, dp(8), padding, dp(8));
        localTitle.setTypeface(localTitle.getTypeface(), android.graphics.Typeface.BOLD);
        header.addView(localTitle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final LinearLayout localStatusRow = new LinearLayout(requireContext());
        localStatusRow.setGravity(Gravity.CENTER_VERTICAL);
        localStatusRow.setOrientation(LinearLayout.HORIZONTAL);
        localVideosProgress = new ProgressBar(requireContext());
        localVideosStatus = new TextView(requireContext());
        localVideosStatus.setText("Finding videos near your area…");
        localVideosStatus.setPadding(padding, dp(12), padding, dp(12));
        localStatusRow.addView(localVideosProgress, new LinearLayout.LayoutParams(dp(36), dp(36)));
        localStatusRow.addView(localVideosStatus, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        header.addView(localStatusRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        localVideosList = new RecyclerView(requireContext());
        localVideosList.setLayoutManager(new LinearLayoutManager(
                requireContext(), RecyclerView.HORIZONTAL, false));
        localVideosList.setNestedScrollingEnabled(false);
        localVideosList.setOverScrollMode(View.OVER_SCROLL_NEVER);
        localVideosList.setVisibility(View.GONE);
        header.addView(localVideosList, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));

        localVideosAdapter = new InfoListAdapter(requireContext()) {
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
        localVideosAdapter.setItemViewMode(ItemViewMode.CARD);
        localVideosAdapter.setOnStreamSelectedListener(item -> {
            NavigationHelper.openVideoDetailFragment(requireContext(), getFM(),
                    item.getServiceId(), item.getUrl(), item.getName(),
                    new SinglePlayQueue(Collections.singletonList(item), 0), false, true);
        });
        localVideosList.setAdapter(localVideosAdapter);
        if (resolvedLocality != null) {
            loadLocalVideos(resolvedLocality);
        } else if (!HomeFeedLocationHelper.hasPermission(requireContext())) {
            showLocalVideosUnavailable();
        }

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
        if (localVideosRequest != null) {
            localVideosRequest.dispose();
            localVideosRequest = null;
        }
        localVideosAdapter = null;
        localVideosList = null;
        localVideosStatus = null;
        localVideosProgress = null;
        super.onDestroyView();
    }
}
