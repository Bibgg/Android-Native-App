/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.fragments.list;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentStatePagerAdapterMenuWorkaround;
import androidx.viewpager.widget.ViewPager;

import com.google.android.material.tabs.TabLayout;

import org.schabi.newpipe.BaseFragment;
import org.schabi.newpipe.R;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory;
import org.schabi.newpipe.fragments.list.search.SearchFragment;

/**
 * Music discovery hub backed by live YouTube Music searches.
 *
 * Year collections use YouTube Music's playlist result filter, so users get
 * real playlists that can be opened, played, and bookmarked. Language feeds
 * use the song/video filters and refresh with alternate native-language queries.
 */
public class MusicFragment extends BaseFragment {
    private static final String[] TAB_TITLES = {
            "2026 कलेक्शन", "2025 कलेक्शन", "हिंदी गाने",
            "नेपाली गीत", "தமிழ் பாடல்கள்", "म्यूजिक वीडियो"
    };

    private static final String[] SEARCH_FILTERS = {
            YoutubeSearchQueryHandlerFactory.MUSIC_PLAYLISTS,
            YoutubeSearchQueryHandlerFactory.MUSIC_PLAYLISTS,
            YoutubeSearchQueryHandlerFactory.MUSIC_SONGS,
            YoutubeSearchQueryHandlerFactory.MUSIC_SONGS,
            YoutubeSearchQueryHandlerFactory.MUSIC_SONGS,
            YoutubeSearchQueryHandlerFactory.MUSIC_VIDEOS
    };

    private static final String[] SEARCH_QUERIES = {
            "2026 best Hindi Nepali Tamil songs playlist hits official",
            "2025 best Hindi Nepali Tamil songs playlist hits official",
            "हिंदी नए बॉलीवुड गाने 2026 लोकप्रिय फिल्मी गाने",
            "नेपाली नयाँ गीत २०८३ लोकप्रिय म्युजिक गीत",
            "தமிழ் புதிய பாடல்கள் 2026 பிரபலமான பாடல்கள்",
            "2026 trending Hindi Nepali Tamil official music videos"
    };

    // Alternate queries keep pull-to-refresh useful instead of reloading the same feed.
    private static final String[][] REFRESH_QUERIES = {
            {
                    "2026 Hindi hit songs full playlist official",
                    "2026 Nepali new songs playlist official",
                    "2026 Tamil hit songs playlist official"
            },
            {
                    "2025 Bollywood hit songs full playlist official",
                    "2025 Nepali hit songs playlist official",
                    "2025 Tamil hit songs playlist official"
            },
            {
                    "आज के लोकप्रिय हिंदी फिल्मी गाने आधिकारिक वीडियो",
                    "हिंदी नए बॉलीवुड गाने 2026 म्यूजिक वीडियो",
                    "नए हिंदी रोमांटिक और पार्टी गाने"
            },
            {
                    "नेपाली आजका नयाँ गीत आधिकारिक म्युजिक भिडियो",
                    "नेपाली नयाँ लोक दोहोरी आधुनिक गीत",
                    "२०२६ का लोकप्रिय नेपाली गीत"
            },
            {
                    "தமிழ் இன்று புதிய பாடல்கள் அதிகாரப்பூர்வ இசை வீடியோ",
                    "தமிழ் புதிய திரைப்பட பாடல்கள்",
                    "2026 பிரபலமான தமிழ் பாடல்கள்"
            },
            {
                    "latest Hindi official music videos 2026",
                    "latest Nepali official music videos 2026",
                    "latest Tamil official music videos 2026"
            }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull final LayoutInflater inflater,
                             @Nullable final ViewGroup container,
                             @Nullable final Bundle savedInstanceState) {
        final LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);

        final TabLayout tabs = new TabLayout(requireContext());
        tabs.setTabMode(TabLayout.MODE_SCROLLABLE);
        tabs.setTabGravity(TabLayout.GRAVITY_CENTER);

        final ViewPager pager = new ViewPager(requireContext());
        pager.setId(R.id.music_language_pager);
        pager.setOffscreenPageLimit(1);

        root.addView(tabs, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(pager, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        pager.setAdapter(new MusicPagerAdapter(getChildFragmentManager()));
        tabs.setupWithViewPager(pager);
        return root;
    }

    private static final class MusicPagerAdapter extends
            FragmentStatePagerAdapterMenuWorkaround {
        private MusicPagerAdapter(@NonNull final FragmentManager fragmentManager) {
            super(fragmentManager, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT);
        }

        @NonNull
        @Override
        public Fragment getItem(final int position) {
            return SearchFragment.getInstance(
                    ServiceList.YouTube.getServiceId(),
                    SEARCH_QUERIES[position],
                    new String[]{SEARCH_FILTERS[position]},
                    REFRESH_QUERIES[position],
                    null);
        }

        @Nullable
        @Override
        public CharSequence getPageTitle(final int position) {
            return TAB_TITLES[position];
        }

        @Override
        public int getCount() {
            return TAB_TITLES.length;
        }
    }
}
