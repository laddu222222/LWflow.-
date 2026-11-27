package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "pending_progress_sync")
data class PendingProgressSyncEntity(
  @PrimaryKey val sectionId: String,
  val userId: String,
  val milestoneId: String,
  val categoryId: String,
  val completed: Boolean,
  val contentVersion: Long,
  val queuedAtEpochMs: Long,
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
  @PrimaryKey val query: String,
  val searchedAtEpochMs: Long,
)

@Dao
interface LwflowLocalDao {
  @Query("SELECT * FROM pending_progress_sync WHERE userId = :userId ORDER BY queuedAtEpochMs ASC")
  fun observePendingSync(userId: String): Flow<List<PendingProgressSyncEntity>>

  @Query("SELECT * FROM pending_progress_sync WHERE userId = :userId ORDER BY queuedAtEpochMs ASC")
  suspend fun getPendingSync(userId: String): List<PendingProgressSyncEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPendingSync(item: PendingProgressSyncEntity)

  @Query("DELETE FROM pending_progress_sync WHERE userId = :userId AND sectionId = :sectionId")
  suspend fun deletePendingSync(userId: String, sectionId: String)

  @Query("DELETE FROM pending_progress_sync WHERE userId = :userId")
  suspend fun clearPendingSyncForUser(userId: String)

  @Query("SELECT * FROM recent_searches ORDER BY searchedAtEpochMs DESC LIMIT 8")
  fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecentSearch(search: RecentSearchEntity)

  @Query("DELETE FROM recent_searches")
  suspend fun clearRecentSearches()
}

@Database(
  entities = [PendingProgressSyncEntity::class, RecentSearchEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class LwflowDatabase : RoomDatabase() {
  abstract fun localDao(): LwflowLocalDao

  companion object {
    @Volatile private var instance: LwflowDatabase? = null

    fun getInstance(context: Context): LwflowDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                LwflowDatabase::class.java,
                "lwflow_local.db",
              )
              .build()
              .also { instance = it }
        }
  }
}
