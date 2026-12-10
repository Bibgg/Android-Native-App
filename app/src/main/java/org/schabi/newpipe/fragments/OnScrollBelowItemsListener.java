package org.schabi.newpipe.fragments;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

/**
 * Recycler view scroll listener which requests another page before the user reaches the end.
 */
public abstract class OnScrollBelowItemsListener extends RecyclerView.OnScrollListener {
    private static final int PREFETCH_DISTANCE = 4;

    @Override
    public void onScrolled(@NonNull final RecyclerView recyclerView, final int dx, final int dy) {
        super.onScrolled(recyclerView, dx, dy);
        if (dy <= 0) {
            return;
        }

        final RecyclerView.LayoutManager layoutManager = recyclerView.getLayoutManager();
        if (layoutManager == null) {
            return;
        }

        final int totalItemCount = layoutManager.getItemCount();
        if (totalItemCount == 0) {
            return;
        }

        int lastVisibleItemPosition = RecyclerView.NO_POSITION;
        if (layoutManager instanceof LinearLayoutManager) {
            lastVisibleItemPosition = ((LinearLayoutManager) layoutManager)
                    .findLastVisibleItemPosition();
        } else if (layoutManager instanceof StaggeredGridLayoutManager) {
            final int[] positions = ((StaggeredGridLayoutManager) layoutManager)
                    .findLastVisibleItemPositions(null);
            if (positions != null) {
                for (final int position : positions) {
                    lastVisibleItemPosition = Math.max(lastVisibleItemPosition, position);
                }
            }
        }

        // Start fetching a little before the end so network latency does not leave a blank gap.
        if (lastVisibleItemPosition >= totalItemCount - 1 - PREFETCH_DISTANCE) {
            onScrolledDown(recyclerView);
        }
    }

    /**
     * Called when the recycler view is close to the last item.
     *
     * @param recyclerView the recycler view
     */
    public abstract void onScrolledDown(RecyclerView recyclerView);
}
