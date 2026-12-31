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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.dialer.R

/** Neutral chrome for the Calls redesign. Error and call-status colors remain semantic. */
internal data class RecentsPalette(
    val background: Color, val text: Color, val muted: Color, val fill: Color,
    val panel: Color, val highlight: Color, val line: Color, val selected: Color,
    val menu: Color
)

@Composable
internal fun recentsPalette(): RecentsPalette = if (isSystemInDarkTheme()) {
    RecentsPalette(
        Color.Black, Color(0xFFF5F5F7), Color(0xFF9A9BA1), Color(0xFF171719),
        Color(0xFF222225), Color(0xFF77777D), Color(0xFF29292C),
        Color(0xFF303034), Color(0xFF202024)
    )
} else {
    RecentsPalette(
        Color(0xFFF5F5F7), Color(0xFF0B0B0D), Color(0xFF55565C), Color(0xFFE8E8EA),
        Color(0xFFF7F7F9), Color.White, Color(0xFFDADADD),
        Color.White, Color(0xFFFCFCFD)
    )
}

/** Use the existing optional live backdrop for the dock, with a glass-like static fallback. */
@Composable
internal fun GlassChrome(
    palette: RecentsPalette,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(32.dp),
    backdrop: DialerGlassBackdrop? = null,
    content: @Composable () -> Unit
) {
    val edge = Brush.verticalGradient(listOf(palette.highlight.copy(alpha = .55f), palette.line))
    val rim = BorderStroke(1.dp, edge)
    Surface(
        modifier = modifier.shadow(5.dp, shape).then(
            if (backdrop != null) Modifier.dialerGlass(
                backdrop = backdrop,
                shape = shape,
                blurRadius = 24.dp,
                tint = palette.panel.copy(alpha = .75f),
                highlight = palette.highlight.copy(alpha = .35f)
            ) else Modifier
        ),
        shape = shape,
        color = Color.Transparent,
        contentColor = palette.text,
        border = rim
    ) {
        Box(Modifier.background(
            Brush.verticalGradient(
                listOf(
                    palette.panel.copy(alpha = if (backdrop == null) 1f else .35f),
                    palette.fill.copy(alpha = if (backdrop == null) 1f else .18f)
                )
            )
        )) { content() }
    }
}

private val primaryFilters = listOf(
    RecentsFilter.ALL, RecentsFilter.INCOMING, RecentsFilter.OUTGOING, RecentsFilter.MISSED
)

@Composable
internal fun recentsFilterLabel(filter: RecentsFilter): String = when (filter) {
    RecentsFilter.ALL -> stringResource(R.string.expressive_filter_all_short)
    RecentsFilter.INCOMING -> stringResource(R.string.expressive_incoming)
    RecentsFilter.OUTGOING -> stringResource(R.string.expressive_outgoing)
    RecentsFilter.MISSED -> stringResource(R.string.expressive_missed)
    RecentsFilter.VOIP -> stringResource(R.string.expressive_filter_voip)
    RecentsFilter.RECORDED -> stringResource(R.string.expressive_filter_recorded)
    RecentsFilter.SIM1 -> stringResource(R.string.expressive_sim_number, 1)
    RecentsFilter.SIM2 -> stringResource(R.string.expressive_sim_number, 2)
}

