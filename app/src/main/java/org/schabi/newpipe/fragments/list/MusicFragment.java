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
 * Home TV tab content: real YouTube Music search feeds for Hindi, Nepali and Tamil songs.
 */
public class MusicFragment extends BaseFragment {
    private static final String[] TAB_TITLES = {"हिंदी", "नेपाली", "தமிழ்"};
    private static final String[] MUSIC_LANGUAGES = {"hi", "ne", "ta"};
    private static final String[] SEARCH_QUERIES = {
            "हिंदी नए बॉलीवुड गाने 2026 आधिकारिक म्यूजिक वीडियो",
            "नेपाली नयाँ गीत २०८३ नयाँ म्युजिक भिडियो",
            "தமிழ் புதிய பாடல்கள் 2026 அதிகாரப்பூர்வ இசை காணொளிகள்"
    };

    // Rotate through native-language discovery searches on pull-to-refresh.
    // Keep every query in its own language so YouTube does not switch the feed to English.
    private static final String[][] REFRESH_QUERIES = {
            {
                    "हिंदी आज के नए बॉलीवुड गाने आधिकारिक वीडियो",
                    "हिंदी नए फिल्मी गाने लोकप्रिय म्यूजिक वीडियो",
                    "आज के लोकप्रिय हिंदी फिल्मी गाने"
            },
            {
                    "नेपाली आजका नयाँ गीत आधिकारिक म्युजिक भिडियो",
                    "नेपाली नयाँ लोक दोहोरी आधुनिक गीत",
                    "आजका लोकप्रिय नेपाली आधुनिक गीत"
            },
            {
                    "தமிழ் இன்று புதிய பாடல்கள் அதிகாரப்பூர்வ இசை வீடியோ",
                    "தமிழ் புதிய திரைப்பட பாடல்கள்",
                    "இன்றைய பிரபலமான தமிழ் பாடல்கள் புதிய இசை வீடியோக்கள்"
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
        tabs.setTabMode(TabLayout.MODE_FIXED);
        tabs.setTabGravity(TabLayout.GRAVITY_FILL);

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
                    new String[]{YoutubeSearchQueryHandlerFactory.MUSIC_SONGS},
                    REFRESH_QUERIES[position],
                    MUSIC_LANGUAGES[position]);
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
