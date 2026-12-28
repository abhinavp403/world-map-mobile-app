package dev.abhinav.worldmap.ui.app

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.abhinav.worldmap.R
import dev.abhinav.worldmap.data.ThemeMode
import dev.abhinav.worldmap.ui.countries.CountriesScreen
import dev.abhinav.worldmap.ui.map.MapScreen
import dev.abhinav.worldmap.ui.map.MapViewModel
import dev.abhinav.worldmap.ui.quiz.QuizScreen
import dev.abhinav.worldmap.ui.theme.worldColors
import kotlinx.coroutines.flow.Flow
import org.koin.androidx.compose.koinViewModel

private enum class Tab(val label: String, @param:DrawableRes val icon: Int) {
    MAP("Map", R.drawable.ic_map),
    COUNTRIES("Countries", R.drawable.ic_list),
    QUIZ("Quiz", R.drawable.ic_quiz),
}

private val railMinWidth = 600.dp

@Composable
fun WorldMapScaffold(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    speechUnavailable: Flow<Unit>,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.MAP) }
    val mapViewModel = koinViewModel<MapViewModel>()
    val snackbar = remember { SnackbarHostState() }
    val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    val useRail = windowWidth >= railMinWidth
    val themeButton = @Composable { ThemeButton(themeMode, onThemeModeChange) }

    LaunchedEffect(speechUnavailable) {
        speechUnavailable.collect {
            snackbar.showSnackbar("Can't speak: no English voice is installed on this device.")
        }
    }
    BackHandler(enabled = tab != Tab.MAP) { tab = Tab.MAP }

    Row(Modifier.fillMaxSize()) {
        if (useRail) AppRail(tab, onSelect = { tab = it }, header = themeButton)
        val systemInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        Scaffold(
            modifier = Modifier
                .weight(1f)
                .then(if (useRail) Modifier.consumeWindowInsets(systemInsets.only(WindowInsetsSides.Start)) else Modifier),
            topBar = { if (!useRail && tab != Tab.MAP) AppTopBar(tab.label, themeButton) },
            bottomBar = { if (!useRail) AppBottomBar(tab, onSelect = { tab = it }) },
            snackbarHost = { SnackbarHost(snackbar) },
            contentWindowInsets = if (useRail) systemInsets.only(WindowInsetsSides.Vertical + WindowInsetsSides.End) else systemInsets,
        ) { padding ->
            // The map runs under the status bar; everything else stays clear of it.
            val contentPadding = when {
                tab != Tab.MAP -> padding
                useRail -> PaddingValues()
                else -> PaddingValues(bottom = padding.calculateBottomPadding())
            }
            Box(
                Modifier
                    .padding(contentPadding)
                    .consumeWindowInsets(contentPadding)
                    .fillMaxSize()
            ) {
                // Keyed by name: an enum's hash differs in every process, which would lose the state.
                rememberSaveableStateHolder().SaveableStateProvider(tab.name) {
                    when (tab) {
                        Tab.MAP -> MapScreen(
                            viewModel = mapViewModel,
                            onOpenProgress = { tab = Tab.COUNTRIES },
                            actions = { if (!useRail) themeButton() },
                        )
                        Tab.COUNTRIES -> CountriesScreen(
                            onShowOnMap = { country ->
                                mapViewModel.onShow(country.id)
                                tab = Tab.MAP
                            },
                        )
                        Tab.QUIZ -> QuizScreen()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(title: String, actions: @Composable () -> Unit) {
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.worldColors.background),
    )
}

@Composable
private fun AppBottomBar(selected: Tab, onSelect: (Tab) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.worldColors.card) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(tab.label) },
            )
        }
    }
}

@Composable
private fun AppRail(selected: Tab, onSelect: (Tab) -> Unit, header: @Composable () -> Unit) {
    NavigationRail(
        containerColor = MaterialTheme.worldColors.card,
        header = { header() },
    ) {
        Tab.entries.forEach { tab ->
            NavigationRailItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(tab.label) },
            )
        }
    }
}

@Composable
private fun ThemeButton(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(painterResource(R.drawable.ic_theme), contentDescription = "Theme")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            ThemeMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = {
                        Text(
                            when (mode) {
                                ThemeMode.SYSTEM -> "Follow system"
                                ThemeMode.LIGHT -> "Light"
                                ThemeMode.DARK -> "Dark"
                            }
                        )
                    },
                    leadingIcon = { RadioButton(selected = mode == selected, onClick = null) },
                    onClick = {
                        onSelect(mode)
                        open = false
                    },
                    modifier = Modifier.semantics {
                        role = Role.RadioButton
                        this.selected = mode == selected
                    },
                )
            }
        }
    }
}
