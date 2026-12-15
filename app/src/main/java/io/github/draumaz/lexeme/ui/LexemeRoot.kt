package io.github.draumaz.lexeme.ui

import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import io.github.draumaz.lexeme.ui.components.pressScale
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.ui.geometry.Rect
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import io.github.draumaz.lexeme.ui.blocks.ImageViewerHost
import io.github.draumaz.lexeme.ui.blocks.ImageViewerState
import io.github.draumaz.lexeme.ui.blocks.LocalImageViewer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.draumaz.lexeme.data.Link
import io.github.draumaz.lexeme.ui.blocks.AudioController
import io.github.draumaz.lexeme.ui.blocks.LocalAudio
import io.github.draumaz.lexeme.ui.blocks.LocalLinkHandler
import io.github.draumaz.lexeme.ui.components.LocalScrollClaim
import androidx.compose.ui.graphics.Shape
import io.github.draumaz.lexeme.ui.components.glass
import io.github.draumaz.lexeme.ui.components.ScrollClaim
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import io.github.draumaz.lexeme.ui.components.LocalSpinPaused
import io.github.draumaz.lexeme.ui.components.rememberSpin
import kotlinx.coroutines.launch
import java.net.URLEncoder

fun wiktionaryUrl(title: String): String =
    "https://en.wiktionary.org/wiki/" + URLEncoder.encode(title.replace(' ', '_'), "UTF-8").replace("%2F", "/")

