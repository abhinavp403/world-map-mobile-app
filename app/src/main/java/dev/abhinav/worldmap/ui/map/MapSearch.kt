package dev.abhinav.worldmap.ui.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import dev.abhinav.worldmap.R
import dev.abhinav.worldmap.domain.Country
import dev.abhinav.worldmap.domain.search
import dev.abhinav.worldmap.ui.common.EmojiPicture
import dev.abhinav.worldmap.ui.common.SearchField
import dev.abhinav.worldmap.ui.theme.worldColors

@Composable
fun MapSearch(countries: List<Country>, onPick: (Country) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    val matches = remember(countries, query) { countries.search(query) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BackHandler(onBack = onClose)

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.worldColors.background) {
        Column(modifier) {
            SearchField(
                query = query,
                onQueryChange = { query = it },
                leadingIcon = R.drawable.ic_back,
                onLeadingClick = onClose,
                leadingLabel = "Back to the map",
                onSearch = { matches.firstOrNull()?.let(onPick) },
                modifier = Modifier.padding(16.dp).focusRequester(focus),
            )
            LazyColumn(Modifier.weight(1f)) {
                items(matches, key = { it.iso2 }) { country ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(country) }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        EmojiPicture(country.flag, size = 34.dp)
                        Column {
                            Text(country.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                country.capital,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.worldColors.text2,
                            )
                        }
                    }
                }
                if (matches.isEmpty()) {
                    item {
                        Text(
                            "No countries match your search.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.worldColors.text2,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                        )
                    }
                }
            }
        }
    }
}
