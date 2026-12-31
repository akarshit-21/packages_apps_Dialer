/*
 * Copyright (C) 2018 The Android Open Source Project
 * Copyright (C) 2023 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License
 */

package com.android.dialer.main.impl.toolbar;

import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.widget.RelativeLayout;
import android.util.AttributeSet;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.android.dialer.R;
import com.android.dialer.common.Assert;
import com.android.dialer.common.LogUtil;
import com.android.dialer.util.ViewUtil;

import java.util.Optional;

/** Toolbar for {@link com.android.dialer.main.impl.MainActivity}. */
public final class MainToolbar extends Toolbar implements PopupMenu.OnMenuItemClickListener {

  private static final int SLIDE_DURATION = 300;
  private static final AccelerateDecelerateInterpolator SLIDE_INTERPOLATOR =
      new AccelerateDecelerateInterpolator();

  private SearchBarView searchBar;
  private TextView titleView;
  private RelativeLayout.LayoutParams originalTitleParams;
  private float originalTitleSize;
  private Typeface originalTitleTypeface;
  private ImageButton optionsMenuButton;
  private android.graphics.drawable.Drawable originalOverflowBackground;
  private boolean recents;
  private SearchBarListener listener;
  private MainToolbarMenu overflowMenu;
  private boolean hasGlobalLayoutListener;
  private boolean slidUp;
  private ImageView searchBackground;
  private ImageView searchMagnifyingGlass;

  public MainToolbar(Context context, AttributeSet attrs) {
    super(context, attrs);
  }

  @Override
  protected void onFinishInflate() {
    super.onFinishInflate();
    optionsMenuButton = findViewById(R.id.main_options_menu_button);
    overflowMenu = new MainToolbarMenu(getContext(), optionsMenuButton);
    overflowMenu.inflate(R.menu.main_menu);
    overflowMenu.setOnMenuItemClickListener(this);
    optionsMenuButton.setOnClickListener(v -> overflowMenu.show());
    optionsMenuButton.setOnTouchListener(overflowMenu.getDragToOpenListener());

    searchBar = findViewById(R.id.search_view_container);
    titleView = findViewById(R.id.toolbar_title);
    originalTitleParams = new RelativeLayout.LayoutParams(
        (RelativeLayout.LayoutParams) titleView.getLayoutParams());
    originalTitleSize = titleView.getTextSize();
    originalTitleTypeface = titleView.getTypeface();
    originalOverflowBackground = optionsMenuButton.getBackground();
    searchBackground = findViewById(R.id.search_background);
    searchMagnifyingGlass = findViewById(R.id.search_magnifying_glass);
  }

  @Override
  public boolean onMenuItemClick(MenuItem menuItem) {
    return listener.onMenuItemClicked(menuItem);
  }

  public void setSearchBarListener(@NonNull SearchBarListener listener) {
    this.listener = Assert.isNotNull(listener);
    searchBar.setSearchBarListener(listener);
  }

  public void setTitle(CharSequence title) {
    titleView.setText(title);
    recents = TextUtils.equals(title, getResources().getText(R.string.penguin_recents_title));
    RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(originalTitleParams);
    if (recents) {
      params.removeRule(RelativeLayout.CENTER_HORIZONTAL);
      params.addRule(RelativeLayout.ALIGN_PARENT_START);
      params.addRule(RelativeLayout.START_OF, R.id.main_options_menu_button);
      params.setMarginStart(Math.round(14 * getResources().getDisplayMetrics().density));
      titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
      titleView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
      titleView.setEllipsize(TextUtils.TruncateAt.END);
      optionsMenuButton.setRotation(90);
      optionsMenuButton.setBackgroundResource(R.drawable.penguin_recents_round);
    } else {
      titleView.setTextSize(TypedValue.COMPLEX_UNIT_PX, originalTitleSize);
      titleView.setTypeface(originalTitleTypeface);
      optionsMenuButton.setRotation(0);
      optionsMenuButton.setBackground(originalOverflowBackground);
    }
    titleView.setLayoutParams(params);
    overflowMenu.getMenu().setGroupVisible(R.id.penguin_recents_menu, recents);
  }

  public void setRecentsFilterLabel(CharSequence label) {
    if (recents) {
      titleView.setText(label);
    }
  }

  /** Slides the toolbar up and off the screen. */
  public void slideUp(boolean animate, @Nullable View container) {
    if (hasGlobalLayoutListener) {
      // Return early since we've already scheduled the toolbar to slide up
      return;
    }

    if (getHeight() == 0) {
      hasGlobalLayoutListener = true;
      ViewUtil.doOnGlobalLayout(
          this,
          view -> {
            hasGlobalLayoutListener = false;
            slideUp(animate, container);
          });
      return;
    }

    if (isSlideUp()) {
      LogUtil.e("MainToolbar.slideDown", "Already slide up.");
      return;
    }

    slidUp = true;
    animate()
        .translationY(-slideDistance())
        .setDuration(animate ? SLIDE_DURATION : 0)
        .setInterpolator(SLIDE_INTERPOLATOR)
        .start();
    if (container != null) {
      container
          .animate()
          .translationY(-getHeight())
          .setDuration(animate ? SLIDE_DURATION : 0)
          .setInterpolator(SLIDE_INTERPOLATOR)
          .start();
    }
  }

  private int slideDistance() {
    return getBottom();
  }

  @Override
  protected void onLayout(boolean changed, int l, int t, int r, int b) {
    super.onLayout(changed, l, t, r, b);
    if (slidUp && getTranslationY() != -slideDistance()) {
      animate().cancel();
      setTranslationY(-slideDistance());
    }
  }

  /** Slides the toolbar down and back onto the screen. */
  public void slideDown(boolean animate, @Nullable View container) {
    if (getTranslationY() == 0) {
      LogUtil.e("MainToolbar.slideDown", "Already slide down.");
      return;
    }
    slidUp = false;
    animate()
        .translationY(0)
        .setDuration(animate ? SLIDE_DURATION : 0)
        .setInterpolator(SLIDE_INTERPOLATOR)
        .start();
    if (container != null) {
      container
          .animate()
          .translationY(0)
          .setDuration(animate ? SLIDE_DURATION : 0)
          .setInterpolator(SLIDE_INTERPOLATOR)
          .start();
    }
  }

  /** @see SearchBarView#collapse(boolean) */
  public void collapse(boolean animate) {
    searchBar.collapse(animate);
  }

  /** @see SearchBarView#expand(boolean, Optional, boolean) */
  public void expand(boolean animate, Optional<String> text, boolean requestFocus) {
    searchBar.expand(animate, text, requestFocus);
  }

  public boolean isSlideUp() {
    return getHeight() != 0 && slidUp;
  }

  public boolean isExpanded() {
    return searchBar.isExpanded();
  }

  public String getQuery() {
    return searchBar.getQuery();
  }

  public void transferQueryFromDialpad(String query) {
    searchBar.setQueryWithoutUpdate(query);
  }

  public void hideKeyboard() {
    searchBar.hideKeyboard();
  }

  public void showKeyboard() {
    searchBar.showKeyboard();
  }

  public MainToolbarMenu getOverflowMenu() {
    return overflowMenu;
  }

  public void setHint(@StringRes int hint) {
    searchBar.setHint(hint);
  }

  public void showClearFrequents(boolean show) {
    overflowMenu.showClearFrequents(show);
  }

  public void maybeShowSimulator(AppCompatActivity appCompatActivity) {
    overflowMenu.maybeShowSimulator(appCompatActivity);
  }
}
