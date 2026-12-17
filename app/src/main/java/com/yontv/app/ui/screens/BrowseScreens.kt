package com.yontv.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yontv.app.data.Content
import com.yontv.app.ui.Nav
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import com.yontv.app.ui.PhoneTabBarHeight
import com.yontv.app.ui.ReportScroll
import com.yontv.app.ui.components.ContentCard
import com.yontv.app.ui.components.EmptyState
import com.yontv.app.ui.components.Shelf
import com.yontv.app.ui.theme.AppleType
import com.yontv.app.ui.theme.LocalDimens

/** Espacio superior para que el título no quede bajo la barra de pestañas (TV) o de estado (celular). */
@Composable
fun PageTop(title: String) {
    val dimens = LocalDimens.current
    if (dimens.isTv) Spacer(Modifier.height(84.dp)) else Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
    Text(
        title,
        style = AppleType.largeTitle(dimens.pageTitle),
        modifier = Modifier.padding(horizontal = dimens.gutter).padding(top = if (dimens.isTv) 0.dp else 12.dp),
    )
}

val bottomPadding: Dp @Composable get() = if (LocalDimens.current.isTv) 48.dp else PhoneTabBarHeight + 40.dp

@Composable
fun BrowseScreen(title: String, items: List<Content>, nav: Nav) {
    val dimens = LocalDimens.current
    val groups = remember(items) { items.groupBy { it.category }.entries.toList() }
    val listState = rememberLazyListState()
    ReportScroll { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 60 }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(dimens.shelfSpacing),
    ) {
        item("title") { PageTop(title) }
        if (items.isEmpty()) {
            item("empty") { EmptyState("Aún no hay nada aquí", "Agrega una lista M3U desde Ajustes para ver más contenido.") }
        }
        if (groups.size > 1 && items.size > 6) {
            item("all") {
                Shelf("Todo", items.take(40), key = { it.id }, trailing = "${items.size} títulos") {
                    ContentCard(it, { nav.openContent(it.id) }, "browse:$title:all:${it.id}")
                }
            }
        }
        groups.forEach { (group, groupItems) ->
            item("group:$group") {
                Shelf(group, groupItems, key = { it.id }) {
                    ContentCard(it, { nav.openContent(it.id) }, "browse:$title:$group:${it.id}")
                }
            }
        }
    }
}

@Composable
fun LiveScreen(channels: List<Content>, nav: Nav) {
    val dimens = LocalDimens.current
    val groups = remember(channels) { channels.groupBy { it.category }.entries.toList() }
    val gridState = rememberLazyGridState()
    ReportScroll { gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 60 }
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(if (dimens.isTv) dimens.landscapeWidth * 0.85f else 160.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = dimens.gutter, end = dimens.gutter, bottom = bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(dimens.itemSpacing),
        verticalArrangement = Arrangement.spacedBy(if (dimens.isTv) 20.dp else 14.dp),
    ) {
        item("title", span = { GridItemSpan(maxLineSpan) }) {
            Column { PageTopNoGutter("En vivo") }
        }
        if (channels.isEmpty()) {
            item("empty", span = { GridItemSpan(maxLineSpan) }) {
                EmptyState("Sin canales", "Agrega una lista M3U desde Ajustes.")
            }
        }
        groups.forEach { (group, items) ->
            item("header:$group", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "$group  ·  ${items.size}",
                    style = AppleType.title(dimens.sectionTitle),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
            }
            items(items, key = { "live:${it.id}" }) {
                ContentCard(it, { nav.openContent(it.id) }, "live:${it.id}", Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun PageTopNoGutter(title: String) {
    val dimens = LocalDimens.current
    if (dimens.isTv) Spacer(Modifier.height(84.dp)) else Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
    Text(
        title,
        style = AppleType.largeTitle(dimens.pageTitle),
        modifier = Modifier.padding(top = if (dimens.isTv) 0.dp else 12.dp),
    )
}