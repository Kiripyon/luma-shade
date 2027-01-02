package com.supershade.ui.shade

import android.content.Intent
import android.os.Build
import androidx.compose.ui.platform.LocalContext
import com.supershade.haptics.LocalSuperHaptics
import com.supershade.haptics.SuperHaptics
import com.supershade.ui.shade.pixel.PixelHeader
import com.supershade.ui.shade.pixel.PixelQuickSettingsGrid
import com.supershade.ui.shade.pixel.PixelBrightnessSlider
import com.supershade.ui.shade.pixel.PixelMediaCard
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.supershade.settings.SplitGestureMode
import com.supershade.ui.theme.BackdropTheme
import com.supershade.ui.theme.LocalBackdropTheme
import com.supershade.ui.theme.LocalCardBorderWidth
import com.supershade.ui.theme.LocalShadeShapeScheme
import com.supershade.ui.theme.LocalShadeTheme
import com.supershade.ui.theme.ShadeShapeScheme
import com.supershade.ui.theme.getCardBorder
import com.supershade.viewmodel.ShadePanel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.supershade.domain.notification.model.ShadeCategory
import com.supershade.ui.theme.CyberpunkShadeTheme
import com.supershade.ui.theme.NothingShadeTheme
import com.supershade.ui.theme.OneUiShadeTheme
import com.supershade.ui.theme.PixelShadeTheme
import com.supershade.ui.theme.PureMaterialShadeTheme
import com.supershade.ui.theme.ShadeTheme
import com.supershade.viewmodel.ShadeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.onSizeChanged
import com.supershade.overlay.DismissReason
import com.supershade.overlay.ShadeMotionController
import com.supershade.overlay.ShadePhase

