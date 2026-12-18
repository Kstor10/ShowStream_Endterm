package com.albertodavalos.showstream.data

import android.content.Context
import androidx.core.text.HtmlCompat
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

@Entity(tableName = "shows")
data class Show(
    @PrimaryKey val id: Int,
    val name: String,
    val poster: String?,
    val image: String?,
    val genres: String,
    val premiered: String?,
    val rating: Double?,
    val status: String?,
    val language: String?,
    val network: String?,
    val runtime: Int?,
    val summary: String,
    val officialSite: String?,
)

@Dao
internal interface ShowDao {
    @Query("SELECT * FROM shows ORDER BY name COLLATE NOCASE, id")
    fun observeShows(): Flow<List<Show>>

    @Query("SELECT * FROM shows WHERE id = :id")
    fun observeShow(id: Int): Flow<Show?>

    @Insert
    suspend fun insert(shows: List<Show>)

    @Query("DELETE FROM shows")
    suspend fun deleteAll()
}

@Database(entities = [Show::class], version = 1, exportSchema = false)
internal abstract class ShowDatabase : RoomDatabase() {
    abstract fun showDao(): ShowDao
}

private interface TvMazeApi {
    @GET("shows")
    suspend fun shows(): List<ShowDto?>?
}

private class ShowDto(
    val id: Int?,
    val name: String?,
    val image: ImageDto?,
    val genres: List<String?>?,
    val premiered: String?,
    val rating: RatingDto?,
    val status: String?,
    val language: String?,
    val network: ChannelDto?,
    val webChannel: ChannelDto?,
    val runtime: Int?,
    val averageRuntime: Int?,
    val summary: String?,
    val officialSite: String?,
) {
    fun toShow(): Show? {
        val showId = id?.takeIf { it > 0 } ?: return null
        val showName = name.nonBlank() ?: return null
        val medium = image?.medium.httpUrl()
        val original = image?.original.httpUrl()
        return Show(
            id = showId,
            name = showName,
            poster = medium ?: original,
            image = original ?: medium,
            genres = genres.orEmpty().mapNotNull { it.nonBlank() }.joinToString(", "),
            premiered = premiered.nonBlank(),
            rating = rating?.average,
            status = status.nonBlank(),
            language = language.nonBlank(),
            network = network?.name.nonBlank() ?: webChannel?.name.nonBlank(),
            runtime = runtime ?: averageRuntime,
            summary = HtmlCompat.fromHtml(summary.orEmpty(), HtmlCompat.FROM_HTML_MODE_COMPACT)
                .toString().trim(),
            officialSite = officialSite.httpUrl(),
        )
    }
}

private class ImageDto(val medium: String?, val original: String?)
private class RatingDto(val average: Double?)
private class ChannelDto(val name: String?)

private fun String?.nonBlank(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
private fun String?.httpUrl(): String? = nonBlank()?.toHttpUrlOrNull()?.toString()

class ShowRepository(context: Context) {
    private val database = database(context.applicationContext)
    private val dao = database.showDao()

    val shows: Flow<List<Show>> = dao.observeShows()

    fun detail(id: Int): Flow<Show?> = dao.observeShow(id)

    suspend fun refresh() {
        val startedAt = writeMutex.withLock { generation }
        refreshMutex.withLock {
            if (writeMutex.withLock { startedAt != generation }) return

            val response = checkNotNull(api.shows())
            val updatedShows = withContext(Dispatchers.Default) {
                response.mapNotNull { it?.toShow() }.distinctBy { it.id }
            }
            check(response.isEmpty() || updatedShows.isNotEmpty()) { "TVMaze no devolvió un catálogo válido" }

            writeMutex.withLock {
                if (startedAt != generation) return
                database.withTransaction {
                    dao.deleteAll()
                    dao.insert(updatedShows)
                }
            }
        }
    }

    suspend fun clear() {
        writeMutex.withLock {
            generation++
            dao.deleteAll()
        }
    }

    private companion object {
        private val refreshMutex = Mutex()
        private val writeMutex = Mutex()
        private var generation = 0L

        private val api by lazy {
            Retrofit.Builder()
                .baseUrl("https://api.tvmaze.com/")
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(TvMazeApi::class.java)
        }

        private var instance: ShowDatabase? = null

        @Synchronized
        private fun database(context: Context): ShowDatabase = instance ?: Room.databaseBuilder(
            context,
            ShowDatabase::class.java,
            "show_catalog.db",
        ).build().also { instance = it }
    }
}
