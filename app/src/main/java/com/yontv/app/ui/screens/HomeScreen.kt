package com.yontv.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yontv.app.data.Content
import com.yontv.app.data.ContentKind
import com.yontv.app.data.formatRemaining
import com.yontv.app.ui.AppState
import com.yontv.app.ui.Nav
import com.yontv.app.ui.PhoneTabBarHeight
import com.yontv.app.ui.ReportScroll
import com.yontv.app.ui.components.AppleButton
import com.yontv.app.ui.components.Artwork
import com.yontv.app.ui.components.ContentCard
import com.yontv.app.ui.components.LandscapeCard
import com.yontv.app.ui.components.LocalFocusMemory
import com.yontv.app.ui.components.OutlineBadge
import com.yontv.app.ui.components.Shelf
import com.yontv.app.ui.theme.AppleColors
import com.yontv.app.ui.theme.AppleType
import com.yontv.app.ui.theme.LocalDimens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(state: AppState, nav: Nav, onToggleFavorite: (String) -> Unit) {
    val dimens = LocalDimens.current
    val listState = rememberLazyListState()
    val featured = remember(state.all) { state.all.filter { it.featured }.ifEmpty { state.all.take(5) } }
    val movies = remember(state.all) { state.ofKind(ContentKind.MOVIE).take(30) }
    val series = remember(state.all) { state.ofKind(ContentKind.SERIES).take(30) }
    val live = remember(state.all) { state.ofKind(ContentKind.LIVE) }
    val liveGroups = remember(live) {
        live.filter { it.id.startsWith("m3u:") }
            .groupBy { it.category }
            .entries.take(8)
    }

    ReportScroll { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 160 }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = if (dimens.isTv) 48.dp else PhoneTabBarHeight + 48.dp),
        verticalArrangement = Arrangement.spacedBy(dimens.shelfSpacing),
    ) {
        if (featured.isNotEmpty()) {
            item("hero") { Hero(featured, state, nav, onToggleFavorite, listState) }
        }
        if (state.continueWatching.isNotEmpty()) {
            item("continue") {
                Shelf("Continuar viendo", state.continueWatching, key = { it.second.key }) { (content, progress) ->
                    val episode = content.episodes.firstOrNull { it.id == progress.episodeId }
                    LandscapeCard(
                        title = content.title,
                        subtitle = listOfNotNull(episode?.let { "E${it.number} · ${it.title}" }, formatRemaining(progress))
                            .joinToString(" · "),
                        imageUrl = episode?.thumbUrl ?: content.backdropUrl ?: content.posterUrl ?: content.logoUrl,
                        accent = Color(content.accent),
                        progress = progress.fraction,
                        onClick = { nav.play(content.id, progress.episodeId) },
                        focusKey = "home:continue:${progress.key}",
                    )
                }
            }
        }
        if (state.myList.isNotEmpty()) {
            item("mylist") {
                Shelf("Mi lista", state.myList, key = { it.id }) {
                    ContentCard(it, { nav.openContent(it.id) }, "home:mylist:${it.id}")
                }
            }
        }
        if (movies.isNotEmpty()) {
            item("movies") {
                Shelf("Películas", movies, key = { it.id }) {
                    ContentCard(it, { nav.openContent(it.id) }, "home:movies:${it.id}")
                }
            }
        }
        if (series.isNotEmpty()) {
            item("series") {
                Shelf("Series", series, key = { it.id }) {
                    ContentCard(it, { nav.openContent(it.id) }, "home:series:${it.id}")
                }
            }
        }
        if (live.isNotEmpty()) {
            item("live") {
                Shelf("En vivo ahora", live.take(20), key = { it.id }, trailing = "${live.size} canales") {
                    ContentCard(it, { nav.openContent(it.id) }, "home:live:${it.id}")
                }
            }
        }
        liveGroups.forEach { (group, items) ->
            item("group:$group") {
                Shelf(group, items.take(30), key = { it.id }) {
                    ContentCard(it, { nav.openContent(it.id) }, "home:group:$group:${it.id}")
                }
            }
        }
    }
}

@Composable
private fun Hero(
    items: List<Content>,
    state: AppState,
    nav: Nav,
    onToggleFavorite: (String) -> Unit,
    listState: LazyListState,
) {
    val dimens = LocalDimens.current
    val memory = LocalFocusMemory.current
    val scope = rememberCoroutineScope()
    var index by rememberSaveable { mutableIntStateOf(0) }
    val playRequester = remember { FocusRequester() }
    val item = items[index % items.size]

    LaunchedEffect(items.size) {
        while (true) {
            delay(10_000)
            index = (index + 1) % items.size
        }
    }
    LaunchedEffect(Unit) {
        if (dimens.isTv && !memory.initialFocusDone) {
            withFrameNanos { }
            if (runCatching { playRequester.requestFocus() }.getOrDefault(false)) memory.initialFocusDone = true
        }
    }

    Box(Modifier.fillMaxWidth().height(dimens.heroHeight)) {
        Crossfade(item, animationSpec = tween(700), label = "hero") { current ->
            Artwork(
                url = current.backdropUrl ?: current.posterUrl,
                title = current.title,
                accent = Color(current.accent),
                modifier = Modifier.fillMaxSize(),
                showFallbackTitle = false,
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.45f),
                    0.25f to Color.Transparent,
                    0.55f to Color.Black.copy(alpha = 0.35f),
                    1f to AppleColors.Background,
                ),
            ),
        )
        if (dimens.isTv) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(0f to Color.Black.copy(alpha = 0.8f), 0.6f to Color.Transparent),
                ),
            )
        }

        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = dimens.gutter)
                .padding(bottom = if (dimens.isTv) 8.dp else 4.dp)
                .widthIn(max = if (dimens.isTv) 560.dp else 640.dp),
        ) {
            Text(
                item.kind.label.uppercase(),
                style = AppleType.caption(dimens.caption, AppleColors.SecondaryLabel).copy(fontWeight = FontWeight.Bold),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                item.title,
                style = AppleType.largeTitle(dimens.heroTitle),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item.metaLine, style = AppleType.caption(dimens.caption))
                item.rating?.let { OutlineBadge(it) }
                OutlineBadge("HD")
            }
            Spacer(Modifier.height(10.dp))
            Text(
                item.description,
                style = AppleType.body(dimens.body, AppleColors.SecondaryLabel),
                maxLines = if (dimens.isTv) 3 else 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(if (dimens.isTv) 18.dp else 16.dp))

            val (_, progress) = state.resumeTarget(item)
            val isFavorite = item.id in state.favorites
            val scrollToTop: () -> Unit = { scope.launch { listState.animateScrollToItem(0) } }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.onFocusChanged { if (it.hasFocus) scrollToTop() },
            ) {
                AppleButton(
                    text = if (progress != null) "Continuar" else "Reproducir",
                    icon = Icons.Filled.PlayArrow,
                    primary = true,
                    focusRequester = playRequester,
                    onClick = { nav.play(item.id) },
                )
                AppleButton(
                    text = if (dimens.isTv) null else "Mi lista",
                    icon = if (isFavorite) Icons.Filled.Check else Icons.Filled.Add,
                    onClick = { onToggleFavorite(item.id) },
                )
                AppleButton(
                    text = null,
                    icon = Icons.Filled.Info,
                    onClick = { nav.openContent(item.id) },
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items.indices.forEach { i ->
                    Box(
                        Modifier
                            .size(if (i == index % items.size) 7.dp else 6.dp)
                            .background(
                                if (i == index % items.size) Color.White else AppleColors.TertiaryLabel,
                                CircleShape,
                            ),
                    )
                }
            }
        }
    }
}
