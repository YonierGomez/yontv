package com.yontv.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yontv.app.data.ContentKind
import com.yontv.app.ui.components.AppIcons
import com.yontv.app.ui.components.FocusMemory
import com.yontv.app.ui.components.LocalFocusMemory
import com.yontv.app.ui.components.TvColumnBringIntoViewSpec
import com.yontv.app.ui.screens.BrowseScreen
import com.yontv.app.ui.screens.DetailScreen
import com.yontv.app.ui.screens.HomeScreen
import com.yontv.app.ui.screens.LiveScreen
import com.yontv.app.ui.screens.PlayerScreen
import com.yontv.app.ui.screens.SearchScreen
import com.yontv.app.ui.screens.SettingsScreen
import com.yontv.app.ui.theme.AppleColors
import com.yontv.app.ui.theme.AppleType
import com.yontv.app.ui.theme.LocalDimens

/** Acciones de navegación compartidas por todas las pantallas. */
class Nav(private val vm: AppViewModel, private val memory: FocusMemory) {
    fun open(screen: Screen) {
        memory.stack.add(memory.last)
        vm.open(screen)
    }

    fun openContent(id: String) {
        val content = vm.state.value.find(id) ?: return
        if (content.kind == ContentKind.LIVE) open(Screen.Player(id)) else open(Screen.Detail(id))
    }

    fun play(contentId: String, episodeId: String? = null) {
        val content = vm.state.value.find(contentId) ?: return
        val episode = content.episodes.firstOrNull { it.id == episodeId }
        memory.stack.add(memory.last)
        vm.play(content, episode)
    }

    fun back(): Boolean {
        val hadScreen = vm.backStack.isNotEmpty()
        val handled = vm.back()
        if (hadScreen) memory.pending = memory.stack.removeLastOrNull()
        return handled
    }
}

/** Indica si la pantalla actual se desplazó hacia abajo (en TV la barra de pestañas se oculta, como en tvOS). */
val LocalContentScrolled = staticCompositionLocalOf { mutableStateOf(false) }

@Composable
fun ReportScroll(isScrolled: () -> Boolean) {
    val scrolled = LocalContentScrolled.current
    LaunchedEffect(Unit) { snapshotFlow(isScrolled).collect { scrolled.value = it } }
}

