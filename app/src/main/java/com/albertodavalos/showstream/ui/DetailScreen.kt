package com.albertodavalos.showstream.ui

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.net.toUri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.albertodavalos.showstream.R
import com.albertodavalos.showstream.data.Show
import com.albertodavalos.showstream.data.ShowRepository
import kotlinx.coroutines.flow.*

data class DetailState(val loading: Boolean = true, val show: Show? = null)

class DetailViewModel(app: Application, saved: SavedStateHandle) : AndroidViewModel(app) {
    val state = ShowRepository(app).detail(saved.get<Int>("id") ?: -1)
        .map { DetailState(false, it) }
        .catch { emit(DetailState(false)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DetailState())
}

@Composable
fun DetailScreen(model: DetailViewModel = viewModel(), back: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = back) { Text(stringResource(R.string.back)) }
        val show = state.show
        when {
            state.loading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            show == null -> Text(stringResource(R.string.no_show))
            else -> ShowDetails(show)
        }
    }
}

@Composable
private fun ColumnScope.ShowDetails(show: Show) {
    val context = LocalContext.current
    Poster(show, Modifier.align(Alignment.CenterHorizontally).width(176.dp).aspectRatio(0.69f), large = true)
    Text(show.name, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold)
    val facts = listOfNotNull(
        show.rating?.let { stringResource(R.string.score, it) },
        statusText(show.status),
        show.runtime?.let { stringResource(R.string.duration, it) }
    )
    if (facts.isNotEmpty()) Text(facts.joinToString(" · "), color = MaterialTheme.colorScheme.primary)
    if (show.genres.isNotBlank()) Text(show.genres, style = MaterialTheme.typography.titleMedium)
    show.premiered?.let { Text(stringResource(R.string.premiere, it)) }
    show.language?.let { Text(stringResource(R.string.language, it)) }
    show.network?.let { Text(stringResource(R.string.network, it)) }
    show.officialSite?.let { link ->
        Button(onClick = {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, link.toUri()))
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, R.string.no_browser, Toast.LENGTH_LONG).show()
            } catch (e: SecurityException) {
                Toast.makeText(context, R.string.no_browser, Toast.LENGTH_LONG).show()
            }
        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.site)) }
    }
    HorizontalDivider()
    Text(stringResource(R.string.summary), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
    Text(show.summary.ifEmpty { stringResource(R.string.no_summary) }, Modifier.padding(bottom = 24.dp))
}
