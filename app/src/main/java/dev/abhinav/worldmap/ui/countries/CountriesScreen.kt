package dev.abhinav.worldmap.ui.countries

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.abhinav.worldmap.R
import dev.abhinav.worldmap.domain.Continent
import dev.abhinav.worldmap.domain.Country
import dev.abhinav.worldmap.domain.LearningProgress
import dev.abhinav.worldmap.ui.common.EmojiPicture
import dev.abhinav.worldmap.ui.common.ProgressBar
import dev.abhinav.worldmap.ui.common.SearchField
import dev.abhinav.worldmap.ui.common.SpeakButton
import dev.abhinav.worldmap.ui.theme.emoji
import dev.abhinav.worldmap.ui.theme.worldColors
import org.koin.androidx.compose.koinViewModel

private val maxContentWidth = 720.dp

@Composable
fun CountriesScreen(onShowOnMap: (Country) -> Unit, viewModel: CountriesViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.worldColors.background).imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (state.countries == null) return@Box
        CountryList(
            state = state,
            onQueryChange = viewModel::onQueryChange,
            onExpandAll = viewModel::onExpandAll,
            onCollapseAll = viewModel::onCollapseAll,
            onToggleContinent = viewModel::onToggleContinent,
            onToggleLearned = viewModel::onToggleLearned,
            onShowOnMap = onShowOnMap,
        )
    }
}

@Composable
private fun CountryList(
    state: CountriesUiState,
    onQueryChange: (String) -> Unit,
    onExpandAll: () -> Unit,
    onCollapseAll: () -> Unit,
    onToggleContinent: (Continent) -> Unit,
    onToggleLearned: (String) -> Unit,
    onShowOnMap: (Country) -> Unit,
) {
    val colors = MaterialTheme.worldColors
    Column(Modifier.widthIn(max = maxContentWidth).fillMaxSize()) {
        SearchField(state.query, onQueryChange, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            if (state.query.isBlank()) {
                item(key = "progress") {
                    ProgressCard(state.progress, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }
            item(key = "actions") {
                ListActions(state.matchCount, onExpandAll, onCollapseAll)
            }
            if (state.sections.isEmpty()) {
                item(key = "empty") {
                    Text(
                        "No countries match your search.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.text2,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
                    )
                }
            }
            state.sections.forEach { section ->
                stickyHeader(key = section.continent.name, contentType = "header") {
                    ContinentHeader(section, onToggle = { onToggleContinent(section.continent) })
                }
                if (section.expanded) {
                    items(section.countries, key = { it.iso2 }, contentType = { "country" }) { country ->
                        CountryRow(
                            country = country,
                            learned = country.iso2 in state.learned,
                            onToggleLearned = { onToggleLearned(country.iso2) },
                            onShowOnMap = { onShowOnMap(country) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressCard(progress: LearningProgress, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.worldColors
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.sun.soft, MaterialTheme.shapes.large)
            .border(2.dp, colors.sun.main, MaterialTheme.shapes.large)
            .padding(18.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        EmojiPicture(progress.rank.emoji, size = 52.dp)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(progress.rank.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                "${progress.learned} of ${progress.total} countries learned",
                style = MaterialTheme.typography.titleSmall,
            )
            ProgressBar(progress.fraction, colors.success.main, colors.card)
            Text(progress.encouragement, style = MaterialTheme.typography.bodyMedium, color = colors.text2)
        }
    }
}

@Composable
private fun ListActions(matchCount: Int, onExpandAll: () -> Unit, onCollapseAll: () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (matchCount == 1) "1 country" else "$matchCount countries",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.worldColors.text2,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Row {
            TextButton(onClick = onExpandAll) { Text("Expand all") }
            TextButton(onClick = onCollapseAll) { Text("Collapse all") }
        }
    }
}

@Composable
private fun ContinentHeader(section: ContinentSection, onToggle: () -> Unit) {
    val colors = MaterialTheme.worldColors
    val tone = colors.of(section.continent)
    val arrowAngle by animateFloatAsState(if (section.expanded) 180f else 0f, label = "arrow")
    // The backing hides rows that scroll underneath while the header is stuck to the top.
    Box(Modifier.background(colors.background).padding(horizontal = 16.dp, vertical = 5.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(tone.soft)
                .clickable(
                    onClickLabel = if (section.expanded) "Collapse" else "Expand",
                    role = Role.Button,
                    onClick = onToggle,
                )
                .semantics {
                    heading()
                    stateDescription = if (section.expanded) "Expanded" else "Collapsed"
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(44.dp).background(tone.main, MaterialTheme.shapes.medium),
                    contentAlignment = Alignment.Center,
                ) { EmojiPicture(section.continent.emoji, size = 24.dp) }
                Column(Modifier.weight(1f)) {
                    Text(section.continent.label, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${section.learned}/${section.total} learned",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text2,
                        modifier = Modifier.semantics {
                            contentDescription = "${section.learned} of ${section.total} learned"
                        },
                    )
                }
                Icon(
                    painterResource(R.drawable.ic_chevron_down),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp).rotate(arrowAngle),
                )
            }
            ProgressBar(section.learned / section.total.toFloat(), tone.main, colors.card)
        }
    }
}

@Composable
private fun CountryRow(
    country: Country,
    learned: Boolean,
    onToggleLearned: () -> Unit,
    onShowOnMap: () -> Unit,
) {
    val colors = MaterialTheme.worldColors
    Row(
        Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.card)
            .clickable(onClickLabel = "Show on the map", onClick = onShowOnMap)
            .padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        EmojiPicture(country.flag, size = 36.dp)
        Column(Modifier.weight(1f)) {
            SpokenLine(country.name, "${country.iso2}-name", MaterialTheme.typography.titleMedium, colors.text1)
            SpokenLine(country.capital, "${country.iso2}-capital", MaterialTheme.typography.bodyLarge, colors.text2)
        }
        LearnedCheck(country.name, learned, onToggleLearned)
    }
}

@Composable
private fun SpokenLine(text: String, speechId: String, style: TextStyle, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = style, color = color, modifier = Modifier.weight(1f))
        SpeakButton(id = speechId, text = text)
    }
}

@Composable
private fun LearnedCheck(countryName: String, learned: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.worldColors
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .toggleable(value = learned, role = Role.Checkbox) { checked ->
                haptics.performHapticFeedback(if (checked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onToggle()
            }
            .semantics { contentDescription = "$countryName learned" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(32.dp)
                .background(if (learned) colors.success.main else Color.Transparent, CircleShape)
                .border(2.dp, if (learned) colors.success.main else colors.text2, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (learned) {
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = colors.success.onMain,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
