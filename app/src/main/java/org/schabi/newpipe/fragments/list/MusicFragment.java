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
    private static final String[] SEARCH_QUERIES = {
            "हिंदी नए रिलीज़ गाने 2026 -अंग्रेज़ी -तमिल -नेपाली",
            "नेपाली नयाँ गीत नयाँ रिलिज २०८३ -अंग्रेजी -हिन्दी -तमिल",
            "தமிழ் புதிய பாடல்கள் 2026 புதிய வெளியீடு -ஆங்கிலம் -இந்தி -நேபாளி"
    };

    // Rotate through different native-language discovery searches on pull-to-refresh.
    private static final String[][] REFRESH_QUERIES = {
            {
                    "हिंदी नए गाने आज लोकप्रिय गीत -अंग्रेज़ी -तमिल -नेपाली",
                    "हिंदी नए रिलीज़ म्यूजिक वीडियो लोकप्रिय -अंग्रेज़ी -तमिल -नेपाली",
                    "हिंदी ट्रेंडिंग गाने नया म्यूजिक -अंग्रेज़ी -तमिल -नेपाली"
            },
            {
                    "नेपाली नयाँ गीत आजका लोकप्रिय गीत -अंग्रेज़ी -हिन्दी -तमिल",
                    "नेपाली नयाँ रिलिज म्युजिक भिडियो लोकप्रिय -अंग्रेज़ी -हिन्दी -तमिल",
                    "नेपाली ट्रेन्डिङ गीत नयाँ संगीत -अंग्रेज़ी -हिन्दी -तमिल"
            },
            {
                    "தமிழ் இன்று புதிய பாடல்கள் பிரபலமான பாடல்கள் -ஆங்கிலம் -இந்தி -நேபாளி",
                    "தமிழ் புதிய இசை காணொளிகள் சமீபத்திய பாடல்கள் -ஆங்கிலம் -இந்தி -நேபாளி",
                    "தமிழ் பிரபலமான புதிய பாடல்கள் இசை -ஆங்கிலம் -இந்தி -நேபாளி"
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
                    REFRESH_QUERIES[position]);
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