@Composable
internal fun RecentsGlassHeader(
    title: String,
    isRecents: Boolean,
    availableFilters: List<RecentsFilter>,
    activeFilter: RecentsFilter,
    onFilter: (RecentsFilter) -> Unit,
    selectionMode: Boolean,
    canSelect: Boolean,
    onToggleSelection: () -> Unit,
    otherPages: List<Int>,
    labels: List<String>,
    onTab: (Int) -> Unit,
    onSettings: () -> Unit,
    palette: RecentsPalette,
    modifier: Modifier = Modifier
) {
    var menuOpen by remember { mutableStateOf(false) }
    val secondaryFilters = availableFilters.filterNot { it in primaryFilters }
    val extraFilterActive = isRecents && activeFilter !in primaryFilters
    val haptic = LocalHapticFeedback.current
    GlassChrome(palette, modifier) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, modifier = Modifier.weight(1f).semantics { heading() },
                    fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.75f).sp, color = palette.text)
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(palette.fill)
                    ) {
                        Symbol(DialerSymbol.More, stringResource(R.string.expressive_more),
                            Modifier.size(22.dp).rotate(90f))
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        modifier = Modifier.widthIn(min = 208.dp, max = 280.dp),
                        shape = RoundedCornerShape(26.dp),
                        containerColor = palette.menu,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, palette.line)
                    ) {
                        if (isRecents && secondaryFilters.isNotEmpty()) {
                            secondaryFilters.forEach { filter ->
                                DropdownMenuItem(
                                    text = { Text(recentsFilterLabel(filter), color = palette.text) },
                                    trailingIcon = if (activeFilter == filter) {
                                        { CompositionLocalProvider(LocalContentColor provides palette.text) {
                                            Symbol(DialerSymbol.Check, modifier = Modifier.size(18.dp))
                                        } }
                                    } else null,
                                    onClick = { menuOpen = false; onFilter(filter) }
                                )
                            }
                            HorizontalDivider(Modifier.padding(horizontal = 12.dp), color = palette.line)
                        }
                        if (isRecents && (canSelect || selectionMode)) {
                            DropdownMenuItem(
                                text = {
                                    Text(stringResource(if (selectionMode) R.string.expressive_cancel
                                        else R.string.expressive_select_calls), color = palette.text)
                                },
                                onClick = { menuOpen = false; onToggleSelection() }
                            )
                        }
                        otherPages.forEach { page ->
                            DropdownMenuItem(
                                text = { Text(labels[page], color = palette.text) },
                                onClick = { menuOpen = false; onTab(page) }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.expressive_settings), color = palette.text) },
                            onClick = { menuOpen = false; onSettings() }
                        )
                    }
                }
            }
            if (isRecents) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp)).background(palette.fill)
                        .padding(3.dp).selectableGroup(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    primaryFilters.forEach { filter ->
                        val active = activeFilter == filter
                        Box(
                            Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape)
                                .background(if (active) palette.selected else Color.Transparent)
                                .selectable(selected = active, role = Role.Tab, onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onFilter(filter)
                                }).padding(horizontal = 2.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(recentsFilterLabel(filter), fontSize = 13.sp, lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                                maxLines = 2, overflow = TextOverflow.Ellipsis,
                                color = if (active) palette.text else palette.muted)
                        }
                    }
                }
                if (extraFilterActive) {
                    Row(
                        Modifier.fillMaxWidth().clip(CircleShape).background(palette.fill)
                            .padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(recentsFilterLabel(activeFilter), Modifier.weight(1f),
                            style = MaterialTheme.typography.labelLarge, color = palette.text)
                        IconButton(onClick = { onFilter(RecentsFilter.ALL) }) {
                            Symbol(DialerSymbol.Close, stringResource(R.string.expressive_clear_call_filter),
                                Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

private data class GlassNavItem(val page: Int, val label: String, val icon: DialerSymbol)

@Composable
internal fun RecentsGlassDock(
    selected: Int,
    keypad: Boolean,
    labels: List<String>,
    visiblePages: Set<Int>,
    compact: Boolean,
    onTab: (Int) -> Unit,
    onKeypad: () -> Unit,
    onSearch: (() -> Unit)?,
    palette: RecentsPalette,
    backdrop: DialerGlassBackdrop?,
    modifier: Modifier = Modifier
) {
    val keypadLabel = stringResource(R.string.expressive_keypad)
    val items = buildList {
        if (0 in visiblePages) add(GlassNavItem(0, labels[0], DialerSymbol.History))
        if (3 in visiblePages) add(GlassNavItem(3, labels[3], DialerSymbol.People))
        add(GlassNavItem(-1, keypadLabel, DialerSymbol.Keypad))
    }
    val haptic = LocalHapticFeedback.current
    Row(modifier.widthIn(max = if (compact) 360.dp else 500.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        GlassChrome(palette, modifier = Modifier.weight(1f), backdrop = backdrop) {
            Row(Modifier.fillMaxWidth().padding(5.dp).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically) {
                items.forEach { item ->
                    val active = if (item.page == -1) keypad else selected == item.page && !keypad
                    Column(
                        Modifier.weight(1f).heightIn(min = 54.dp).clip(RoundedCornerShape(27.dp))
                            .background(if (active) palette.selected else Color.Transparent)
                            .selectable(active, role = Role.Tab, onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (item.page == -1) onKeypad() else onTab(item.page)
                            })
                            .semantics { contentDescription = item.label }
                            .padding(horizontal = 2.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CompositionLocalProvider(LocalContentColor provides if (active) palette.text else palette.muted) {
                            Symbol(item.icon, modifier = Modifier.size(22.dp))
                            if (!compact) Text(item.label, Modifier.clearAndSetSemantics {},
                                fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        GlassChrome(palette, modifier = Modifier.size(66.dp), shape = CircleShape, backdrop = backdrop) {
            val searchLabel = stringResource(R.string.expressive_search)
            Box(
                Modifier.fillMaxSize().clip(CircleShape)
                    .clickable(enabled = onSearch != null, role = Role.Button) { onSearch?.invoke() }
                    .semantics { contentDescription = searchLabel },
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides if (onSearch != null) palette.text
                    else palette.muted.copy(alpha = .5f)) {
                    Symbol(DialerSymbol.Search, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

@Composable
internal fun RecentsDayLabel(text: String, palette: RecentsPalette) {
    Text(text, Modifier.padding(top = 18.dp, bottom = 4.dp).semantics { heading() },
        fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = palette.muted)
}
