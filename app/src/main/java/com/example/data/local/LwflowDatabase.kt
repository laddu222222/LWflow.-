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

@Entity(tableName = "cached_workflows")
data class CachedWorkflowEntity(
  @PrimaryKey val workflowId: String,
  val userId: String,
  val workspaceId: String,
  val name: String,
  val status: String,
  val triggerType: String,
  val nodeCount: Int,
  val updatedAtEpochMs: Long,
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
  @PrimaryKey val query: String,
  val searchedAtEpochMs: Long,
)

@Entity(tableName = "workspace_notifications")
data class NotificationAlertEntity(
  @PrimaryKey val id: String,
  val userId: String,
  val title: String,
  val message: String,
  val severity: String,
  val targetRoute: String?,
  val createdAtEpochMs: Long,
  val unread: Boolean,
)

@Dao
interface LwflowLocalDao {
  @Query("SELECT * FROM cached_workflows WHERE userId = :userId ORDER BY updatedAtEpochMs DESC")
  fun observeCachedWorkflows(userId: String): Flow<List<CachedWorkflowEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCachedWorkflows(items: List<CachedWorkflowEntity>)

  @Query("DELETE FROM cached_workflows WHERE userId = :userId")
  suspend fun clearCachedWorkflows(userId: String)

  @Query("SELECT * FROM recent_searches ORDER BY searchedAtEpochMs DESC LIMIT 8")
  fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecentSearch(search: RecentSearchEntity)

  @Query("DELETE FROM recent_searches")
  suspend fun clearRecentSearches()

  @Query("SELECT * FROM workspace_notifications WHERE userId = :userId ORDER BY createdAtEpochMs DESC LIMIT 50")
  fun observeNotifications(userId: String): Flow<List<NotificationAlertEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertNotification(alert: NotificationAlertEntity)

  @Query("UPDATE workspace_notifications SET unread = 0 WHERE userId = :userId")
  suspend fun markAllNotificationsRead(userId: String)

  @Query("DELETE FROM workspace_notifications WHERE userId = :userId")
  suspend fun clearNotificationsForUser(userId: String)
}

@Database(
  entities = [CachedWorkflowEntity::class, RecentSearchEntity::class, NotificationAlertEntity::class],
  version = 2,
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
              .fallbackToDestructiveMigration(true)
              .build()
              .also { instance = it }
        }
  }
}
