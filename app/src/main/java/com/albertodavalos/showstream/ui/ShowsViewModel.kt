package com.albertodavalos.showstream.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.albertodavalos.showstream.data.Show
import com.albertodavalos.showstream.data.ShowRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CatalogueState(
    val shows: List<Show> = emptyList(),
    val loading: Boolean = true,
    val failed: Boolean = false
)

class ShowsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = ShowRepository(app)
    private val current = MutableStateFlow(CatalogueState())
    val state = current.asStateFlow()
    private var update: Job? = null
    private var leaving = false

    init {
        viewModelScope.launch {
            repository.shows.catch { current.value = CatalogueState(loading = false, failed = true) }
                .collect { rows -> current.update { it.copy(shows = rows) } }
        }
        refresh()
    }

    fun refresh() {
        if (leaving || update?.isActive == true) return
        update = viewModelScope.launch {
            current.update { it.copy(loading = true, failed = false) }
            try {
                repository.refresh()
                val saved = repository.shows.first()
                current.update { it.copy(shows = saved, loading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                current.update { it.copy(loading = false, failed = true) }
            }
        }
    }

    suspend fun clear() {
        leaving = true
        try {
            update?.cancelAndJoin()
            repository.clear()
            val loader = coil3.SingletonImageLoader.get(getApplication<Application>())
            loader.memoryCache?.clear()
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                loader.diskCache?.clear()
            }
        } finally {
            leaving = false
        }
    }
}