@OptIn(ExperimentalComposeUiApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun LexemeRoot(
    vm: LexemeViewModel,
    settings: io.github.draumaz.lexeme.data.SettingsStore,
    openExternal: (String) -> Unit,
    share: (String) -> Unit,
) {
    val pages by vm.pages.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val suggestions by vm.suggestions.collectAsStateWithLifecycle()

    // The search field the scallop turns into, docked above the keyboard.
    var focused by remember { mutableStateOf(false) }
    var settingsOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    // Set by the search scallop; the docked bar composes (morphing out of it), then takes focus.
    var dockedSearch by remember { mutableStateOf(false) }
    // A shared search, handed to the bar to replace its local field text exactly once.
    var incomingSearch by remember { mutableStateOf<SearchRequest?>(null) }
    // Bumped per share so focus is requested again even when search was already open.
    var searchFocusTick by remember { mutableIntStateOf(0) }
    val dockedFocus = remember { FocusRequester() }
    LaunchedEffect(dockedSearch, searchFocusTick) {
        if (dockedSearch) {
            androidx.compose.runtime.withFrameNanos { }
            dockedFocus.requestFocus()
        }
    }
    // Find on page: its button morphs into a bar docked above the keyboard, as search's does.
    val find = remember { FindState() }
    val findFocus = remember { FocusRequester() }
    LaunchedEffect(find.open) {
        if (find.open) {
            androidx.compose.runtime.withFrameNanos { }
            findFocus.requestFocus()
        }
    }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun closeFind() {
        focusManager.clearFocus()
        keyboard?.hide()
        find.open = false
    }
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val audio = remember { AudioController(context.applicationContext) }
    DisposableEffect(audio) { onDispose { audio.stop() } }

    // Per-page scroll positions and "already bounced in" sets, so going back lands where you were.
    val listStates = remember { mutableMapOf<Long, LazyListState>() }
    val seenSets = remember { mutableMapOf<Long, MutableSet<Any>>() }
    val imageViewer = remember { ImageViewerState() }
    // A new page (from a link, or from another app's "Look up") always drops the search
    // field's focus, so the keyboard never lingers over the entry.
    val topId = pages.lastOrNull()?.id
    LaunchedEffect(topId) {
        focusManager.clearFocus()
        keyboard?.hide()
        dockedSearch = false
        find.reset()
        imageViewer.close()
    }
    // Keyed on the stack itself, not page contents: a page finishing loading in the
    // background mustn't cut off a pronunciation that's playing.
    val pageIds = pages.map { it.id }
    LaunchedEffect(pageIds) {
        listStates.keys.retainAll(pageIds.toSet())
        seenSets.keys.retainAll(pageIds.toSet())
        audio.stop()
    }

    // Opening a page (a recent word beside settings, on two panes, or "Look up" from another
    // app) closes settings so the page isn't hidden behind them. Not on recreation, though.
    LaunchedEffect(Unit) {
        androidx.compose.runtime.snapshotFlow { pages.lastOrNull()?.id }
            .drop(1)
            .collect { settingsOpen = false }
    }

    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    LaunchedEffect(Unit) {
        vm.searchRequests.collect { request ->
            // Search is drawn below these overlays; close them so it is actually visible.
            settingsOpen = false
            find.reset()
            imageViewer.close()
            vm.query.value = request.text
            incomingSearch = request
            dockedSearch = true
            searchFocusTick++
        }
    }

    fun submit(text: String) {
        if (text.isBlank()) return
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        focusManager.clearFocus()
        keyboard?.hide()
        vm.open(text)
    }

    val linkHandler: (Link) -> Unit = remember(vm, haptics, openExternal) {
        { link ->
            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
            when (link) {
                is Link.Wiki -> vm.open(link.title, link.fragment)
                is Link.External -> openExternal(link.url)
            }
        }
    }

    // Predictive back shrinks the current page under the finger, then pops it.
    var backProgress by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler(enabled = pages.isNotEmpty() && !focused && !find.open) { events ->
        try {
            events.collect { backProgress = it.progress }
            vm.back()
        } catch (e: CancellationException) {
            throw e
        } finally {
            backProgress = 0f
        }
    }
    BackHandler(enabled = focused) { focusManager.clearFocus() }
    // Settings get the same treatment: shrink under the finger, then slide away.
    var settingsBack by remember { mutableFloatStateOf(0f) }
    PredictiveBackHandler(enabled = settingsOpen) { events ->
        try {
            events.collect { settingsBack = it.progress }
            settingsOpen = false
        } catch (e: CancellationException) {
            throw e
        } finally {
            settingsBack = 0f
        }
    }
    // Back closes find before it leaves the page.
    BackHandler(enabled = find.open && !settingsOpen) { closeFind() }

    // The toolbar tucks into its FAB while reading down, and comes back on any upward scroll.
    // Scrolls claimed by an inner list (the language picker) don't count.
    var toolbarExpanded by remember { mutableStateOf(true) }
    // Every new (or returned-to) page starts with its toolbar out.
    LaunchedEffect(topId) { toolbarExpanded = true }
    // The search scallop itself gets out of the way while reading down, and comes back on an
    // upward scroll or once the page has been still for a second.
    var scallopHidden by remember { mutableStateOf(false) }
    LaunchedEffect(topId) { scallopHidden = false }
    val pageMoves = remember { kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
    LaunchedEffect(Unit) {
        pageMoves.collectLatest {
            kotlinx.coroutines.delay(1_000)
            scallopHidden = false
        }
    }
    val scrollClaim = remember { ScrollClaim() }
    // Idle spins pause while anything scrolls (drags and flings alike pass through here),
    // and pick up again once it has been still for a moment.
    val spinPaused = remember { mutableStateOf(false) }
    val scrollTicks = remember { kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
    LaunchedEffect(Unit) {
        scrollTicks.collectLatest {
            spinPaused.value = true
            kotlinx.coroutines.delay(250)
            spinPaused.value = false
        }
    }
    val toolbarTravel = with(LocalDensity.current) { 12.dp.toPx() }
    val nested = remember(toolbarTravel) {
        object : NestedScrollConnection {
            /** How far the page has moved in its current direction (negative is down the page). */
            var run = 0f

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed != Offset.Zero) scrollTicks.tryEmit(Unit)
                if (scrollClaim.claimed) {
                    scrollClaim.claimed = false
                    return Offset.Zero
                }
                // Distance adds up within a direction, so a slow drag (a few pixels a frame)
                // counts as much as a flick; turning around starts the count again.
                val dy = consumed.y + available.y
                if (dy == 0f) return Offset.Zero
                pageMoves.tryEmit(Unit)
                run = if ((dy > 0f) == (run > 0f)) run + dy else dy
                if (run < -toolbarTravel) {
                    toolbarExpanded = false
                    scallopHidden = true
                } else if (run > toolbarTravel) {
                    toolbarExpanded = true
                    scallopHidden = false
                }
                return Offset.Zero
            }
        }
    }

    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentPadding = PaddingValues(top = top + 16.dp, bottom = bottom + 112.dp)
    val current = pages.lastOrNull()
    // Two panes on tablets and across a dual-screen hinge: the search bar heads the start pane,
    // and the reading, its toolbar, docked search and settings all live in the end pane.
    val split = rememberPaneSplit()
    val endPane = split?.endPane ?: Modifier

    CompositionLocalProvider(
        LocalLinkHandler provides linkHandler,
        LocalScrollClaim provides scrollClaim,
        LocalAudio provides audio,
        LocalContentColor provides MaterialTheme.colorScheme.onSurface,
        LocalPaneSplit provides split,
        LocalSpinPaused provides spinPaused,
        LocalImageViewer provides imageViewer,
    ) {
        SharedTransitionLayout {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .nestedScroll(nested)
                .semantics { testTagsAsResourceId = true }
        ) {
            AnimatedContent(
                targetState = current,
                contentKey = { it?.id ?: 0L },
                transitionSpec = {
                    val forward = (targetState?.id ?: 0L) > (initialState?.id ?: 0L)
                    val slide = spring<IntOffset>(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                    val bounce = spring<Float>(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
                    if (forward) {
                        (slideInHorizontally(slide) { it / 3 } + scaleIn(bounce, initialScale = 0.9f) + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(slide) { -it / 6 } + scaleOut(targetScale = 0.94f) + fadeOut(tween(160)))
                    } else {
                        (slideInHorizontally(slide) { -it / 6 } + scaleIn(bounce, initialScale = 0.94f) + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(slide) { it / 3 } + scaleOut(targetScale = 0.88f) + fadeOut(tween(180)))
                            .apply { targetContentZIndex = -1f }
                    }
                },
                label = "pages",
            ) { page ->
                val isTop = page?.id == current?.id
                val surface = MaterialTheme.colorScheme.surface
                val pageTransition = transition
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = if (isTop && page != null) backProgress else 0f
                            val s = 1f - 0.1f * p
                            scaleX = s
                            scaleY = s
                            translationX = p * 32.dp.toPx()
                            shape = RoundedCornerShape(40.dp * p)
                            clip = p > 0f
                        }
                        // A page needs its own opaque surface only while it overlaps another
                        // (sliding in or out) or shrinks under a back gesture; otherwise the
                        // root's surface is already there, and painting it twice is pure overdraw.
                        .drawBehind {
                            val moving = pageTransition.currentState != pageTransition.targetState
                            if (moving || (isTop && backProgress > 0f)) drawRect(surface)
                        }
                ) {
                    if (page == null) {
                        HomeScreen(
                            recent = recent,
                            onOpen = ::submit,
                            onClearHistory = vm::clearHistory,
                            onOpenSettings = { settingsOpen = true },
                        )
                    } else {
                        PageScreen(
                            page = page,
                            listState = listStates.getOrPut(page.id) { LazyListState() },
                            seen = seenSets.getOrPut(page.id) { HashSet() },
                            contentPadding = contentPadding,
                            onOpen = ::submit,
                            onRetry = { vm.retry(page) },
                            onLoadMore = { kind -> vm.loadMore(page.id, kind) },
                            onJumpToLetter = { letter -> vm.jumpToLetter(page.id, letter) },
                            find = find.takeIf { it.open && isTop },
                        )
                    }
                }
            }

            // Pages scroll up under the status bar; a short fade behind it keeps the clock and
            // icons readable over text without painting a bar across the page.
            if (current != null) {
                val surface = MaterialTheme.colorScheme.surface
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(top + 16.dp)
                        .background(
                            Brush.verticalGradient(
                                0f to surface.copy(alpha = 0.95f),
                                0.55f to surface.copy(alpha = 0.8f),
                                1f to surface.copy(alpha = 0f),
                            )
                        )
                )
            }

            AnimatedVisibility(focused, enter = fadeIn(), exit = fadeOut()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                        .clickable(interactionSource = null, indication = null) { focusManager.clearFocus() }
                )
            }

            // The search scallop's bar: docked above the keyboard, its field morphing out of the
            // scallop (shared bounds), and back into it when search closes.
            AnimatedVisibility(
                visible = dockedSearch || focused,
                enter = fadeIn(),
                exit = fadeOut(),
                // In the end pane: stacked, its suggestions fill the room between hinge and keyboard
                // (scrolling if need be) rather than growing up across the hinge.
                modifier = Modifier
                    .fillMaxSize()
                    .then(endPane)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            ) {
                SearchBar(
                    query = query,
                    onQueryChange = { vm.query.value = it },
                    onSubmit = ::submit,
                    focused = focused,
                    onFocusChange = {
                        // Losing focus folds the docked bar back into the scallop.
                        if (focused && !it) dockedSearch = false
                        focused = it
                    },
                    focusRequester = dockedFocus,
                    canGoBack = pages.isNotEmpty(),
                    onBack = {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        if (focused) focusManager.clearFocus() else vm.back()
                    },
                    suggestions = suggestions,
                    recent = recent,
                    fromBottom = true,
                    modifier = Modifier.fillMaxSize(),
                    fieldModifier = Modifier.sharedBounds(
                        rememberSharedContentState(SearchMorphKey),
                        animatedVisibilityScope = this,
                        boundsTransform = SearchMorphBounds,
                    ),
                    externalSearch = incomingSearch,
                    onExternalSearchApplied = { id ->
                        if (incomingSearch?.id == id) incomingSearch = null
                    },
                )
            }

            // Find on page's bar: docked above the keyboard, morphing out of its button like search's.
            AnimatedVisibility(
                visible = find.open,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(endPane)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            ) {
                FindBar(
                    find = find,
                    focusRequester = findFocus,
                    onClose = {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        closeFind()
                    },
                    modifier = Modifier
                        .sharedBounds(
                            rememberSharedContentState(FindMorphKey),
                            animatedVisibilityScope = this,
                            boundsTransform = SearchMorphBounds,
                        )
                        .onGloballyPositioned { find.barTop = it.positionInRoot().y },
                )
            }

            // One search scallop, bottom centre on every screen (turning only on the landing page). On
            // pages, back and share sit in see-through circles either side of it whenever it shows;
            // find and up-one-language above it tuck away while reading down.
            AnimatedVisibility(
                visible = !focused && !dockedSearch && !find.open && !scallopHidden,
                enter = scaleIn(spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = scaleOut(spring(stiffness = Spring.StiffnessMedium)) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(endPane)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
            ) {
                val group = this
                val title = when (val state = current?.state) {
                    is PageState.Loaded -> state.entry.title
                    is PageState.Category -> state.category.title
                    else -> current?.title.orEmpty()
                }
                val pillsShown = current != null && toolbarExpanded
                val pickerOffset = with(LocalDensity.current) { languageScrollOffset(split).roundToPx() }
                // Up-one-language only once the page's top is a screen or more behind you.
                val listState = current?.id?.let { id -> listStates.getOrPut(id) { LazyListState() } }
                val farFromTop by remember(listState) {
                    derivedStateOf {
                        val s = listState ?: return@derivedStateOf false
                        val info = s.layoutInfo
                        val viewport = info.viewportEndOffset - info.viewportStartOffset
                        val visible = info.visibleItemsInfo
                        if (viewport <= 0 || visible.isEmpty()) return@derivedStateOf false
                        // Rows above the screen aren't measured; estimate them from the ones on it.
                        val average = visible.sumOf { it.size } / visible.size
                        s.firstVisibleItemIndex * average + s.firstVisibleItemScrollOffset > viewport
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Up-one-language and find on page float just above the scallop, centred over it
                // together (or find alone), so home and share either side stay balanced.
                val canFind = current?.state is PageState.Loaded
                Row(verticalAlignment = Alignment.Bottom) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = pillsShown && farFromTop,
                    // Its width grows and shrinks too, so find on page glides aside to make room.
                    enter = expandHorizontally(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), expandFrom = Alignment.Start) +
                        scaleIn(spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.3f, transformOrigin = TransformOrigin(0.5f, 1f)) +
                        slideInVertically(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) { it / 2 } + fadeIn(),
                    exit = shrinkHorizontally(spring(stiffness = Spring.StiffnessMedium), shrinkTowards = Alignment.Start) +
                        scaleOut(spring(stiffness = Spring.StiffnessMedium), targetScale = 0.3f, transformOrigin = TransformOrigin(0.5f, 1f)) +
                        slideOutVertically(spring(stiffness = Spring.StiffnessMedium)) { it / 2 } + fadeOut(),
                ) {
                    ScallopButton(
                        icon = Icons.Rounded.ArrowUpward,
                        // Category pages have no languages: the same button just goes to the top.
                        description = if (current?.state is PageState.Category) "Back to top" else "Up one language",
                        size = 52.dp,
                        modifier = Modifier.padding(bottom = 10.dp, end = if (canFind) 12.dp else 0.dp).testTag("toolbar_top"),
                    ) {
                        val id = current?.id ?: return@ScallopButton
                        val languageRows = (current.state as? PageState.Loaded)?.entry?.let { languageRowIndices(it, overviewApart = split != null) }.orEmpty()
                        scope.launch { listStates[id]?.scrollUpOneLanguage(languageRows, pickerOffset) }
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = pillsShown && canFind,
                    enter = scaleIn(spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.3f, transformOrigin = TransformOrigin(0.5f, 1f)) +
                        slideInVertically(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) { it / 2 } + fadeIn(),
                    exit = scaleOut(spring(stiffness = Spring.StiffnessMedium), targetScale = 0.3f, transformOrigin = TransformOrigin(0.5f, 1f)) +
                        slideOutVertically(spring(stiffness = Spring.StiffnessMedium)) { it / 2 } + fadeOut(),
                ) {
                    ScallopButton(
                        icon = Icons.Rounded.FindInPage,
                        description = "Find on page",
                        size = 52.dp,
                        modifier = Modifier
                            .padding(bottom = 10.dp)
                            .sharedBounds(
                                rememberSharedContentState(FindMorphKey),
                                animatedVisibilityScope = group,
                                boundsTransform = SearchMorphBounds,
                            )
                            .testTag("toolbar_find"),
                    ) { find.open = true }
                }
                }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    SearchFab(
                        onClick = { dockedSearch = true },
                        spinning = current == null,
                        modifier = Modifier.sharedBounds(
                            rememberSharedContentState(SearchMorphKey),
                            animatedVisibilityScope = this@AnimatedVisibility,
                            boundsTransform = SearchMorphBounds,
                        ),
                    )
                    // Back and share sit as matching scallops the same distance either side of the scallop.
                    // One page deep, back is home, so it says so; deeper, it pops a page and a long
                    // press goes straight home.
                    val deep = pages.size > 1
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            ToolbarPill(current != null, towardEnd = true, tag = "toolbar") {
                                ScallopButton(
                                    if (deep) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Home,
                                    if (deep) "Back" else "Home",
                                    modifier = Modifier.testTag("toolbar_back"),
                                    onLongClick = if (deep) ({ vm.home() }) else null,
                                    longClickLabel = if (deep) "Home" else null,
                                ) { vm.back() }
                            }
                        }
                        Spacer(Modifier.width(SearchFabSize + 16.dp))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            ToolbarPill(current != null, towardEnd = false, tag = "toolbar_end") {
                                ScallopButton(Icons.Rounded.Share, "Share", modifier = Modifier.testTag("toolbar_share")) { share(wiktionaryUrl(title)) }
                            }
                        }
                    }
                }
                }
            }

            SnackbarHost(
                snackbar,
                Modifier
                    .align(Alignment.BottomCenter)
                    .then(endPane)
                    .navigationBarsPadding()
                    // Just clear of the scallop: 16dp below it, its height, and a 12dp gap.
                    .padding(bottom = 16.dp + SearchFabSize + 12.dp),
            )

            // Settings slide in over everything, springing a little on arrival.
            AnimatedVisibility(
                visible = settingsOpen,
                enter = slideInHorizontally(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
                exit = slideOutHorizontally(spring(stiffness = Spring.StiffnessMedium)) { it } + fadeOut(),
                modifier = endPane,
            ) {
                SettingsScreen(
                    modifier = Modifier.graphicsLayer {
                        val p = settingsBack
                        val sc = 1f - 0.1f * p
                        scaleX = sc
                        scaleY = sc
                        translationX = p * 32.dp.toPx()
                        shape = RoundedCornerShape(40.dp * p)
                        clip = p > 0f
                    },
                    settings = settings,
                    recentCount = recent.size,
                    onClearHistory = vm::clearHistory,
                    openExternal = openExternal,
                    onBack = { settingsOpen = false },
                )
            }

            // A tapped picture flies out of its card to full size, over both panes.
            ImageViewerHost(imageViewer)
        }
        }
    }
}

