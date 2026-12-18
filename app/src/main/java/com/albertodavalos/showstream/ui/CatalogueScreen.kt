package com.albertodavalos.showstream.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.albertodavalos.showstream.R
import com.albertodavalos.showstream.data.Show

@Composable
internal fun statusText(status: String?) = when (status) {
    "Ended" -> stringResource(R.string.ended)
    "Running" -> stringResource(R.string.running)
    "In Development", "To Be Determined" -> stringResource(R.string.upcoming)
    "On Hiatus" -> stringResource(R.string.paused)
    else -> null
}

@Composable
internal fun Poster(show: Show, modifier: Modifier, large: Boolean = false) {
    val placeholder = painterResource(R.drawable.ic_launcher_foreground)
    AsyncImage(
        model = if (large) show.image ?: show.poster else show.poster ?: show.image,
        contentDescription = stringResource(R.string.poster, show.name),
        placeholder = placeholder, fallback = placeholder, error = placeholder,
        contentScale = ContentScale.Crop, modifier = modifier.clip(MaterialTheme.shapes.medium)
    )
}

@Composable
fun CatalogueScreen(
    state: CatalogueState, busy: Boolean, retry: () -> Unit, logout: () -> Unit, open: (Int) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.app_name), Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            TextButton(onClick = logout, enabled = !busy, modifier = Modifier.widthIn(max = 136.dp)) { Text(stringResource(R.string.logout)) }
        }
        Text(stringResource(R.string.catalogue), Modifier.padding(vertical = 12.dp).semantics { heading() },
            style = MaterialTheme.typography.headlineMedium)
        if (state.loading || state.failed || state.shows.isEmpty()) {
            val space = if (state.shows.isEmpty()) Modifier.weight(1f) else Modifier
            Column(space.fillMaxWidth().padding(12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
                if (state.loading) CircularProgressIndicator()
                Text(stringResource(when {
                    state.loading -> R.string.loading
                    state.failed && state.shows.isNotEmpty() -> R.string.cached
                    state.failed -> R.string.load_error
                    else -> R.string.empty
                }), textAlign = TextAlign.Center)
                if (!state.loading) Button(onClick = retry, enabled = !busy) { Text(stringResource(R.string.retry)) }
            }
        }
        if (!busy && state.shows.isNotEmpty()) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(state.shows, key = { it.id }) { show ->
                    Card(onClick = { open(show.id) }, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Poster(show, Modifier.size(86.dp, 128.dp))
                            Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(show.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                val meta = listOfNotNull(show.premiered?.take(4), statusText(show.status))
                                if (meta.isNotEmpty()) Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                                if (show.genres.isNotBlank()) Text(show.genres, style = MaterialTheme.typography.bodySmall)
                                show.rating?.let { Text(stringResource(R.string.score, it), color = MaterialTheme.colorScheme.primary) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun ErrorPreview() {
    CatalogueScreen(CatalogueState(loading = false, failed = true), false, {}, {}, {})
}
