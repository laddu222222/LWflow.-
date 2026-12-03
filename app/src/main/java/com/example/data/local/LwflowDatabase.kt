package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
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

@Entity(tableName = "ai_chat_conversations",
  indices = [
    Index(value = ["userId", "workspaceId"], name = "idx_ai_chat_user_workspace"),
    Index(value = ["updatedAtEpochMs"], name = "idx_ai_chat_updated"),
    Index(value = ["isArchived"], name = "idx_ai_chat_archived"),
    Index(value = ["isPinned"], name = "idx_ai_chat_pinned"),
  ],
)
data class AiChatConversationEntity(
  @PrimaryKey val conversationId: String,
  val userId: String,
  val workspaceId: String,
  val title: String,
  val isArchived: Boolean = false,
  val isPinned: Boolean = false,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
)

@Entity(tableName = "ai_chat_messages",
  indices = [
    Index(value = ["conversationId"], name = "idx_ai_chat_msg_conv"),
    Index(value = ["timestamp"], name = "idx_ai_chat_msg_timestamp"),
  ],
  foreignKeys = [
    androidx.room.ForeignKey(
      entity = AiChatConversationEntity::class,
      parentColumns = ["conversationId"],
      childColumns = ["conversationId"],
      onDelete = androidx.room.ForeignKey.CASCADE,
    ),
  ],
)
data class AiChatMessageEntity(
  @PrimaryKey val messageId: String,
  val conversationId: String,
  val isUser: Boolean,
  val text: String,
  val attachments: String = "",
  val proposalJson: String? = null,
  val isError: Boolean = false,
  val timestamp: Long,
)

@Entity(tableName = "ai_workflow_conversations",
  indices = [
    Index(value = ["userId", "workspaceId"], name = "idx_ai_wf_user_workspace"),
    Index(value = ["updatedAtEpochMs"], name = "idx_ai_wf_updated"),
    Index(value = ["isArchived"], name = "idx_ai_wf_archived"),
    Index(value = ["isPinned"], name = "idx_ai_wf_pinned"),
  ],
)
data class AiWorkflowConversationEntity(
  @PrimaryKey val conversationId: String,
  val userId: String,
  val workspaceId: String,
  val title: String,
  val isArchived: Boolean = false,
  val isPinned: Boolean = false,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
)

@Entity(tableName = "ai_workflow_messages",
  indices = [
    Index(value = ["conversationId"], name = "idx_ai_wf_msg_conv"),
    Index(value = ["timestamp"], name = "idx_ai_wf_msg_timestamp"),
  ],
  foreignKeys = [
    androidx.room.ForeignKey(
      entity = AiWorkflowConversationEntity::class,
      parentColumns = ["conversationId"],
      childColumns = ["conversationId"],
      onDelete = androidx.room.ForeignKey.CASCADE,
    ),
  ],
)
data class AiWorkflowMessageEntity(
  @PrimaryKey val messageId: String,
  val conversationId: String,
  val isUser: Boolean,
  val text: String,
  val proposalJson: String? = null,
  val modelUsed: String? = null,
  val timestamp: Long,
)

