package com.yontv.app.ui.screens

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yontv.app.data.Content
import com.yontv.app.data.ContentKind
import com.yontv.app.data.formatDuration
import com.yontv.app.data.formatRemaining
import com.yontv.app.ui.AppState
import com.yontv.app.ui.Nav
import com.yontv.app.ui.components.AppleButton
import com.yontv.app.ui.components.Artwork
import com.yontv.app.ui.components.ContentCard
import com.yontv.app.ui.components.LandscapeCard
import com.yontv.app.ui.components.LocalFocusMemory
import com.yontv.app.ui.components.OutlineBadge
import com.yontv.app.ui.components.ProgressBar
import com.yontv.app.ui.components.SectionHeader
import com.yontv.app.ui.components.Shelf
import com.yontv.app.ui.theme.AppleColors
import com.yontv.app.ui.theme.AppleType
import com.yontv.app.ui.theme.LocalDimens
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(
    content: Content,
    state: AppState,
    nav: Nav,
    onToggleFavorite: (String) -> Unit,
    onLoadEpisodes: (Content) -> Unit,
) {
    val dimens = LocalDimens.current
    val memory = LocalFocusMemory.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val playRequester = remember { FocusRequester() }
    val (resumeEpisode, resumeProgress) = state.resumeTarget(content)
    val related = remember(content.id, state.all) {
        state.all.filter {
            it.id != content.id && it.kind != ContentKind.LIVE &&
                (it.kind == content.kind || it.genres.any { g -> g in content.genres })
        }.take(20)
    }

    LaunchedEffect(content.id) {
        onLoadEpisodes(content)
        if (dimens.isTv && memory.pending == null) {
            withFrameNanos { }
            runCatching { playRequester.requestFocus() }
        }
    }

    Box(Modifier.fillMaxSize().background(AppleColors.Background)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 56.dp),
            verticalArrangement = Arrangement.spacedBy(dimens.shelfSpacing),
        ) {
            item("header") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(if (dimens.isTv) dimens.screenHeight * 0.9f else dimens.heroHeight),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Artwork(
                        url = content.backdropUrl ?: content.posterUrl ?: content.logoUrl,
                        title = content.title,
                        accent = Color(content.accent),
                        modifier = Modifier.fillMaxSize(),
                        showFallbackTitle = false,
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.3f),
                                0.4f to Color.Transparent,
                                1f to AppleColors.Background,
                            ),
                        ),
                    )
                    if (dimens.isTv) {
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.horizontalGradient(0f to Color.Black.copy(alpha = 0.85f), 0.65f to Color.Transparent),
                            ),
                        )
                    }
                    Column(
                        Modifier
                            .padding(horizontal = dimens.gutter)
                            .widthIn(max = if (dimens.isTv) 560.dp else 680.dp),
                    ) {
                        Text(
                            content.title,
                            style = AppleType.largeTitle(dimens.heroTitle),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(content.metaLine, style = AppleType.caption(dimens.caption))
                            content.rating?.let { OutlineBadge(it) }
                            OutlineBadge("HD")
                            OutlineBadge("CC")
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            content.description,
                            style = AppleType.body(dimens.body, AppleColors.SecondaryLabel),
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(20.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.onFocusChanged {
                                if (it.hasFocus) scope.launch { listState.animateScrollToItem(0) }
                            },
                        ) {
                            val playLabel = when {
                                resumeProgress != null && resumeEpisode != null -> "Continuar E${resumeEpisode.number}"
                                resumeProgress != null -> "Continuar"
                                resumeEpisode != null -> "Reproducir E${resumeEpisode.number}"
                                else -> "Reproducir"
                            }
                            val waitingEpisodes = content.seriesRef != null && content.episodes.isEmpty()
                            AppleButton(
                                text = if (waitingEpisodes) "Cargando…" else playLabel,
                                icon = Icons.Filled.PlayArrow,
                                primary = true,
                                focusRequester = playRequester,
                                onClick = { if (!waitingEpisodes) nav.play(content.id, resumeEpisode?.id) },
                            )
                            val isFavorite = content.id in state.favorites
                            AppleButton(
                                text = if (isFavorite) "En Mi lista" else "Mi lista",
                                icon = if (isFavorite) Icons.Filled.Check else Icons.Filled.Add,
                                onClick = { onToggleFavorite(content.id) },
                            )
                        }
                        if (resumeProgress != null) {
                            Spacer(Modifier.height(14.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ProgressBar(resumeProgress.fraction, Modifier.width(160.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(formatRemaining(resumeProgress), style = AppleType.caption(dimens.caption))
                            }
                        }
                    }
                }
            }

            if (content.seriesRef != null && content.episodes.isEmpty()) {
                item("episodes-status") {
                    Text(
                        state.episodesError[content.id] ?: "Cargando episodios…",
                        style = AppleType.body(dimens.body, if (content.id in state.episodesError) AppleColors.Red else AppleColors.SecondaryLabel),
                        modifier = Modifier.padding(horizontal = dimens.gutter),
                    )
                }
            }

            val seasons = content.episodes.groupBy { it.season }.toSortedMap()
            seasons.forEach { (season, episodes) ->
                item("season:$season") {
                    Shelf(
                        title = if (seasons.size > 1) "Temporada $season" else "Episodios",
                        items = episodes,
                        key = { it.id },
                        trailing = "${episodes.size} episodios",
                    ) { episode ->
                        val progress = state.progress[episode.id]
                        LandscapeCard(
                            title = "${episode.number}. ${episode.title}",
                            subtitle = episode.durationMin?.let { formatDuration(it) },
                            imageUrl = episode.thumbUrl ?: content.backdropUrl ?: content.posterUrl,
                            accent = Color(content.accent),
                            progress = progress?.fraction,
                            onClick = { nav.play(content.id, episode.id) },
                            focusKey = "detail:${content.id}:ep:${episode.id}",
                        )
                    }
                }
            }

            if (related.isNotEmpty()) {
                item("related") {
                    Shelf("También te puede gustar", related, key = { it.id }) {
                        ContentCard(it, { nav.openContent(it.id) }, "detail:${content.id}:rel:${it.id}")
                    }
                }
            }

            item("info") {
                Column {
                    SectionHeader("Información")
                    Spacer(Modifier.height(12.dp))
                    InfoGrid(content)
                }
            }
        }

        if (!dimens.isTv) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(Color.Black.copy(alpha = 0.72f)),
            )
            AppleButton(
                text = null,
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                onClick = { nav.back() },
                modifier = Modifier.statusBarsPadding().padding(12.dp),
            )
        }
    }
}

@Composable
private fun InfoGrid(content: Content) {
    val dimens = LocalDimens.current
    val rows = buildList {
        add("Tipo" to content.kind.label)
        if (content.genres.isNotEmpty()) add("Géneros" to content.genres.joinToString(", "))
        content.year?.let { add("Año" to it.toString()) }
        content.durationMin?.let { add("Duración" to formatDuration(it)) }
        content.rating?.let { add("Clasificación" to it) }
        add("Fuente" to content.source)
    }
    Column(
        Modifier
            .padding(horizontal = dimens.gutter)
            .fillMaxWidth()
            .clip(RoundedCornerShape(dimens.cornerRadius))
            .background(AppleColors.Elevated)
            .padding(vertical = 6.dp),
    ) {
        rows.forEachIndexed { i, (label, value) ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                    label,
                    style = AppleType.caption(dimens.caption).copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.width(130.dp),
                )
                Text(value, style = AppleType.body(dimens.body))
            }
            if (i < rows.lastIndex) {
                Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(0.5.dp).background(AppleColors.Separator))
            }
        }
    }
}
