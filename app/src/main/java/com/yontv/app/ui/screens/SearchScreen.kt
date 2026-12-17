package com.yontv.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.yontv.app.data.Content
import com.yontv.app.data.ContentKind
import com.yontv.app.ui.AppState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import com.yontv.app.ui.Nav
import com.yontv.app.ui.ReportScroll
import com.yontv.app.ui.components.AppleTextField
import com.yontv.app.ui.components.ContentCard
import com.yontv.app.ui.components.EmptyState
import com.yontv.app.ui.components.FocusSurface
import com.yontv.app.ui.theme.AppleColors
import com.yontv.app.ui.theme.AppleType
import com.yontv.app.ui.theme.LocalDimens
import java.text.Normalizer

private fun normalize(s: String) =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

@Composable
fun SearchScreen(state: AppState, nav: Nav) {
    val dimens = LocalDimens.current
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query, state.all) {
        val q = normalize(query.trim())
        if (q.isEmpty()) emptyList()
        else state.all.filter { c ->
            normalize(c.title).contains(q) || c.genres.any { normalize(it).contains(q) } || normalize(c.category).contains(q)
        }.take(300)
    }
    val suggestions = remember(state.all) {
        state.all.filter { it.kind != ContentKind.LIVE }.flatMap { it.genres }.distinct().take(10) + "Noticias"
    }

    val gridState = rememberLazyGridState()
    ReportScroll { gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 60 }
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(dimens.posterWidth),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = dimens.gutter, end = dimens.gutter, bottom = bottomPadding),
        horizontalArrangement = Arrangement.spacedBy(dimens.itemSpacing),
        verticalArrangement = Arrangement.spacedBy(if (dimens.isTv) 20.dp else 16.dp),
    ) {
        item("header", span = { GridItemSpan(maxLineSpan) }) {
            Column {
                if (dimens.isTv) Spacer(Modifier.height(84.dp))
                else Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                Text("Buscar", style = AppleType.largeTitle(dimens.pageTitle), modifier = Modifier.padding(top = if (dimens.isTv) 0.dp else 12.dp))
                Spacer(Modifier.height(14.dp))
                AppleTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Películas, series, canales y más",
                    icon = Icons.Filled.Search,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                )
                if (query.isBlank()) {
                    Spacer(Modifier.height(24.dp))
                    Text("Explorar por categoría", style = AppleType.title(dimens.sectionTitle))
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        suggestions.forEach { genre ->
                            FocusSurface(
                                onClick = { query = genre },
                                focusKey = "search:chip:$genre",
                                shape = RoundedCornerShape(50),
                            ) { focused ->
                                Text(
                                    genre,
                                    style = AppleType.headline(dimens.body).copy(
                                        color = if (focused) AppleColors.Background else AppleColors.Label,
                                    ),
                                    modifier = Modifier
                                        .background(if (focused) Color.White else AppleColors.Elevated2)
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        if (results.isEmpty()) "" else "${results.size} resultados",
                        style = AppleType.caption(dimens.caption),
                    )
                }
            }
        }
        if (query.isNotBlank() && results.isEmpty()) {
            item("empty", span = { GridItemSpan(maxLineSpan) }) {
                EmptyState("Sin resultados", "Prueba con otro título o categoría.")
            }
        }
        items(
            results,
            key = { "search:${it.id}" },
            span = { if (it.kind == ContentKind.LIVE) GridItemSpan(minOf(2, maxLineSpan)) else GridItemSpan(1) },
        ) { content: Content ->
            ContentCard(content, { nav.openContent(content.id) }, "search:${content.id}", Modifier.fillMaxWidth())
        }
    }
}