@Composable
fun YonTVApp(vm: AppViewModel, onExit: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val memory = remember { FocusMemory() }
    val nav = remember(vm) { Nav(vm, memory) }
    val holder = rememberSaveableStateHolder()
    val top = vm.backStack.lastOrNull()

    BackHandler { if (!nav.back()) onExit() }

    CompositionLocalProvider(LocalFocusMemory provides memory) {
        Box(Modifier.fillMaxSize().background(AppleColors.Background)) {
            when (top) {
                null -> holder.SaveableStateProvider("tabs") { MainTabs(vm, nav, state) }
                is Screen.Detail -> holder.SaveableStateProvider("detail:${top.contentId}") {
                    val content = state.find(top.contentId)
                    if (content == null) nav.back() else DetailScreen(content, state, nav, vm::toggleFavorite, vm::loadEpisodes)
                }
                is Screen.Player -> key(top) {
                    val content = state.find(top.contentId)
                    if (content == null) {
                        nav.back()
                    } else if (top.episodeId != null && content.seriesRef != null && content.episodes.none { it.id == top.episodeId }) {
                        // Reanudar un episodio de una serie Xtream cuyos episodios aún no se han pedido.
                        LaunchedEffect(content.id) { vm.loadEpisodes(content) }
                        val error = state.episodesError[content.id]
                        if (error != null) LaunchedEffect(error) { nav.back() }
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            androidx.compose.material3.CircularProgressIndicator(color = Color.White)
                        }
                    } else {
                        val episode = content.episodes.firstOrNull { it.id == top.episodeId }
                        PlayerScreen(
                            content = content,
                            episode = episode,
                            startPositionMs = state.progress[episode?.id ?: content.id]?.positionMs ?: 0L,
                            onBack = { nav.back() },
                            onProgress = { pos, dur -> vm.saveProgress(content.id, episode?.id, pos, dur) },
                            onEnded = {
                                val next = episode?.let { e -> content.episodes.getOrNull(content.episodes.indexOf(e) + 1) }
                                if (next != null) vm.replaceTop(Screen.Player(content.id, next.id)) else nav.back()
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MainTabs(vm: AppViewModel, nav: Nav, state: AppState) {
    val dimens = LocalDimens.current
    val holder = rememberSaveableStateHolder()
    val tab by vm.tab
    val tvSpec = remember { TvColumnBringIntoViewSpec() }
    val scrolled = remember { mutableStateOf(false) }
    val contentRequester = remember { FocusRequester() }

    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalBringIntoViewSpec provides if (dimens.isTv) tvSpec else LocalBringIntoViewSpec.current,
            LocalContentScrolled provides scrolled,
        ) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tabs",
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(contentRequester)
                    .focusRestorer()
                    .focusGroup(),
            ) { current ->
                holder.SaveableStateProvider(current.name) {
                    when (current) {
                        Tab.HOME -> HomeScreen(state, nav, vm::toggleFavorite)
                        Tab.MOVIES -> BrowseScreen("Películas", state.ofKind(ContentKind.MOVIE), nav)
                        Tab.SERIES -> BrowseScreen("Series", state.ofKind(ContentKind.SERIES), nav)
                        Tab.LIVE -> LiveScreen(state.ofKind(ContentKind.LIVE), nav)
                        Tab.SEARCH -> SearchScreen(state, nav)
                        Tab.SETTINGS -> SettingsScreen(state, vm)
                    }
                }
            }
        }
        if (dimens.isTv) {
            TvTopBar(
                selected = tab,
                contentScrolled = scrolled.value,
                contentRequester = contentRequester,
                onSelect = { vm.tab.value = it },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(Color.Black.copy(alpha = 0.72f)),
            )
            PhoneTabBar(selected = tab, onSelect = { vm.tab.value = it }, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

private val tabIcons: Map<Tab, ImageVector> = mapOf(
    Tab.SEARCH to Icons.Filled.Search,
    Tab.HOME to Icons.Filled.Home,
    Tab.MOVIES to AppIcons.Movie,
    Tab.SERIES to AppIcons.Series,
    Tab.LIVE to AppIcons.LiveTv,
    Tab.SETTINGS to Icons.Filled.Settings,
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvTopBar(
    selected: Tab,
    contentScrolled: Boolean,
    contentRequester: FocusRequester,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val requesters = remember { Tab.entries.associateWith { FocusRequester() } }
    var hasFocus by remember { mutableStateOf(false) }
    // Sigue en la composición aunque esté oculta para que el D-pad pueda volver a ella.
    val alpha by animateFloatAsState(if (contentScrolled && !hasFocus) 0f else 1f, label = "topBarAlpha")
    Box(
        modifier
            .graphicsLayer { this.alpha = alpha }
            .onFocusChanged { hasFocus = it.hasFocus }
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent)))
            .padding(top = 18.dp, bottom = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .focusRestorer(requesters.getValue(selected))
                .focusGroup()
                .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { tab ->
                TvTabItem(
                    tab = tab,
                    selected = tab == selected,
                    iconOnly = tab == Tab.SEARCH || tab == Tab.SETTINGS,
                    requester = requesters.getValue(tab),
                    downTarget = contentRequester,
                    onSelect = { onSelect(tab) },
                )
            }
        }
    }
}

@Composable
private fun TvTabItem(
    tab: Tab,
    selected: Boolean,
    iconOnly: Boolean,
    requester: FocusRequester,
    downTarget: FocusRequester,
    onSelect: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val bg by animateColorAsState(
        when {
            focused -> Color.White
            selected -> AppleColors.GlassStrong
            else -> Color.Transparent
        },
        label = "tabBg",
    )
    val fg = when {
        focused -> Color.Black
        selected -> Color.White
        else -> AppleColors.SecondaryLabel
    }
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, label = "tabScale")
    Box(
        Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(bg, CircleShape)
            .focusProperties { down = downTarget }
            .focusRequester(requester)
            .onFocusChanged { if (it.isFocused) onSelect() }
            .clickable(interactionSource = interaction, indication = null, onClick = onSelect)
            .height(34.dp)
            .padding(horizontal = if (iconOnly) 9.dp else 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (iconOnly) {
            Icon(tabIcons.getValue(tab), contentDescription = tab.title, tint = fg, modifier = Modifier.size(18.dp))
        } else {
            Text(tab.title, style = AppleType.headline(14.sp).copy(color = fg))
        }
    }
}

@Composable
private fun PhoneTabBar(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val order = listOf(Tab.HOME, Tab.MOVIES, Tab.SERIES, Tab.LIVE, Tab.SEARCH, Tab.SETTINGS)
    Column(
        modifier
            .fillMaxWidth()
            .background(Color(0xF0121214)),
    ) {
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(AppleColors.Separator))
        Row(Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 4.dp)) {
            order.forEach { tab ->
                val tint = if (tab == selected) Color.White else Color(0xFF8E8E93)
                Column(
                    Modifier
                        .weight(1f)
                        .clickable(interactionSource = null, indication = null) { onSelect(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(tabIcons.getValue(tab), contentDescription = tab.title, tint = tint, modifier = Modifier.size(25.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(tab.title, style = AppleType.caption(10.sp, tint), maxLines = 1)
                }
            }
        }
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

val PhoneTabBarHeight = 58.dp