@Composable
fun ShadeRoot(
    viewModel: ShadeViewModel,
    motion: ShadeMotionController,
    onDismiss: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var isEditingTiles by remember { mutableStateOf(false) }
    val isQsExpanded = state.isQsExpanded || isEditingTiles
    var mediaCollapsed by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    var showPowerMenu by remember { mutableStateOf(false) }

    val categoryCounts by remember {
        derivedStateOf {
            val all = state.allNotifications
            val counts = mutableMapOf<ShadeCategory, Int>()
            all.forEach { n -> counts[n.category] = (counts[n.category] ?: 0) + 1 }
            counts[ShadeCategory.All] = all.size
            counts as Map<ShadeCategory, Int>
        }
    }

    val isAmoled = state.darkThemeMode == com.supershade.ui.theme.DarkThemeMode.AMOLED
    val themeWrapper: @Composable (@Composable () -> Unit) -> Unit = when (state.theme) {
        ShadeTheme.Pixel -> { content ->
            PixelShadeTheme(
                isAmoled = isAmoled,
                darkThemeMode = state.darkThemeMode,
                accentColor = state.accentColor,
                monetBlendStrength = state.monetAccentStrength,
                content = content,
            )
        }
        ShadeTheme.PureMaterial -> { content ->
            PureMaterialShadeTheme(
                isAmoled = isAmoled,
                darkThemeMode = state.darkThemeMode,
                accentColor = state.accentColor,
                monetBlendStrength = state.monetAccentStrength,
                content = content,
            )
        }
        ShadeTheme.Nothing -> { content ->
            NothingShadeTheme(
                isAmoled = isAmoled,
                darkThemeMode = state.darkThemeMode,
                accentColor = state.accentColor,
                monetBlendStrength = state.monetAccentStrength,
                content = content,
            )
        }
        ShadeTheme.Cyberpunk -> { content ->
            CyberpunkShadeTheme(
                isAmoled = isAmoled,
                darkThemeMode = state.darkThemeMode,
                accentColor = state.accentColor,
                monetBlendStrength = state.monetAccentStrength,
                content = content,
            )
        }
        else -> { content ->
            OneUiShadeTheme(
                isAmoled = isAmoled,
                darkThemeMode = state.darkThemeMode,
                accentColor = state.accentColor,
                monetBlendStrength = state.monetAccentStrength,
                content = content,
            )
        }
    }

    val coroutineScope = rememberCoroutineScope()
    // Reading the phase here recomposes only on phase changes (a few per open/close);
    // per-frame progress is read in draw/layer lambdas below.
    val isSettled = motion.phase == ShadePhase.OPEN
    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600
    // Unfolded foldables and tablets: notifications and Quick Settings side by side.
    // Judged by the shortest side, so a phone held sideways stays one centred column.
    val twoPane = LocalConfiguration.current.smallestScreenWidthDp >= 600

    val pagerState = rememberPagerState(
        initialPage = if (state.activePanel == ShadePanel.QUICK_SETTINGS) 1 else 0,
        pageCount = { 2 }
    )

    val haptics = LocalSuperHaptics.current ?: remember(context) { SuperHaptics(context) }

    val handleTileClick: (com.supershade.domain.tile.TileDefinition) -> Unit = { tile ->
        when (tile.id.lowercase()) {
            "powermenu", "power_menu" -> {
                haptics.sheetDetent()
                showPowerMenu = true
            }
            "screenshot", "take_screenshot" -> {
                haptics.sheetDetent()
                viewModel.takeScreenshot()
            }
            else -> viewModel.toggleTile(tile)
        }
    }

    LaunchedEffect(state.activePanel) {
        val targetPage = if (state.activePanel == ShadePanel.QUICK_SETTINGS) 1 else 0
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(
                targetPage,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 500f,
                )
            )
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        val targetPanel = if (pagerState.currentPage == 1) ShadePanel.QUICK_SETTINGS else ShadePanel.NOTIFICATIONS
        if (state.activePanel != targetPanel) {
            haptics.sheetDetent()
            viewModel.setActivePanel(targetPanel)
        }
    }

    // Leave edit mode whenever the shade closes.
    LaunchedEffect(state.isOpen) {
        if (!state.isOpen) isEditingTiles = false
    }

    val isTogether = state.splitGestureMode.isTogether
    val activePanel = state.activePanel

    // The shade stays composed between openings (1.1+), so scroll positions would persist.
    // Every opening should start at the top (tiles + brightness first), like the system shade.
    val togetherScroll = rememberScrollState()
    // Notifications expand on a downward drag only while the panel is scrolled to the top.
    val togetherAtTop = remember(togetherScroll) { derivedStateOf { togetherScroll.value == 0 } }
    val qsPageScroll = rememberScrollState()
    LaunchedEffect(Unit) {
        var previous = motion.phase
        androidx.compose.runtime.snapshotFlow { motion.phase }.collect { phase ->
            val startingToOpen = previous == ShadePhase.HIDDEN && phase != ShadePhase.HIDDEN
            if (phase == ShadePhase.HIDDEN || startingToOpen) {
                togetherScroll.scrollTo(0)
                qsPageScroll.scrollTo(0)
            }
            previous = phase
        }
    }

    // Two-step Quick Settings. The second pull now follows the finger: qsFrac (0 = quick
    // panel, 1 = full Quick Settings) tracks the drag 1:1 over the real height difference,
    // and on release it springs to whichever end the position/velocity points to.
    val qsFlingPx = with(androidx.compose.ui.platform.LocalDensity.current) { 600.dp.toPx() }
    val qsMinRangePx = with(androidx.compose.ui.platform.LocalDensity.current) { 160.dp.toPx() }
    val qsPull = remember { QsPullTracker() }
    var qsFrac by remember { mutableFloatStateOf(if (state.isQsExpanded) 1f else 0f) }
    val qsScope = rememberCoroutineScope()
    var qsAnimJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val qsRange = remember { QsRange() }
    fun animateQsTo(target: Float, velocity: Float = 0f) {
        qsAnimJob?.cancel()
        qsAnimJob = qsScope.launch {
            androidx.compose.animation.core.animate(
                initialValue = qsFrac, targetValue = target,
                initialVelocity = velocity / qsRange.px(qsMinRangePx),
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
            ) { v, _ -> qsFrac = v.coerceIn(0f, 1f) }
        }
    }
    // Expanded/collapsed changed elsewhere (handle tap, shade reset, edit mode): follow it.
    LaunchedEffect(state.isQsExpanded) {
        if (!qsPull.dragging) animateQsTo(if (state.isQsExpanded) 1f else 0f)
    }
    fun qsPullBy(delta: Float, expanded: Boolean): Boolean {
        if (!qsPull.dragging) {
            // Start only in the direction that changes something.
            if (!expanded && delta <= 0f && qsFrac <= 0f) return false
            if (expanded && delta >= 0f && qsFrac >= 1f) return false
            qsPull.dragging = true
            qsAnimJob?.cancel()
            if (!expanded) viewModel.setQsExpanded(true)   // lay out the full page, revealed by qsFrac
        }
        qsFrac = (qsFrac + delta / qsRange.px(qsMinRangePx)).coerceIn(0f, 1f)
        qsPull.acc += delta
        return true
    }
    fun qsPullRelease(velocity: Float, expanded: Boolean) {
        if (qsPull.dragging) {
            val open = when {
                velocity > qsFlingPx -> true
                velocity < -qsFlingPx -> false
                else -> qsFrac > 0.5f
            }
            haptics.sheetDetent()
            viewModel.setQsExpanded(open)
            animateQsTo(if (open) 1f else 0f, velocity)
        }
        qsPull.reset()
    }

    val hasQsPages = isTogether && state.theme !is ShadeTheme.Glass
    val nestedScrollConnection = remember(hasQsPages, isTogether, isQsExpanded, activePanel, isEditingTiles, state.theme) {
        object : NestedScrollConnection {
            // Glass: set once the list has moved, so the same swipe doesn't go on to close.
            private var listScrolled = false

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (isEditingTiles) return Offset.Zero
                val dy = available.y
                // The panel is already following the finger: keep feeding it (both
                // directions) so reversing the gesture never makes the list jump.
                if (motion.isDragging && source == NestedScrollSource.UserInput) {
                    motion.dragBy(dy)
                    return Offset(0f, dy)
                }
                // Swiping UP in Together mode while Quick Settings is expanded collapses
                // it first (after a deliberate pull), before the list or panel moves.
                if (dy < 0f && hasQsPages && isQsExpanded && source == NestedScrollSource.UserInput) {
                    qsPullBy(dy, expanded = true)
                    return Offset(0f, dy)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (isEditingTiles) return Offset.Zero
                val dy = available.y
                if (consumed.y < 0f && state.theme is ShadeTheme.Glass) listScrolled = true
                if (dy < 0f && listScrolled && !motion.isDragging) return Offset.Zero
                // Pulled down past the top of the list in Together mode: second step,
                // expand Quick Settings once the pull is deliberate.
                if (dy > 0f && hasQsPages && !isQsExpanded && source == NestedScrollSource.UserInput) {
                    qsPullBy(dy, expanded = false)
                    return Offset(0f, dy)
                }
                // Upward scroll the list could not use (it is at its end, or too short to
                // scroll): hand the rest of the gesture to the panel.
                if (dy < 0f && source == NestedScrollSource.UserInput) {
                    if (!motion.isDragging) motion.beginCloseDrag()
                    motion.dragBy(dy)
                    return Offset(0f, dy)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                listScrolled = false
                if (motion.isDragging) {
                    qsPull.reset()
                    motion.endDrag(available.y)
                    return available
                }
                val consumedByQs = qsPull.dragging
                if (hasQsPages) qsPullRelease(available.y, isQsExpanded) else qsPull.reset()
                return if (consumedByQs) available else Velocity.Zero
            }
        }
    }

    // Shown inside the shade: a system Toast would sit behind the overlay.
    var snoozeNotice by remember { mutableStateOf<String?>(null) }
    val confirmedSnooze: (String, Long) -> Unit = { key, delayMs ->
        viewModel.snoozeNotification(key, delayMs)
        val minutes = delayMs / 60_000L
        val length = if (minutes >= 60 && minutes % 60 == 0L) "${minutes / 60} h" else "$minutes min"
        snoozeNotice = "Snoozed for $length"
    }
    LaunchedEffect(snoozeNotice) {
        if (snoozeNotice != null) {
            kotlinx.coroutines.delay(2500L)
            snoozeNotice = null
        }
    }

    val shapeScheme = remember(state.theme, state.tileShape) {
        ShadeShapeScheme.forTheme(state.theme, state.tileShape)
    }

    val backdropTheme = state.backdropTheme

    BackHandler(enabled = state.isOpen) {
        if (showPowerMenu) {
            haptics.sheetDetent()
            showPowerMenu = false
        } else if (state.isHistorySheetOpen) {
            haptics.sheetDetent()
            viewModel.closeHistorySheet()
        } else if (state.activeTileDetail != null) {
            viewModel.closeTileDetail()
        } else if (isEditingTiles) {
            haptics.sheetDetent()
            isEditingTiles = false
        } else if (isTogether && state.isQsExpanded && state.theme !is ShadeTheme.Glass) {
            haptics.sheetDetent()
            viewModel.setQsExpanded(false)
        } else {
            haptics.sheetDetent()
            motion.dismiss(DismissReason.BACK)
        }
    }

    CompositionLocalProvider(
        LocalShadeTheme provides state.theme,
        LocalCardBorderWidth provides state.cardBorderWidth,
        LocalShadeShapeScheme provides shapeScheme,
        LocalBackdropTheme provides backdropTheme,
    ) {
        themeWrapper {
            Box(modifier = Modifier.fillMaxSize()) {
                // Dimmer scrim — fades with the panel's position; tapping it dismisses.
                val opacity = state.backdropOpacity.coerceIn(0.20f, 1.00f)
                val baseScrimAlpha = when {
                    opacity >= 0.99f -> 0.70f
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> (opacity * 0.36f).coerceIn(0.12f, 0.45f)
                    else -> (opacity * 0.65f).coerceIn(0.25f, 0.75f)
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val p = motion.progress.coerceIn(0f, 1f)
                            drawRect(Color.Black, alpha = baseScrimAlpha * p)
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = isSettled,
                            onClick = {
                                haptics.lightTap()
                                motion.dismiss(DismissReason.SCRIM_TAP)
                            }
                        ),
                )

                // Shade panel. It stays composed between openings; its position is a pure
                // graphics-layer transform of the motion controller's progress, so the
                // panel follows the finger without recomposition or relayout.
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    // Each backdrop style lets a different amount of the window blur show through
                    // (it used to be the same ~78% grey for every style, hiding the blur). If the
                    // system has window blur off (Battery Saver, accessibility), stay readable.
                    val blurAvailable by com.supershade.overlay.CrossWindowBlur.enabled.collectAsState()
                    // Known limitation: with Block system shade on, some devices (a Pixel) never
                    // draw the window blur behind Blurry on screen (it shows in screenshots and
                    // recordings only), leaving its dark glass see-through. So in that case
                    // Blurry is a thick dark glass that's easy to read without the blur.
                    val blockingSystemShade by org.koin.compose.koinInject<com.supershade.settings.ShadeSettings>()
                        .blockSystemShade.collectAsState(initial = false)
                    val panelAlpha = when {
                        backdropTheme == BackdropTheme.OPAQUE || opacity >= 0.99f -> 1f
                        !blurAvailable -> opacity.coerceAtLeast(0.88f)
                        backdropTheme == BackdropTheme.BLURRY && blockingSystemShade -> opacity.coerceAtLeast(0.6f) * 0.92f
                        backdropTheme == BackdropTheme.BLURRY -> opacity * 0.58f
                        backdropTheme == BackdropTheme.LIQUID_GLASS -> opacity * 0.50f
                        backdropTheme == BackdropTheme.FROSTED_GLASS -> opacity * 0.66f
                        backdropTheme == BackdropTheme.TRANSPARENT -> opacity * 0.30f
                        else -> opacity
                    }
                    // Each style also has its own tint, so they differ even when the system has
                    // window blur off: Frosted milky/light, Blurry deep/dark, Liquid cool + sheen.
                    val baseTint = when {
                        isAmoled -> Color(0xFF05070A)
                        backdropTheme == BackdropTheme.FROSTED_GLASS ->
                            androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surface, Color.White, 0.16f)
                        backdropTheme == BackdropTheme.BLURRY ->
                            androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surface, Color.Black, 0.35f)
                        backdropTheme == BackdropTheme.LIQUID_GLASS ->
                            androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.primary, 0.14f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val glassBackdrop = when {
                        panelAlpha >= 0.99f -> {
                            if (isAmoled) Color(0xFF000000) else MaterialTheme.colorScheme.surface
                        }
                        else -> baseTint.copy(alpha = panelAlpha)
                    }
                    val isTogether = state.splitGestureMode.isTogether
                    val isCombined = isTogether ||
                                     state.splitGestureMode == SplitGestureMode.ALWAYS_NOTIFICATIONS ||
                                     state.splitGestureMode == SplitGestureMode.ALWAYS_QUICK_SETTINGS
                    val wideShape = remember { RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp) }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth()
                            .wrapContentWidth(Alignment.CenterHorizontally)
                            .then(if (isWideScreen) Modifier.widthIn(max = if (twoPane) 1280.dp else 600.dp) else Modifier)
                            .fillMaxWidth()
                            .onSizeChanged { motion.travelPx = it.height.toFloat() }
                            .graphicsLayer {
                                val p = motion.progress
                                val profile = motion.profile
                                val shown = p.coerceIn(0f, 1f)
                                // Alpha is applied per draw op instead of through an offscreen
                                // buffer the size of the panel (only matters during the fade-in).
                                compositingStrategy = CompositingStrategy.ModulateAlpha
                                transformOrigin = TransformOrigin(0.5f, 0f)
                                if (profile.reducedMotion) {
                                    translationY = -(1f - shown) * size.height * 0.06f
                                    alpha = shown
                                } else {
                                    // Bottom edge of the panel sits under the finger (1:1).
                                    translationY = -(1f - shown) * size.height
                                    alpha = (shown / 0.08f).coerceIn(0f, 1f)
                                    val expressiveScale = if (profile.expressive) 1f - 0.035f * (1f - shown) else 1f
                                    scaleX = expressiveScale
                                    // Pulling past fully open stretches the panel slightly from the
                                    // top (rubber-banded in ShadePhysics), like Android's overscroll.
                                    scaleY = expressiveScale * (1f + (p - 1f).coerceAtLeast(0f) * 1.2f)
                                }
                                if (isWideScreen) {
                                    shape = wideShape
                                    clip = true
                                }
                            }
                            .background(glassBackdrop)
                            .draggable(
                                orientation = Orientation.Vertical,
                                enabled = !isEditingTiles,
                                state = rememberDraggableState { delta ->
                                    if (!motion.isDragging) {
                                        // Together mode: pulls on the open shade's header first
                                        // serve the two-step Quick Settings gesture.
                                        if (hasQsPages && motion.isSettledOpen && qsPullBy(delta, isQsExpanded)) {
                                            return@rememberDraggableState
                                        }
                                        motion.beginCloseDrag()
                                    }
                                    motion.dragBy(delta)
                                },
                                onDragStarted = { qsPull.reset() },
                                onDragStopped = { velocity ->
                                    if (motion.isDragging) {
                                        qsPull.reset()
                                        motion.endDrag(velocity)
                                    } else {
                                        qsPullRelease(velocity, isQsExpanded)
                                    }
                                },
                            ),
                    ) {
                        if (backdropTheme == BackdropTheme.LIQUID_GLASS) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.20f),
                                                Color.White.copy(alpha = 0.04f),
                                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f),
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                                Color.Transparent,
                                            ),
                                            start = Offset.Zero,
                                            end = Offset(1200f, 2200f),
                                        )
                                    ),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .displayCutoutPadding()
                                .statusBarsPadding()
                                .navigationBarsPadding(),
                        ) {
                        // Top Status Bar (Clock, Battery, Lock, Settings, Power, Edit)
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val onOpenEditAction: () -> Unit = {
                                isEditingTiles = !isEditingTiles
                                if (isEditingTiles) {
                                    viewModel.setQsExpanded(true)
                                    if (state.activePanel != ShadePanel.QUICK_SETTINGS) {
                                        viewModel.setActivePanel(ShadePanel.QUICK_SETTINGS)
                                    }
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(1)
                                    }
                                }
                            }

                            if (state.theme == ShadeTheme.Pixel) {
                                PixelHeader(
                                    statusBar = state.statusBar,
                                    isEditing = isEditingTiles,
                                    onOpenPowerMenu = { showPowerMenu = true },
                                    onOpenEdit = onOpenEditAction,
                                    onOpenDeviceSettings = { onDismiss() },
                                    // Cog = the phone's Settings (as in the system shade);
                                    // long-press = Luma Shade's own settings.
                                    onOpenSettings = {
                                        try {
                                            context.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                            onDismiss()
                                        } catch (_: Exception) {}
                                    },
                                    onOpenLumaSettings = {
                                        try {
                                            val intent = Intent(context, com.supershade.MainActivity::class.java).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                            onDismiss()
                                        } catch (_: Exception) {}
                                    },
                                    onLockScreen = { viewModel.lockScreen() },
                                )
                            } else {
                                StatusBarRow(
                                    statusBar = state.statusBar,
                                    isEditing = isEditingTiles,
                                    onOpenPowerMenu = { showPowerMenu = true },
                                    onOpenEdit = onOpenEditAction,
                                    onOpenDeviceSettings = {
                                        onDismiss()
                                    },
                                    // Cog = the phone's Settings (as in the system shade);
                                    // long-press = Luma Shade's own settings.
                                    onOpenSettings = {
                                        try {
                                            context.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                            onDismiss()
                                        } catch (_: Exception) {}
                                    },
                                    onOpenLumaSettings = {
                                        try {
                                            val intent = Intent(context, com.supershade.MainActivity::class.java).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                            onDismiss()
                                        } catch (_: Exception) {}
                                    },
                                    onLockScreen = { viewModel.lockScreen() },
                                )
                            }
                        }

                        // Active View Content
                        // TOGETHER mode: single unified vertical feed (One UI 8/9 style)
                        // Separate modes: fluid horizontal panel slide
                        if (isTogether && !twoPane) {
                            // ── TOGETHER MODE: QS tiles on top, notifications below, one scrollable feed ──
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .nestedScroll(nestedScrollConnection)
                                    .verticalScroll(togetherScroll, enabled = !isEditingTiles),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (state.theme is ShadeTheme.Glass) {
                                    // ── Glass: Control Center-style modules ──
                                    GlassControlCenter(
                                        tiles = state.tiles,
                                        media = state.media,
                                        brightness = state.brightness,
                                        onBrightnessChange = { viewModel.setBrightness(it) },
                                        onTileClick = handleTileClick,
                                        onTileLongClick = { viewModel.openTileDetail(it) },
                                        onPlayPause = { viewModel.mediaPlayPause() },
                                        onNext = { viewModel.mediaSkipNext() },
                                        onPrevious = { viewModel.mediaSkipPrevious() },
                                    )
                                } else if (state.theme == ShadeTheme.Pixel) {
                                    // ── Pixel Material Expressive Layout in Together Mode ──
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .draggable(
                                                orientation = Orientation.Vertical,
                                                enabled = !isEditingTiles,
                                                state = rememberDraggableState { delta ->
                                                    if (motion.isDragging) {
                                                        motion.dragBy(delta)
                                                    } else if (!qsPullBy(delta, isQsExpanded) && delta < 0f && !isQsExpanded) {
                                                        // Swipe up on collapsed tiles closes the shade.
                                                        motion.beginCloseDrag()
                                                        motion.dragBy(delta)
                                                    }
                                                },
                                                onDragStarted = { qsPull.reset() },
                                                onDragStopped = { velocity ->
                                                    if (motion.isDragging) {
                                                        qsPull.reset()
                                                        motion.endDrag(velocity)
                                                    } else {
                                                        qsPullRelease(velocity, isQsExpanded)
                                                    }
                                                },
                                            )
                                    ) {
                                        PixelQuickSettingsGrid(
                                            tiles = state.tiles,
                                            isExpanded = isQsExpanded,
                                            isEditing = isEditingTiles,
                                            onToggleEdit = { isEditingTiles = !isEditingTiles },
                                            onMoveTile = { from, to -> viewModel.moveTile(from, to) },
                                            onRemoveTile = { viewModel.removeTile(it) },
                                            onAddTile = { viewModel.addTile(it) },
                                            onResetTiles = { viewModel.resetTiles() },
                                            onTileClick = handleTileClick,
                                            onTileLongClick = { viewModel.openTileDetail(it) },
                                        )
                                    }

                                    PixelBrightnessSlider(
                                        brightness = state.brightness,
                                        onBrightnessChange = { viewModel.setBrightness(it) },
                                    )

                                    state.media?.let { media ->
 SwipeToDismissMedia(onDismiss = { viewModel.dismissMedia() }) {
                                        PixelMediaCard(
                                                media = media,
                                                onPlayPause = { viewModel.mediaPlayPause() },
                                                onSkipNext = { viewModel.mediaSkipNext() },
                                                onSkipPrevious = { viewModel.mediaSkipPrevious() },
                                                onSeek = { viewModel.mediaSeek(it) },
                                                mediaCollapsed = mediaCollapsed,
                                                onToggleCollapse = { mediaCollapsed = !mediaCollapsed },
                                            )
                                    }
}
                                } else {
                                    // ── One UI Layout in Together Mode ──
                                    // Compact QS row (always visible at top, draggable to expand/collapse with spring physics)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .draggable(
                                                orientation = Orientation.Vertical,
                                                enabled = !isEditingTiles,
                                                state = rememberDraggableState { delta ->
                                                    if (motion.isDragging) {
                                                        motion.dragBy(delta)
                                                    } else if (!qsPullBy(delta, isQsExpanded) && delta < 0f && !isQsExpanded) {
                                                        // Swipe up on collapsed tiles closes the shade.
                                                        motion.beginCloseDrag()
                                                        motion.dragBy(delta)
                                                    }
                                                },
                                                onDragStarted = { qsPull.reset() },
                                                onDragStopped = { velocity ->
                                                    if (motion.isDragging) {
                                                        qsPull.reset()
                                                        motion.endDrag(velocity)
                                                    } else {
                                                        qsPullRelease(velocity, isQsExpanded)
                                                    }
                                                },
                                            )
                                    ) {
                                        QsReveal(fraction = if (isEditingTiles) 1f else qsFrac, range = qsRange) {
                                        QuickSettingsGrid(
                                            tiles = state.tiles,
                                            theme = state.theme,
                                            isShizukuConnected = state.isShizukuConnected,
                                            isExpanded = isQsExpanded || qsFrac > 0f,
                                            tileShape = state.tileShape,
                                            tileSize = state.tileSize,
                                            tileColumns = state.tileColumns,
                                            showWideCards = isQsExpanded && state.showWideCards,
                                            isEditing = isEditingTiles,
                                            onToggleEdit = { isEditingTiles = !isEditingTiles },
                                            onMoveTile = { from, to -> viewModel.moveTile(from, to) },
                                            onRemoveTile = { viewModel.removeTile(it) },
                                            onAddTile = { viewModel.addTile(it) },
                                            onResetTiles = { viewModel.resetTiles() },
                                            onTileClick = handleTileClick,
                                            onTileLongClick = { viewModel.openTileDetail(it) },
                                            deviceControlMode = state.deviceControlMode,
                                            onRestoreDeviceControl = { viewModel.setDeviceControlMode(com.supershade.settings.DeviceControlMode.SHOW_WHEN_EXPANDED) },
                                        )
                                        }
                                    }

                                    // Tactile Sliders Island in Together mode:
                                    // Brightness slider is always accessible at top (matching One UI compact quick panel);
                                    // Volume slider expands smoothly when QS is expanded.
                                    Surface(
                                        shape = shapeScheme.container,
                                        color = if (state.theme == ShadeTheme.OneUI) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
                                        border = if (state.theme == ShadeTheme.OneUI) null else getCardBorder(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 2.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            BrightnessSlider(
                                                brightness = state.brightness,
                                                onBrightnessChange = { viewModel.setBrightness(it) },
                                                compact = state.theme == ShadeTheme.OneUI && !isQsExpanded,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            // Volume lives on the phone's volume keys, not in the shade.
                                        }
                                    }

                                    // Media card
                                    state.media?.let { media ->
 SwipeToDismissMedia(onDismiss = { viewModel.dismissMedia() }) {
                                        MediaCard(
                                                media = media,
                                                onPlayPause = { viewModel.mediaPlayPause() },
                                                onSkipNext = { viewModel.mediaSkipNext() },
                                                onSkipPrevious = { viewModel.mediaSkipPrevious() },
                                                onSeek = { viewModel.mediaSeek(it) },
                                                mediaCollapsed = mediaCollapsed,
                                                onToggleCollapse = { mediaCollapsed = !mediaCollapsed },
                                            )
                                    }
}
                                    AnimatedVisibility(
                                        visible = (state.theme == ShadeTheme.OneUI) && (isEditingTiles || (state.deviceControlMode == com.supershade.settings.DeviceControlMode.SHOW_ALWAYS) || (state.deviceControlMode == com.supershade.settings.DeviceControlMode.SHOW_WHEN_EXPANDED && isQsExpanded)),
                                        enter = expandVertically(spring(1f, 500f)) + fadeIn(tween(140)),
                                        exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
                                    ) {
                                        OneUIDeviceControlRow(
                                            tileShape = state.tileShape,
                                            mode = state.deviceControlMode,
                                            isExpanded = isQsExpanded,
                                            isEditing = isEditingTiles,
                                            onRemove = { viewModel.setDeviceControlMode(com.supershade.settings.DeviceControlMode.DONT_SHOW) },
                                            onChangeMode = { viewModel.setDeviceControlMode(it) },
                                            onDismissShade = onDismiss,
                                        )
                                    }

                                }

                                // One UI: pulling down again turns the panel into the full Quick
                                // Settings page — notifications fade away (and come back on the way up),
                                // as in Samsung's own shade.
                                val hideFeedForQs = state.theme == ShadeTheme.OneUI && isQsExpanded && qsFrac >= 0.999f
                                AnimatedVisibility(
                                    visible = !hideFeedForQs,
                                    enter = fadeIn(tween(220, delayMillis = 60)) + expandVertically(spring(1f, 500f), expandFrom = Alignment.Top),
                                    exit = fadeOut(tween(140)) + shrinkVertically(spring(1f, 600f), shrinkTowards = Alignment.Top),
                                ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.graphicsLayer {
                                        if (state.theme == ShadeTheme.OneUI) alpha = (1f - qsFrac * 1.6f).coerceIn(0f, 1f)
                                    },
                                ) {
                                // Category bar + notification feed (inline, not in a nested LazyColumn
                                // since we're inside verticalScroll — so we expand the list inline)
                                val showCategoriesTogether = state.showCategoryBar &&
                                    state.classificationMode != com.supershade.settings.ClassificationMode.UNIFIED &&
                                    state.allNotifications.isNotEmpty()
                                if (showCategoriesTogether) {
                                    val activeCategories = remember(state.classificationMode) {
                                        com.supershade.settings.categoriesForMode(state.classificationMode)
                                    }
                                    CategoryBar(
                                        categories = activeCategories,
                                        selected = state.selectedCategory,
                                        onSelect = { viewModel.selectCategory(it) },
                                        counts = categoryCounts,
                                        mode = state.classificationMode,
                                    )
                                }

                                // In TOGETHER mode we use a non-lazy feed to stay inside the outer scroll
                                AnimatedContent(
                                    targetState = state.selectedCategory,
                                    transitionSpec = {
                                        (fadeIn(animationSpec = tween(180)) + slideInHorizontally(
                                            animationSpec = spring(dampingRatio = 0.85f, stiffness = 450f),
                                            initialOffsetX = { fullWidth -> if (targetState.ordinal > initialState.ordinal) fullWidth / 4 else -fullWidth / 4 }
                                        )).togetherWith(
                                            fadeOut(animationSpec = tween(140)) + slideOutHorizontally(
                                                animationSpec = spring(dampingRatio = 0.85f, stiffness = 450f),
                                                targetOffsetX = { fullWidth -> if (targetState.ordinal > initialState.ordinal) -fullWidth / 4 else fullWidth / 4 }
                                            )
                                        )
                                    },
                                    label = "togetherCategoryTransition",
                                ) { _ ->
                                    androidx.compose.runtime.CompositionLocalProvider(LocalFeedAtTop provides togetherAtTop) {
                                    TogetherNotificationFeed(
                                        notifications = state.visibleNotifications,
                                        onDismiss = { viewModel.dismissNotification(it) },
                                        onClearAll = { viewModel.clearAllNotifications() },
                                        onNotificationClick = { notification ->
                                            viewModel.launchNotification(notification)
                                            onDismiss()
                                        },
                                        onSnooze = confirmedSnooze,
                                        onHideChannel = { pkg, ch -> viewModel.hideNotificationChannel(pkg, ch) },
                                        onOpenHistory = { viewModel.openHistorySheet() },
                                        pinnedKeys = state.pinnedKeys,
                                        onTogglePin = { viewModel.togglePinNotification(it) },
                                        compact = state.isNotificationCompact,
                                        onReply = { note, _ -> viewModel.recordReply(note) },
                                    )
                                    }
                                }
                                }
                                }
                                // With the notifications hidden, keep the last cards clear of the
                                // bottom handle and navigation bar.
                                if (hideFeedForQs) androidx.compose.foundation.layout.Spacer(Modifier.height(96.dp))
                            }
                        } else {

                        // Separate/Combined panels: fluid continuous horizontal page tracking (One UI 9 style)
                        val separatePage: @Composable (Int) -> Unit = { page ->
                                if (page == 0) {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        // Media playback card (if active)
                                    state.media?.let { media ->
 SwipeToDismissMedia(onDismiss = { viewModel.dismissMedia() }) {
                                        if (state.theme == ShadeTheme.Pixel) {
                                            PixelMediaCard(
                                                media = media,
                                                onPlayPause = { viewModel.mediaPlayPause() },
                                                onSkipNext = { viewModel.mediaSkipNext() },
                                                onSkipPrevious = { viewModel.mediaSkipPrevious() },
                                                onSeek = { viewModel.mediaSeek(it) },
                                                mediaCollapsed = mediaCollapsed,
                                                onToggleCollapse = { mediaCollapsed = !mediaCollapsed },
                                            )
                                        } else {
                                            MediaCard(
                                                media = media,
                                                onPlayPause = { viewModel.mediaPlayPause() },
                                                onSkipNext = { viewModel.mediaSkipNext() },
                                                onSkipPrevious = { viewModel.mediaSkipPrevious() },
                                                onSeek = { viewModel.mediaSeek(it) },
                                                mediaCollapsed = mediaCollapsed,
                                                onToggleCollapse = { mediaCollapsed = !mediaCollapsed },
                                            )
                                        }
                                    }
}

                                    // Notification category bar
                                    val showCategoriesSplit = state.showCategoryBar &&
                                        state.classificationMode != com.supershade.settings.ClassificationMode.UNIFIED &&
                                        state.allNotifications.isNotEmpty()
                                    if (showCategoriesSplit) {
                                        val activeCategories = remember(state.classificationMode) {
                                            com.supershade.settings.categoriesForMode(state.classificationMode)
                                        }
                                        CategoryBar(
                                            categories = activeCategories,
                                            selected = state.selectedCategory,
                                            onSelect = { viewModel.selectCategory(it) },
                                            counts = categoryCounts,
                                            mode = state.classificationMode,
                                        )
                                    }

                                    // Notification feed with full remaining space and responsive nested-scroll coordination
                                    AnimatedContent(
                                        targetState = state.selectedCategory,
                                        transitionSpec = {
                                            (fadeIn(animationSpec = tween(180)) + slideInHorizontally(
                                                animationSpec = spring(dampingRatio = 0.85f, stiffness = 450f),
                                                initialOffsetX = { fullWidth -> if (targetState.ordinal > initialState.ordinal) fullWidth / 4 else -fullWidth / 4 }
                                            )).togetherWith(
                                                fadeOut(animationSpec = tween(140)) + slideOutHorizontally(
                                                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 450f),
                                                    targetOffsetX = { fullWidth -> if (targetState.ordinal > initialState.ordinal) -fullWidth / 4 else fullWidth / 4 }
                                                )
                                            )
                                        },
                                        label = "separateCategoryTransition",
                                        modifier = Modifier
                                            .weight(1f)
                                            .nestedScroll(nestedScrollConnection),
                                    ) { _ ->
                                        NotificationFeed(
                                            notifications = state.visibleNotifications,
                                            onDismiss = { viewModel.dismissNotification(it) },
                                            onClearAll = { viewModel.clearAllNotifications() },
                                            onNotificationClick = { notification ->
                                                viewModel.launchNotification(notification)
                                                onDismiss()
                                            },
                                            onSnooze = confirmedSnooze,
                                            onHideChannel = { pkg, ch -> viewModel.hideNotificationChannel(pkg, ch) },
                                            onOpenHistory = { viewModel.openHistorySheet() },
                                            pinnedKeys = state.pinnedKeys,
                                            onTogglePin = { viewModel.togglePinNotification(it) },
                                            compact = state.isNotificationCompact,
                                            onReply = { note, _ -> viewModel.recordReply(note) },
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                            } else {
                                // QUICK SETTINGS PANEL (Full Control Center)
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .nestedScroll(nestedScrollConnection)
                                        .verticalScroll(qsPageScroll),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (state.theme is ShadeTheme.Glass && !isEditingTiles) {
                                        // Glass in Separate mode: the same Control Center modules.
                                        GlassControlCenter(
                                            tiles = state.tiles,
                                            media = state.media,
                                            brightness = state.brightness,
                                            onBrightnessChange = { viewModel.setBrightness(it) },
                                            onTileClick = handleTileClick,
                                            onTileLongClick = { viewModel.openTileDetail(it) },
                                            onPlayPause = { viewModel.mediaPlayPause() },
                                            onNext = { viewModel.mediaSkipNext() },
                                            onPrevious = { viewModel.mediaSkipPrevious() },
                                        )
                                        androidx.compose.foundation.layout.Spacer(Modifier.height(96.dp))
                                    } else if (state.theme == ShadeTheme.Pixel) {
                                        PixelQuickSettingsGrid(
                                            tiles = state.tiles,
                                            isExpanded = true,
                                            isEditing = isEditingTiles,
                                            onToggleEdit = { isEditingTiles = !isEditingTiles },
                                            onMoveTile = { from, to -> viewModel.moveTile(from, to) },
                                            onRemoveTile = { viewModel.removeTile(it) },
                                            onAddTile = { viewModel.addTile(it) },
                                            onResetTiles = { viewModel.resetTiles() },
                                            onTileClick = handleTileClick,
                                            onTileLongClick = { viewModel.openTileDetail(it) },
                                        )

                                        PixelBrightnessSlider(
                                            brightness = state.brightness,
                                            onBrightnessChange = { viewModel.setBrightness(it) },
                                        )

                                        state.media?.let { media ->
 SwipeToDismissMedia(onDismiss = { viewModel.dismissMedia() }) {
                                            PixelMediaCard(
                                                media = media,
                                                onPlayPause = { viewModel.mediaPlayPause() },
                                                onSkipNext = { viewModel.mediaSkipNext() },
                                                onSkipPrevious = { viewModel.mediaSkipPrevious() },
                                                onSeek = { viewModel.mediaSeek(it) },
                                                mediaCollapsed = mediaCollapsed,
                                                onToggleCollapse = { mediaCollapsed = !mediaCollapsed },
                                            )
                                        }
}
                                    } else {
                                        QuickSettingsGrid(
                                            tiles = state.tiles,
                                            theme = state.theme,
                                            isShizukuConnected = state.isShizukuConnected,
                                            isExpanded = true,
                                            tileShape = state.tileShape,
                                            tileSize = state.tileSize,
                                            tileColumns = state.tileColumns,
                                            showWideCards = state.showWideCards,
                                            isEditing = isEditingTiles,
                                            onToggleEdit = { isEditingTiles = !isEditingTiles },
                                            onMoveTile = { from, to -> viewModel.moveTile(from, to) },
                                            onRemoveTile = { viewModel.removeTile(it) },
                                            onAddTile = { viewModel.addTile(it) },
                                            onResetTiles = { viewModel.resetTiles() },
                                            onTileClick = handleTileClick,
                                            onTileLongClick = { viewModel.openTileDetail(it) },
                                            deviceControlMode = state.deviceControlMode,
                                            onRestoreDeviceControl = { viewModel.setDeviceControlMode(com.supershade.settings.DeviceControlMode.SHOW_WHEN_EXPANDED) },
                                        )

                                        if (state.theme == ShadeTheme.OneUI) {
                                            OneUIDeviceControlRow(
                                                tileShape = state.tileShape,
                                                mode = state.deviceControlMode,
                                                isExpanded = true,
                                                isEditing = isEditingTiles,
                                                onRemove = { viewModel.setDeviceControlMode(com.supershade.settings.DeviceControlMode.DONT_SHOW) },
                                                onChangeMode = { viewModel.setDeviceControlMode(it) },
                                                onDismissShade = onDismiss,
                                            )
                                        }

                                        // Full tactile sliders island (Brightness & Volume)
                                        Surface(
                                            shape = shapeScheme.container,
                                            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
                                            border = getCardBorder(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 3.dp),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                BrightnessSlider(
                                                    brightness = state.brightness,
                                                    onBrightnessChange = { viewModel.setBrightness(it) },
                                                    compact = false,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }

                                        // Media playback card (if active)
                                        state.media?.let { media ->
 SwipeToDismissMedia(onDismiss = { viewModel.dismissMedia() }) {
                                            MediaCard(
                                                media = media,
                                                onPlayPause = { viewModel.mediaPlayPause() },
                                                onSkipNext = { viewModel.mediaSkipNext() },
                                                onSkipPrevious = { viewModel.mediaSkipPrevious() },
                                                onSeek = { viewModel.mediaSeek(it) },
                                                mediaCollapsed = mediaCollapsed,
                                                onToggleCollapse = { mediaCollapsed = !mediaCollapsed },
                                            )
                                        }
}
                                    }
                                }
                            }
                        }
                        if (twoPane) {
                            // Wide screen: both pages at once, notifications left, Quick Settings right.
                            Row(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(Modifier.weight(1f).fillMaxHeight()) { separatePage(0) }
                                Box(Modifier.weight(1f).fillMaxHeight()) { separatePage(1) }
                            }
                        } else {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            userScrollEnabled = !isEditingTiles,
                            beyondViewportPageCount = 1,
                        ) { page ->
                            val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            val clampedOffset = pageOffset.coerceIn(-1f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        alpha = 1f - kotlin.math.abs(clampedOffset) * 0.20f
                                        scaleX = 1f - kotlin.math.abs(clampedOffset) * 0.025f
                                        scaleY = 1f - kotlin.math.abs(clampedOffset) * 0.025f
                                    }
                            ) {
                                separatePage(page)
                            }
                    }
                        }
                } // end else isTogether

                        // Bottom Panel Switcher Pill (accessibility and quick-switching dock)
                        if (state.showPanelSwitcherPill && !twoPane) {
                            if (!isCombined) {
                                // Separate (Split) mode: Horizontal segmented pill dock
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.50f),
                                        border = getCardBorder(),
                                    ) {
                                        Row(modifier = Modifier.padding(3.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (state.activePanel == ShadePanel.NOTIFICATIONS) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable {
                                                        haptics.lightTap()
                                                        viewModel.setActivePanel(ShadePanel.NOTIFICATIONS)
                                                    },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = "Notifications",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = if (state.activePanel == ShadePanel.NOTIFICATIONS) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                    if (state.allNotifications.isNotEmpty()) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = if (state.activePanel == ShadePanel.NOTIFICATIONS) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                                                            modifier = Modifier.size(18.dp),
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Text(
                                                                    text = "${state.allNotifications.size}",
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                                    color = if (state.activePanel == ShadePanel.NOTIFICATIONS) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (state.activePanel == ShadePanel.QUICK_SETTINGS) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable {
                                                        haptics.lightTap()
                                                        viewModel.setActivePanel(ShadePanel.QUICK_SETTINGS)
                                                    },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = "Quick Settings",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = if (state.activePanel == ShadePanel.QUICK_SETTINGS) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Combined (Together) mode: Vertical compact pill button
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.50f),
                                        border = getCardBorder(),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                haptics.lightTap()
                                                if (state.activePanel == ShadePanel.NOTIFICATIONS) {
                                                    viewModel.setActivePanel(ShadePanel.QUICK_SETTINGS)
                                                } else {
                                                    viewModel.setActivePanel(ShadePanel.NOTIFICATIONS)
                                                }
                                            },
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (state.activePanel == ShadePanel.NOTIFICATIONS)
                                                    Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = if (state.activePanel == ShadePanel.NOTIFICATIONS)
                                                    "Quick Settings" else "Notifications",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom drag-handle: dragging anywhere on the panel moves it; the
                        // handle stretches with the pull and a tap closes the shade.
                        val handleColor = MaterialTheme.colorScheme.onSurfaceVariant
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clickable {
                                    haptics.sheetDetent()
                                    motion.dismiss(DismissReason.SWIPE)
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(5.dp)
                                    .graphicsLayer {
                                        val pull = (1f - motion.progress).coerceIn(0f, 1f)
                                        scaleX = 1f + 2.2f * pull
                                        alpha = (0.40f + 1.4f * pull).coerceIn(0.40f, 0.85f)
                                    }
                                    .clip(CircleShape)
                                    .background(handleColor),
                            )
                        }
                    }

                    snoozeNotice?.let { notice ->
                        androidx.compose.material3.Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 96.dp),
                        ) {
                            androidx.compose.material3.Text(notice, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
                        }
                    }

                    // Floating Notification Undo Pill
                    NotificationUndoBar(
                        lastDismissed = state.lastDismissedNotification,
                        onUndo = { viewModel.undoDismissNotification() },
                        onClearUndo = { viewModel.clearUndoNotification() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 36.dp),
                    )
                }
            }
            }

            // In-shade Tile Detail Sheet (Flashlight multi-level control, Wi-Fi details, Bluetooth devices)
            AnimatedVisibility(
                visible = state.activeTileDetail != null,
                enter = slideInVertically(spring(dampingRatio = 0.82f, stiffness = 420f)) { it } + fadeIn(tween(160)),
                exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(140)),
            ) {
                state.activeTileDetail?.let { detail ->
                    // Anything the panel opens (Wi-Fi settings, etc.) closes the shade behind it.
                    val base = androidx.compose.ui.platform.LocalContext.current
                    val launching = remember(base) {
                        object : android.content.ContextWrapper(base) {
                            override fun startActivity(intent: android.content.Intent) {
                                super.startActivity(intent)
                                motion.dismiss(DismissReason.LAUNCH)
                            }
                        }
                    }
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalContext provides launching,
                    ) {
                        QuickTileDetailSheet(
                            detailState = detail,
                            onDismiss = { viewModel.closeTileDetail() },
                            onSetTorchStrength = { viewModel.setTorchStrength(it) },
                            onToggleTorch = { viewModel.toggleTorchInDetail() },
                            onSetRingerMode = { viewModel.setRingerModeInDetail(it) },
                            onSetStreamVolume = { stream, vol -> viewModel.setStreamVolumeInDetail(stream, vol) },
                            onToggleDnd = { viewModel.toggleDndInDetail() },
                            onSetDndDuration = { viewModel.setDndDuration(it) },
                            onToggleHotspot = { viewModel.toggleHotspotInDetail() },
                            onToggleExtraDim = { viewModel.toggleExtraDimInDetail() },
                            onSetExtraDimLevel = { viewModel.setExtraDimLevel(it) },
                        )
                    }
                }
            }

            // Quick Power Menu Dialog (Overlaid on top of shade panel)
            AnimatedVisibility(
                visible = showPowerMenu,
                enter = fadeIn(tween(160)) + scaleIn(spring(dampingRatio = 0.82f, stiffness = 420f), initialScale = 0.92f),
                exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.92f),
            ) {
                PowerMenuDialog(
                    onDismiss = { showPowerMenu = false },
                    onLockScreen = {
                        showPowerMenu = false
                        viewModel.lockScreen()
                        onDismiss()
                    },
                    onRestart = {
                        showPowerMenu = false
                        viewModel.restartDevice()
                        onDismiss()
                    },
                    onPowerOff = {
                        showPowerMenu = false
                        viewModel.powerOffDevice()
                        onDismiss()
                    },
                    onSystemPowerDialog = {
                        showPowerMenu = false
                        viewModel.openSystemPowerDialog()
                        onDismiss()
                    },
                    onRestartSystemUI = {
                        showPowerMenu = false
                        viewModel.restartSystemUI()
                        onDismiss()
                    },
                    onRebootRecovery = {
                        showPowerMenu = false
                        viewModel.rebootRecovery()
                        onDismiss()
                    },
                    onRebootBootloader = {
                        showPowerMenu = false
                        viewModel.rebootBootloader()
                        onDismiss()
                    },
                    isShizukuActive = state.isShizukuConnected,
                )
            }

            // In-shade Notification History Sheet (Dismissed notifications log)
            NotificationHistorySheet(
                isOpen = state.isHistorySheetOpen,
                history = state.dismissedHistory,
                onDismiss = { viewModel.closeHistorySheet() },
                onClearHistory = { viewModel.clearDismissedHistory() },
                snoozedRecords = state.snoozedRecords,
                onUnsnooze = { viewModel.unsnoozeNotification(it) },
            )
        }
    }
}


/** State of a Quick Settings pull in progress. */
private class QsPullTracker {
    var acc = 0f
    var dragging = false
    fun reset() { acc = 0f; dragging = false }
}

/** Height difference between the quick panel and full Quick Settings, measured in layout. */
private class QsRange {
    var collapsedPx = 0
    var expandedPx = 0
    fun px(min: Float): Float = (expandedPx - collapsedPx).toFloat().coerceAtLeast(min)
}

/**
 * Shows [content] at a height between the quick panel's and its own full height, by
 * [fraction] — the full page is revealed as the finger pulls down.
 */
@Composable
private fun QsReveal(fraction: Float, range: QsRange, content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(
        content = content,
        modifier = Modifier.clipToBounds(),
    ) { measurables, constraints ->
        val p = measurables.first().measure(constraints.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
        if (fraction <= 0f) range.collapsedPx = p.height
        if (fraction >= 1f || range.expandedPx < p.height) range.expandedPx = p.height
        val collapsed = if (range.collapsedPx in 1 until p.height) range.collapsedPx else p.height
        val h = (collapsed + (p.height - collapsed) * fraction).toInt().coerceIn(0, p.height)
        layout(p.width, h) { p.place(0, 0) }
    }
}
