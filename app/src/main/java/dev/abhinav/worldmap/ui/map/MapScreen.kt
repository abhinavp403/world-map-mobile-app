package dev.abhinav.worldmap.ui.map

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.abhinav.worldmap.R
import dev.abhinav.worldmap.domain.Country
import dev.abhinav.worldmap.domain.LearningProgress
import dev.abhinav.worldmap.domain.MapCamera
import dev.abhinav.worldmap.domain.MapHit
import dev.abhinav.worldmap.domain.MapViewport
import dev.abhinav.worldmap.domain.WorldMap
import dev.abhinav.worldmap.ui.common.ChunkyButton
import dev.abhinav.worldmap.ui.common.EmojiPicture
import dev.abhinav.worldmap.ui.common.SEARCH_HINT
import dev.abhinav.worldmap.ui.theme.worldColors

private const val MAP_DESCRIPTION =
    "World map. Double-tap a country to see its capital. The Countries tab lists the same information."
private val sidePanelMinWidth = 600.dp
private val sidePanelWidth = 400.dp
private val searchAreaHeight = 140.dp

/** [onOpenProgress] opens the list of what has been learned; [actions] go in the search bar. */
@Composable
fun MapScreen(viewModel: MapViewModel, onOpenProgress: () -> Unit, actions: @Composable () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var searching by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = state.selected != null) { viewModel.onSelect(null) }

    Box(Modifier.fillMaxSize().background(MaterialTheme.worldColors.map.ocean)) {
        state.map?.let { map ->
            MapContent(
                map = map,
                state = state,
                viewModel = viewModel,
                onSearch = { searching = true },
                onOpenProgress = onOpenProgress,
                actions = actions,
            )
        }
        if (searching) {
            MapSearch(
                countries = state.countries,
                onPick = {
                    searching = false
                    viewModel.onShow(it.id)
                },
                onClose = { searching = false },
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
            )
        }
    }
}

@Composable
private fun MapContent(
    map: WorldMap,
    state: MapUiState,
    viewModel: MapViewModel,
    onSearch: () -> Unit,
    onOpenProgress: () -> Unit,
    actions: @Composable () -> Unit,
) {
    val cameraState = rememberMapCameraState()
    val density = LocalDensity.current
    var sheetHeight by remember { mutableIntStateOf(with(density) { 300.dp.roundToPx() }) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sidePanel = maxWidth >= sidePanelMinWidth
        val coveredBelow = if (state.selected != null && !sidePanel) sheetHeight.toFloat() else 0f
        val viewport = MapViewport(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), coveredBelow)

        fun flyTo(countryId: Int) {
            val shape = map.shapes.find { it.countryId == countryId } ?: return
            val topInset = with(density) { searchAreaHeight.toPx() }
            val leftInset = with(density) { if (sidePanel) sidePanelWidth.toPx() else 0f }
            cameraState.flyTo(viewport.framing(shape.frame, topInset, leftInset))
        }

        LaunchedEffect(viewport) { cameraState.settle(viewport) }
        LaunchedEffect(state.flyToId) {
            state.flyToId?.let {
                flyTo(it)
                viewModel.onFlownTo()
            }
        }
        // Rotating or resizing can push the open country off screen or under its card.
        val windowSize = "${constraints.maxWidth}x${constraints.maxHeight}"
        var shownAtSize by rememberSaveable { mutableStateOf(windowSize) }
        LaunchedEffect(windowSize) {
            if (shownAtSize != windowSize) state.selectedId?.let(::flyTo)
            shownAtSize = windowSize
        }

        MapCanvas(
            map = map,
            countries = state.countriesById,
            learnedIds = state.learnedIds,
            selectedId = state.selectedId,
            viewport = viewport,
            cameraState = cameraState,
            colors = MaterialTheme.worldColors.map,
            onHit = { hit, at ->
                when (hit) {
                    is MapHit.CountryHit -> {
                        viewModel.onSelect(hit.countryId)
                        val visibleBottom = constraints.maxHeight - sheetHeight - with(density) { 48.dp.toPx() }
                        val open = viewport.copy(bottomInset = sheetHeight.toFloat())
                        if (!sidePanel && at.y > visibleBottom) {
                            cameraState.flyTo(open.pan(cameraState.camera, 0f, visibleBottom - at.y), 400)
                        }
                    }
                    MapHit.Ocean -> viewModel.onSelect(null)
                    MapHit.Untappable -> Unit
                }
            },
            modifier = Modifier.fillMaxSize().semantics {
                contentDescription = MAP_DESCRIPTION
                val middle = Offset(viewport.width / 2, viewport.height / 2)
                customActions = listOf(
                    CustomAccessibilityAction("Zoom in") { cameraState.zoomBy(viewport, 2f, middle); true },
                    CustomAccessibilityAction("Zoom out") { cameraState.zoomBy(viewport, 0.5f, middle); true },
                )
            },
        )

        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .widthIn(max = if (sidePanel) sidePanelWidth else sidePanelMinWidth),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SearchPill(onSearch, actions)
            ProgressChip(state.progress, compact = state.selected != null, onOpenProgress)
        }

        MapButtons(
            cameraState = cameraState,
            onZoomOut = { cameraState.flyTo(viewport.zoomTo(cameraState.camera, MapCamera.MIN_ZOOM)) },
            showDiscover = state.selected == null,
            onDiscover = viewModel::onDiscover,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .then(if (sidePanel) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier)
                .padding(16.dp)
                .padding(bottom = with(density) { coveredBelow.toDp() }),
        )

        // Holds on to the last country while the sheet slides away.
        var shown by remember { mutableStateOf<Country?>(null) }
        state.selected?.let { shown = it }
        AnimatedVisibility(
            visible = state.selected != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .then(
                    if (sidePanel) Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp).widthIn(max = sidePanelWidth)
                    else Modifier
                ),
        ) {
            shown?.let { country ->
                CountrySheet(
                    country = country,
                    learned = country.id in state.learnedIds,
                    onMap = state.isSelectedOnMap || state.selected == null,
                    shape = if (sidePanel) RoundedCornerShape(28.dp) else RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    onToggleLearned = { viewModel.onToggleLearned(country.iso2) },
                    onNext = viewModel::onDiscover,
                    onClose = { viewModel.onSelect(null) },
                    modifier = Modifier.fillMaxWidth().onSizeChanged { sheetHeight = it.height },
                )
            }
        }
    }
}

