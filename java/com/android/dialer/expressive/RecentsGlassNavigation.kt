/*
 * Copyright (C) 2024-2026 Lunaris AOSP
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

package com.android.dialer.expressive

private val HOME_PAGE_KEYS = listOf("recents", "speed_dial", "favorites", "contacts", "voicemail")
internal val GLASS_SEARCH_PAGES = setOf(0, 3, 2)

internal fun visibleGlassPages(hiddenItems: Set<String>): Set<Int> =
    HOME_PAGE_KEYS.indices.filterTo(mutableSetOf()) { page ->
        HOME_PAGE_KEYS[page] !in hiddenItems && page.toString() !in hiddenItems
    }

internal fun glassOverflowPages(visiblePages: Set<Int>): List<Int> =
    listOf(1, 2, 4).filter { it in visiblePages }

internal fun glassSearchPage(currentPage: Int, visiblePages: Set<Int>): Int? =
    if (currentPage in GLASS_SEARCH_PAGES && currentPage in visiblePages) currentPage
    else GLASS_SEARCH_PAGES.firstOrNull { it in visiblePages }
