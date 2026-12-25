package com.stone.tiktoksave.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

enum class DownloadStatus(val label: String) {
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELED("Canceled");

    companion object {
        fun fromName(name: String): DownloadStatus = entries.firstOrNull { it.name == name } ?: FAILED
    }
}

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val videoId: String,
    val title: String,
    val author: String,
    val posterPath: String?,
    val fileUri: String?,
    val mime: String?,
    val label: String,
    val status: String,
    val errorMessage: String?,
    val createdAt: Long
)

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Insert
    suspend fun insert(entity: HistoryEntity): Long

    // Returns the number of deleted rows. A suspend DAO function that returns nothing (Unit) crashes the Room
    // compiler under KSP 2 ("unexpected jvm signature V"), so every suspend DAO function must return a value.
    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}

@Database(entities = [HistoryEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
}

class HistoryRepository(private val dao: HistoryDao) {
    val items: Flow<List<HistoryEntity>> = dao.observeAll()

    suspend fun add(entity: HistoryEntity) {
        dao.insert(entity)
    }

    /** Only removes the entry from history (and its cached poster), never the downloaded file. */
    suspend fun remove(entity: HistoryEntity) {
        dao.deleteById(entity.id)
        entity.posterPath?.let { path ->
            withContext(Dispatchers.IO) { runCatching { File(path).delete() } }
        }
    }
}

// --------------------------------------------------------------
// Owner: Stone
// Author: Claude (Anthropic)
// --------------------------------------------------------------