@Composable
private fun SearchPill(onClick: () -> Unit, actions: @Composable () -> Unit) {
    val colors = MaterialTheme.worldColors
    Surface(onClick = onClick, shape = CircleShape, color = colors.card, shadowElevation = 6.dp) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(start = 18.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = colors.primary.main)
            Text(
                SEARCH_HINT,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            actions()
        }
    }
}

@Composable
private fun ProgressChip(progress: LearningProgress, compact: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.worldColors
    Surface(onClick = onClick, shape = RoundedCornerShape(24.dp), color = colors.card, shadowElevation = 6.dp) {
        Row(
            Modifier.heightIn(min = 48.dp).padding(start = 8.dp, end = 18.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.size(40.dp),
                    color = colors.success.main,
                    trackColor = colors.success.soft,
                    strokeWidth = 4.dp,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                )
                EmojiPicture(progress.rank.emoji, size = 18.dp)
            }
            Column {
                Text(
                    "${progress.rank.title} · ${progress.learned}/${progress.total}",
                    style = MaterialTheme.typography.titleSmall,
                )
                if (!compact) {
                    Text(progress.encouragement, style = MaterialTheme.typography.labelMedium, color = colors.text2)
                }
            }
        }
    }
}

@Composable
private fun MapButtons(
    cameraState: MapCameraState,
    onZoomOut: () -> Unit,
    showDiscover: Boolean,
    onDiscover: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.worldColors
    val zoomedIn by remember(cameraState) { derivedStateOf { cameraState.camera.zoom > 1.2f } }
    Column(modifier, horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AnimatedVisibility(zoomedIn, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
            SmallFloatingActionButton(
                onClick = onZoomOut,
                shape = CircleShape,
                containerColor = colors.card,
                contentColor = colors.primary.main,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(painterResource(R.drawable.ic_globe), contentDescription = "Zoom all the way out")
            }
        }
        if (showDiscover) {
            ChunkyButton("Discover", colors.primary, onDiscover, icon = R.drawable.ic_discover)
        }
    }
}
