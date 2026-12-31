package com.android.dialer.app.calllog;

import android.os.Bundle;
import android.provider.CallLog.Calls;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;
import androidx.viewpager.widget.ViewPager;

import com.android.dialer.R;
import com.android.dialer.database.CallLogQueryHandler;
import com.android.dialer.main.impl.toolbar.MainToolbar;
import com.android.dialer.widget.LockableViewPager;
import com.google.android.material.tabs.TabLayout;

/** The native PenguinOS Recents screen, hosted by OldMainActivityPeer. */
public class NewCallLogFragment extends Fragment {
  private static final int PRIMARY_COUNT = 4;
  private static final int[] FILTERS = {
      CallLogQueryHandler.CALL_TYPE_ALL, Calls.INCOMING_TYPE, Calls.OUTGOING_TYPE,
      Calls.MISSED_TYPE, PenguinRecentsFilter.VOIP, PenguinRecentsFilter.RECORDED,
      PenguinRecentsFilter.SIM_1, PenguinRecentsFilter.SIM_2
  };
  private static final int[] TITLES = {
      R.string.call_log_all_title, R.string.penguin_recents_incoming,
      R.string.penguin_recents_outgoing, R.string.call_log_missed_title,
      R.string.penguin_recents_voip, R.string.penguin_recents_recorded,
      R.string.penguin_recents_sim1, R.string.penguin_recents_sim2
  };

  private LockableViewPager viewPager;
  private TabLayout tabLayout;
  private boolean syncingTabs;

  @Override
  public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
    View view = inflater.inflate(R.layout.new_call_log_fragment, container, false);
    viewPager = view.findViewById(R.id.new_call_log_pager);
    viewPager.setSwipingLocked(true);
    viewPager.setAdapter(new ViewPagerAdapter(getChildFragmentManager()));
    viewPager.setOffscreenPageLimit(1);
    tabLayout = requireActivity().findViewById(R.id.tabs);
    tabLayout.clearOnTabSelectedListeners();
    tabLayout.removeAllTabs();
    for (int i = 0; i < PRIMARY_COUNT; i++) {
      tabLayout.addTab(tabLayout.newTab().setText(TITLES[i]), false);
    }
    tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
      @Override public void onTabSelected(@NonNull TabLayout.Tab tab) {
        if (!syncingTabs && viewPager != null) {
          viewPager.setCurrentItem(tab.getPosition(), false);
        }
      }
      @Override public void onTabUnselected(@NonNull TabLayout.Tab tab) {}
      @Override public void onTabReselected(@NonNull TabLayout.Tab tab) {
        onTabSelected(tab);
      }
    });
    viewPager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
      @Override public void onPageSelected(int position) {
        syncFilterUi();
      }
    });
    syncFilterUi();
    return view;
  }

  @Override
  public void onViewStateRestored(Bundle state) {
    super.onViewStateRestored(state);
    syncFilterUi();
  }

  @Override
  public void onResume() {
    super.onResume();
    syncFilterUi();
  }

  @Override
  public void onHiddenChanged(boolean hidden) {
    super.onHiddenChanged(hidden);
    if (!hidden) {
      syncFilterUi();
    }
  }

  public void syncFilterUi() {
    if (viewPager == null || tabLayout == null || !isAdded() || isHidden()) {
      return;
    }
    int position = viewPager.getCurrentItem();
    syncingTabs = true;
    tabLayout.selectTab(position < PRIMARY_COUNT ? tabLayout.getTabAt(position) : null);
    // Overflow filters are represented by the toolbar title, not a selected direction tab.
    int muted = requireContext().getColor(R.color.penguin_recents_muted);
    tabLayout.setSelectedTabIndicatorColor(position < PRIMARY_COUNT
        ? requireContext().getColor(R.color.penguin_recents_filter_selected)
        : android.graphics.Color.TRANSPARENT);
    tabLayout.setTabTextColors(muted, position < PRIMARY_COUNT
        ? requireContext().getColor(R.color.penguin_recents_text) : muted);
    syncingTabs = false;
    MainToolbar toolbar = requireActivity().findViewById(R.id.toolbar);
    toolbar.setRecentsFilterLabel(getText(position < PRIMARY_COUNT
        ? R.string.penguin_recents_title : TITLES[position]));
  }

  public void onRecentsMenuItem(int id) {
    if (viewPager == null) {
      return;
    }
    if (id == R.id.penguin_menu_voip) {
      viewPager.setCurrentItem(4, false);
    } else if (id == R.id.penguin_menu_recorded) {
      viewPager.setCurrentItem(5, false);
    } else if (id == R.id.penguin_menu_sim1) {
      viewPager.setCurrentItem(6, false);
    } else if (id == R.id.penguin_menu_sim2) {
      viewPager.setCurrentItem(7, false);
    } else if (id == R.id.penguin_menu_select) {
      Fragment page = getChildFragmentManager().findFragmentByTag(
          "android:switcher:" + R.id.new_call_log_pager + ":" + filterItemId(viewPager.getCurrentItem()));
      if (page instanceof CallLogFragment) {
        CallLogAdapter adapter = ((CallLogFragment) page).getAdapter();
        if (adapter != null) {
          adapter.showPenguinCallSelection();
        }
      }
    }
    syncFilterUi();
  }

  @Override
  public void onDestroyView() {
    if (tabLayout != null) {
      tabLayout.clearOnTabSelectedListeners();
    }
    if (viewPager != null) {
      viewPager.clearOnPageChangeListeners();
    }
    tabLayout = null;
    viewPager = null;
    super.onDestroyView();
  }

  // Stable IDs distinct from the old two-page adapter's IDs (0 and 1).
  private static long filterItemId(int position) {
    return 100L + position;
  }

  public class ViewPagerAdapter extends FragmentPagerAdapter {
    public ViewPagerAdapter(FragmentManager fm) {
      super(fm, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT);
    }

    @Override public Fragment getItem(int position) {
      return new CallLogFragment(FILTERS[position], false);
    }

    @Override public long getItemId(int position) {
      return filterItemId(position);
    }

    @Override public CharSequence getPageTitle(int position) {
      return getText(TITLES[position]);
    }

    @Override public int getCount() {
      return FILTERS.length;
    }
  }
}
