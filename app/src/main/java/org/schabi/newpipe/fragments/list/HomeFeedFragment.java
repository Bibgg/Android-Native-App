/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package org.schabi.newpipe.fragments.list;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import org.schabi.newpipe.BaseFragment;
import org.schabi.newpipe.R;

/**
 * YouTube mobile web Home surface hosted inside the app.
 *
 * This intentionally uses YouTube's own mobile website for its familiar Home,
 * Shorts, search, subscriptions and watch experience. Music remains a separate tab.
 */
public class HomeFeedFragment extends BaseFragment {
    private static final String HOME_URL = "https://m.youtube.com/";
    private static final String STATE_WEB_VIEW = "home_youtube_web_view";

    private WebView webView;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;

    @Nullable
    @Override
    public View onCreateView(@NonNull final LayoutInflater inflater,
                             @Nullable final ViewGroup container,
                             @Nullable final Bundle savedInstanceState) {
        final FrameLayout root = new FrameLayout(requireContext());

        swipeRefresh = new SwipeRefreshLayout(requireContext());
        swipeRefresh.setColorSchemeResources(R.color.primary);
        root.addView(swipeRefresh, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final FrameLayout webContainer = new FrameLayout(requireContext());
        swipeRefresh.addView(webContainer, new SwipeRefreshLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        webView = new WebView(requireContext());
        webView.setBackgroundColor(android.graphics.Color.BLACK);
        webContainer.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        progressBar = new ProgressBar(requireContext(), null,
                android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        webContainer.addView(progressBar, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3), android.view.Gravity.TOP));

        configureWebView();
        swipeRefresh.setOnRefreshListener(() -> webView.reload());

        if (savedInstanceState == null || !webView.restoreState(savedInstanceState).equals(webView)) {
            if (savedInstanceState == null) {
                webView.loadUrl(HOME_URL);
            }
        }
        return root;
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void configureWebView() {
        final WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(final WebView view, final int newProgress) {
                progressBar.setProgress(newProgress);
                progressBar.setVisibility(newProgress >= 100 ? View.GONE : View.VISIBLE);
                if (newProgress >= 100) {
                    swipeRefresh.setRefreshing(false);
                }
            }
        });
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(final WebView view, final String url,
                                      @Nullable final Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                progressBar.setVisibility(View.VISIBLE);
                swipeRefresh.setRefreshing(false);
            }

            @Override
            public void onPageFinished(final WebView view, final String url) {
                super.onPageFinished(view, url);
                progressBar.setVisibility(View.GONE);
                swipeRefresh.setRefreshing(false);
                hideLiveTiles(view);
            }

            @Override
            public boolean shouldOverrideUrlLoading(final WebView view,
                                                    final WebResourceRequest request) {
                final String scheme = request.getUrl().getScheme();
                // Keep YouTube navigation, sign-in and playback inside this Home surface.
                return !("https".equalsIgnoreCase(scheme)
                        || "http".equalsIgnoreCase(scheme));
            }
        });
    }

    /**
     * Hide obvious Live-labelled recommendation cards where the mobile site exposes
     * the label in its rendered card text. This is a UI-level safeguard, not a guarantee
     * that YouTube's server will never return a live stream.
     */
    private void hideLiveTiles(@NonNull final WebView view) {
        final String script = "(function(){"
                + "var selectors='ytm-video-with-context-renderer,ytm-rich-item-renderer,"
                + "ytm-compact-video-renderer,ytd-rich-item-renderer,ytd-video-renderer';"
                + "document.querySelectorAll(selectors).forEach(function(card){"
                + "var t=(card.innerText||card.textContent||'').toLowerCase();"
                + "if(t.indexOf('live now')>=0||t.indexOf('watching live')>=0"
                + "||t.indexOf('live stream')>=0){card.style.display='none';}"
                + "});})();";
        view.evaluateJavascript(script, null);
    }

    @Override
    public void onSaveInstanceState(@NonNull final Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) {
            webView.saveState(outState);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
            webView.resumeTimers();
        }
    }

    @Override
    public void onPause() {
        if (webView != null) {
            webView.onPause();
            webView.pauseTimers();
        }
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        if (swipeRefresh != null) {
            swipeRefresh.setOnRefreshListener(null);
        }
        if (webView != null) {
            webView.stopLoading();
            webView.loadUrl("about:blank");
            webView.clearHistory();
            webView.removeAllViews();
            webView.destroy();
            webView = null;
        }
        swipeRefresh = null;
        progressBar = null;
        super.onDestroyView();
    }

    private int dp(final int value) {
        return (int) (value * requireContext().getResources()
                .getDisplayMetrics().density + 0.5f);
    }
}