/**
 * A button beside the search scallop, springing in from
 * (or tucking back into) the scallop's side. [towardEnd] means the scallop is on its right.
 */
@Composable
private fun ToolbarPill(visible: Boolean, towardEnd: Boolean, tag: String, content: @Composable () -> Unit) {
    val origin = TransformOrigin(if (towardEnd) 1f else 0f, 0.5f)
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow), initialScale = 0.3f, transformOrigin = origin) +
            slideInHorizontally(spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) { if (towardEnd) it / 2 else -it / 2 } +
            fadeIn(),
        exit = scaleOut(spring(stiffness = Spring.StiffnessMedium), targetScale = 0.3f, transformOrigin = origin) +
            slideOutHorizontally(spring(stiffness = Spring.StiffnessMedium)) { if (towardEnd) it / 2 else -it / 2 } +
            fadeOut(),
    ) {
        Box(Modifier.testTag(tag)) { content() }
    }
}

/**
 * A small version of the search scallop for the controls around it: a cookie in the same
 * frosted glass that squishes when pressed and kicks round when tapped. Unlike the scallop on
 * the landing page it doesn't idly turn.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScallopButton(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 60.dp,
    /** An optional second action on long press, announced to TalkBack as [longClickLabel]. */
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
    onClick: () -> Unit,
) {
    val kick = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = MaterialShapes.Cookie9Sided.toShape()
    Box(
        modifier
            .size(size)
            .pressScale(interaction, 0.86f)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onLongClickLabel = longClickLabel,
                onLongClick = onLongClick?.let { long ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        // A full turn the other way, so a long press feels different from a tap.
                        scope.launch { kick.animateTo(kick.value + 360f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow)) }
                        long()
                    }
                },
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                scope.launch { kick.animateTo(kick.value - 120f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow)) }
                onClick()
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                // No idle turn: these only show on pages, where it would distract from reading.
                .graphicsLayer { rotationZ = kick.value }
                .toolbarGlass(shape)
        )
        // Icons that change (back turning into home) swap with a quick scale and fade.
        AnimatedContent(
            icon,
            transitionSpec = { (scaleIn(initialScale = 0.6f) + fadeIn()) togetherWith (scaleOut(targetScale = 0.6f) + fadeOut()) },
            label = "scallopIcon",
        ) { shown ->
            Icon(shown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(size * 0.42f))
        }
    }
}

/**
 * The glass for the controls around the search scallop (back, share and up-one-language). They keep
 * their surfaceContainerHighest tone, more heavily than the scallop keeps its tint: their icons
 * are plain onSurface, so the page behind should glow through rather than compete. Before
 * Android 17 QPR2 they keep the see-through fill they always had.
 */
@Composable
private fun Modifier.toolbarGlass(shape: Shape): Modifier {
    val container = MaterialTheme.colorScheme.surfaceContainerHighest
    return glass(
        shape = shape,
        tint = container.copy(alpha = ToolbarGlassTint),
        fallback = container.copy(alpha = 0.86f),
    )
}

private const val ToolbarGlassTint = 0.6f

private const val SearchMorphKey = "searchMorph"
private const val FindMorphKey = "findMorph"

/** A slightly bouncy spring for the scallop-to-bar morph, so the bar lands with a little give. */
@OptIn(ExperimentalSharedTransitionApi::class)
private val SearchMorphBounds = BoundsTransform { _, _ ->
    spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = Rect.VisibilityThreshold)
}