@Entity(tableName = "ai_workflow_versions",
  indices = [
    Index(value = ["conversationId"], name = "idx_ai_wf_ver_conv"),
    Index(value = ["version"], name = "idx_ai_wf_ver_version"),
  ],
  foreignKeys = [
    androidx.room.ForeignKey(
      entity = AiWorkflowConversationEntity::class,
      parentColumns = ["conversationId"],
      childColumns = ["conversationId"],
      onDelete = androidx.room.ForeignKey.CASCADE,
    ),
  ],
)
data class AiWorkflowVersionEntity(
  @PrimaryKey val versionId: String,
  val conversationId: String,
  val version: Int,
  val workflowName: String,
  val workflowJson: String,
  val promptUsed: String,
  val modelUsed: String,
  val createdAtEpochMs: Long,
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

  // ============================================================================
  // AI Chat Conversations
  // ============================================================================
  @Query(
    """SELECT * FROM ai_chat_conversations
       WHERE userId = :userId AND workspaceId = :workspaceId AND isArchived = 0
       ORDER BY isPinned DESC, updatedAtEpochMs DESC"""
  )
  fun observeActiveChatConversations(userId: String, workspaceId: String): Flow<List<AiChatConversationEntity>>

  @Query(
    """SELECT * FROM ai_chat_conversations
       WHERE userId = :userId AND workspaceId = :workspaceId AND isArchived = 1
       ORDER BY updatedAtEpochMs DESC"""
  )
  fun observeArchivedChatConversations(userId: String, workspaceId: String): Flow<List<AiChatConversationEntity>>

  @Query(
    """SELECT * FROM ai_chat_conversations
       WHERE userId = :userId AND workspaceId = :workspaceId
       AND (title LIKE :query OR conversationId IN (
         SELECT conversationId FROM ai_chat_messages WHERE text LIKE :query
       ))
       ORDER BY updatedAtEpochMs DESC"""
  )
  fun searchChatConversations(userId: String, workspaceId: String, query: String): Flow<List<AiChatConversationEntity>>

  @Query("SELECT * FROM ai_chat_conversations WHERE conversationId = :conversationId")
  suspend fun getChatConversation(conversationId: String): AiChatConversationEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertChatConversation(conversation: AiChatConversationEntity)

  @Update
  suspend fun updateChatConversation(conversation: AiChatConversationEntity)

  @Query("DELETE FROM ai_chat_conversations WHERE conversationId = :conversationId")
  suspend fun deleteChatConversation(conversationId: String)

  @Query("UPDATE ai_chat_conversations SET isArchived = 1 WHERE conversationId = :conversationId")
  suspend fun archiveChatConversation(conversationId: String)

  @Query("UPDATE ai_chat_conversations SET isArchived = 0 WHERE conversationId = :conversationId")
  suspend fun unarchiveChatConversation(conversationId: String)

  @Query("UPDATE ai_chat_conversations SET isPinned = 1 WHERE conversationId = :conversationId")
  suspend fun pinChatConversation(conversationId: String)

  @Query("UPDATE ai_chat_conversations SET isPinned = 0 WHERE conversationId = :conversationId")
  suspend fun unpinChatConversation(conversationId: String)

  @Query("UPDATE ai_chat_conversations SET title = :title WHERE conversationId = :conversationId")
  suspend fun renameChatConversation(conversationId: String, title: String)

  // ============================================================================
  // AI Chat Messages
  // ============================================================================
  @Query(
    """SELECT * FROM ai_chat_messages
       WHERE conversationId = :conversationId
       ORDER BY timestamp ASC"""
  )
  fun observeChatMessages(conversationId: String): Flow<List<AiChatMessageEntity>>

  @Query("SELECT * FROM ai_chat_messages WHERE messageId = :messageId")
  suspend fun getChatMessage(messageId: String): AiChatMessageEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertChatMessage(message: AiChatMessageEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertChatMessages(messages: List<AiChatMessageEntity>)

  @Query("DELETE FROM ai_chat_messages WHERE conversationId = :conversationId")
  suspend fun deleteChatMessages(conversationId: String)

  // ============================================================================
  // AI Workflow Conversations
  // ============================================================================
  @Query(
    """SELECT * FROM ai_workflow_conversations
       WHERE userId = :userId AND workspaceId = :workspaceId AND isArchived = 0
       ORDER BY isPinned DESC, updatedAtEpochMs DESC"""
  )
  fun observeActiveWorkflowConversations(userId: String, workspaceId: String): Flow<List<AiWorkflowConversationEntity>>

  @Query(
    """SELECT * FROM ai_workflow_conversations
       WHERE userId = :userId AND workspaceId = :workspaceId AND isArchived = 1
       ORDER BY updatedAtEpochMs DESC"""
  )
  fun observeArchivedWorkflowConversations(userId: String, workspaceId: String): Flow<List<AiWorkflowConversationEntity>>

  @Query(
    """SELECT * FROM ai_workflow_conversations
       WHERE userId = :userId AND workspaceId = :workspaceId
       AND (title LIKE :query OR conversationId IN (
         SELECT conversationId FROM ai_workflow_messages WHERE text LIKE :query
       ))
       ORDER BY updatedAtEpochMs DESC"""
  )
  fun searchWorkflowConversations(userId: String, workspaceId: String, query: String): Flow<List<AiWorkflowConversationEntity>>

  @Query("SELECT * FROM ai_workflow_conversations WHERE conversationId = :conversationId")
  suspend fun getWorkflowConversation(conversationId: String): AiWorkflowConversationEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWorkflowConversation(conversation: AiWorkflowConversationEntity)

  @Update
  suspend fun updateWorkflowConversation(conversation: AiWorkflowConversationEntity)

  @Query("DELETE FROM ai_workflow_conversations WHERE conversationId = :conversationId")
  suspend fun deleteWorkflowConversation(conversationId: String)

  @Query("UPDATE ai_workflow_conversations SET isArchived = 1 WHERE conversationId = :conversationId")
  suspend fun archiveWorkflowConversation(conversationId: String)

  @Query("UPDATE ai_workflow_conversations SET isArchived = 0 WHERE conversationId = :conversationId")
  suspend fun unarchiveWorkflowConversation(conversationId: String)

  @Query("UPDATE ai_workflow_conversations SET isPinned = 1 WHERE conversationId = :conversationId")
  suspend fun pinWorkflowConversation(conversationId: String)

  @Query("UPDATE ai_workflow_conversations SET isPinned = 0 WHERE conversationId = :conversationId")
  suspend fun unpinWorkflowConversation(conversationId: String)

  @Query("UPDATE ai_workflow_conversations SET title = :title WHERE conversationId = :conversationId")
  suspend fun renameWorkflowConversation(conversationId: String, title: String)

  // ============================================================================
  // AI Workflow Messages
  // ============================================================================
  @Query(
    """SELECT * FROM ai_workflow_messages
       WHERE conversationId = :conversationId
       ORDER BY timestamp ASC"""
  )
  fun observeWorkflowMessages(conversationId: String): Flow<List<AiWorkflowMessageEntity>>

  @Query("SELECT * FROM ai_workflow_messages WHERE messageId = :messageId")
  suspend fun getWorkflowMessage(messageId: String): AiWorkflowMessageEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWorkflowMessage(message: AiWorkflowMessageEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWorkflowMessages(messages: List<AiWorkflowMessageEntity>)

  @Query("DELETE FROM ai_workflow_messages WHERE conversationId = :conversationId")
  suspend fun deleteWorkflowMessages(conversationId: String)

  // ============================================================================
  // AI Workflow Versions
  // ============================================================================
  @Query(
    """SELECT * FROM ai_workflow_versions
       WHERE conversationId = :conversationId
       ORDER BY version DESC"""
  )
  fun observeWorkflowVersions(conversationId: String): Flow<List<AiWorkflowVersionEntity>>

  @Query("SELECT * FROM ai_workflow_versions WHERE versionId = :versionId")
  suspend fun getWorkflowVersion(versionId: String): AiWorkflowVersionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWorkflowVersion(version: AiWorkflowVersionEntity)

  @Query("DELETE FROM ai_workflow_versions WHERE conversationId = :conversationId")
  suspend fun deleteWorkflowVersions(conversationId: String)
}

@Database(
  entities = [
    CachedWorkflowEntity::class,
    RecentSearchEntity::class,
    NotificationAlertEntity::class,
    AiChatConversationEntity::class,
    AiChatMessageEntity::class,
    AiWorkflowConversationEntity::class,
    AiWorkflowMessageEntity::class,
    AiWorkflowVersionEntity::class,
  ],
  version = 3,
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
