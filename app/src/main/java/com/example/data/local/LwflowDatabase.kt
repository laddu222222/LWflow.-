package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
  val taskId: String? = null,
  val cardType: String? = null,
  val cardPayloadJson: String? = null,
)

@Entity(
  tableName = "ai_chat_tasks",
  indices = [
    Index(value = ["conversationId"], name = "idx_ai_chat_task_conv"),
    Index(value = ["userId", "workspaceId"], name = "idx_ai_chat_task_user_ws"),
    Index(value = ["updatedAtEpochMs"], name = "idx_ai_chat_task_updated"),
  ],
)
data class AiChatTaskEntity(
  @PrimaryKey val taskId: String,
  val conversationId: String,
  val userId: String,
  val workspaceId: String,
  val status: String,
  val cardType: String,
  val taskJson: String,
  val workflowId: String? = null,
  val executionId: String? = null,
  val pendingApprovalId: String? = null,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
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

data class AiChatConversationWithCount(
  @Embedded val conversation: AiChatConversationEntity,
  val messageCount: Int,
)

data class AiWorkflowConversationWithCount(
  @Embedded val conversation: AiWorkflowConversationEntity,
  val messageCount: Int,
  val versionCount: Int,
)

@Entity(
  tableName = "plugin_mention_records",
  indices = [
    Index(value = ["contextType", "contextId"], name = "idx_mention_ctx"),
    Index(value = ["pluginId", "actionId"], name = "idx_mention_plugin_act"),
  ],
)
data class PluginMentionRecordEntity(
  @PrimaryKey val id: String,
  val contextType: String,
  val contextId: String,
  val pluginId: String,
  val pluginName: String,
  val actionId: String?,
  val actionName: String?,
  val connectionStatus: String,
  val requiresApproval: Boolean,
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
    """SELECT c.*, (SELECT COUNT(*) FROM ai_chat_messages m WHERE m.conversationId = c.conversationId) AS messageCount
       FROM ai_chat_conversations c
       WHERE c.userId = :userId AND c.workspaceId = :workspaceId AND c.isArchived = 0
       ORDER BY c.isPinned DESC, c.updatedAtEpochMs DESC"""
  )
  fun observeActiveChatConversations(userId: String, workspaceId: String): Flow<List<AiChatConversationWithCount>>

  @Query(
    """SELECT c.*, (SELECT COUNT(*) FROM ai_chat_messages m WHERE m.conversationId = c.conversationId) AS messageCount
       FROM ai_chat_conversations c
       WHERE c.userId = :userId AND c.workspaceId = :workspaceId AND c.isArchived = 1
       ORDER BY c.updatedAtEpochMs DESC"""
  )
  fun observeArchivedChatConversations(userId: String, workspaceId: String): Flow<List<AiChatConversationWithCount>>

  @Query(
    """SELECT c.*, (SELECT COUNT(*) FROM ai_chat_messages m WHERE m.conversationId = c.conversationId) AS messageCount
       FROM ai_chat_conversations c
       WHERE c.userId = :userId AND c.workspaceId = :workspaceId
       AND (c.title LIKE :query OR c.conversationId IN (
         SELECT conversationId FROM ai_chat_messages WHERE text LIKE :query
       ))
       ORDER BY c.isPinned DESC, c.updatedAtEpochMs DESC"""
  )
  fun searchChatConversations(userId: String, workspaceId: String, query: String): Flow<List<AiChatConversationWithCount>>

  @Query("SELECT * FROM ai_chat_conversations WHERE conversationId = :conversationId")
  suspend fun getChatConversation(conversationId: String): AiChatConversationEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertChatConversation(conversation: AiChatConversationEntity)

  @Update
  suspend fun updateChatConversation(conversation: AiChatConversationEntity)

  @Query("UPDATE ai_chat_conversations SET updatedAtEpochMs = :updatedAt WHERE conversationId = :conversationId")
  suspend fun touchChatConversationUpdatedAt(conversationId: String, updatedAt: Long)

  @Query("DELETE FROM ai_chat_conversations WHERE conversationId = :conversationId")
  suspend fun deleteChatConversation(conversationId: String)

  @Query("UPDATE ai_chat_conversations SET isArchived = 1, updatedAtEpochMs = :updatedAt WHERE conversationId = :conversationId")
  suspend fun archiveChatConversation(conversationId: String, updatedAt: Long = System.currentTimeMillis())

  @Query("UPDATE ai_chat_conversations SET isArchived = 0, updatedAtEpochMs = :updatedAt WHERE conversationId = :conversationId")
  suspend fun unarchiveChatConversation(conversationId: String, updatedAt: Long = System.currentTimeMillis())

  @Query("UPDATE ai_chat_conversations SET isPinned = 1, updatedAtEpochMs = :updatedAt WHERE conversationId = :conversationId")
  suspend fun pinChatConversation(conversationId: String, updatedAt: Long = System.currentTimeMillis())

  @Query("UPDATE ai_chat_conversations SET isPinned = 0, updatedAtEpochMs = :updatedAt WHERE conversationId = :conversationId")
  suspend fun unpinChatConversation(conversationId: String, updatedAt: Long = System.currentTimeMillis())

  @Query("UPDATE ai_chat_conversations SET title = :title, updatedAtEpochMs = :updatedAt WHERE conversationId = :conversationId")
  suspend fun renameChatConversation(conversationId: String, title: String, updatedAt: Long = System.currentTimeMillis())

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
  // AI Chat Orchestration Tasks
  // ============================================================================
  @Query(
    """SELECT * FROM ai_chat_tasks
       WHERE conversationId = :conversationId
       ORDER BY updatedAtEpochMs DESC"""
  )
  fun observeChatTasksForConversation(conversationId: String): Flow<List<AiChatTaskEntity>>

  @Query("SELECT * FROM ai_chat_tasks WHERE taskId = :taskId")
  suspend fun getChatTask(taskId: String): AiChatTaskEntity?

  @Query("SELECT * FROM ai_chat_tasks WHERE pendingApprovalId = :approvalId LIMIT 1")
  suspend fun getChatTaskByApprovalId(approvalId: String): AiChatTaskEntity?

  @Query(
    """SELECT * FROM ai_chat_tasks
       WHERE userId = :userId AND workspaceId = :workspaceId
       AND status IN ('needs_install', 'needs_connect', 'needs_permission', 'needs_input', 'awaiting_proposal_approval', 'ready_to_run', 'awaiting_execution_approval')
       ORDER BY updatedAtEpochMs DESC"""
  )
  suspend fun getPendingChatTasks(userId: String, workspaceId: String): List<AiChatTaskEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertChatTask(task: AiChatTaskEntity)

  @Query("DELETE FROM ai_chat_tasks WHERE conversationId = :conversationId")
  suspend fun deleteChatTasksForConversation(conversationId: String)

  // ============================================================================
  // AI Workflow Conversations
  // ============================================================================
  @Query(
    """SELECT c.*,
       (SELECT COUNT(*) FROM ai_workflow_messages m WHERE m.conversationId = c.conversationId) AS messageCount,
       (SELECT COUNT(*) FROM ai_workflow_versions v WHERE v.conversationId = c.conversationId) AS versionCount
       FROM ai_workflow_conversations c
       WHERE c.userId = :userId AND c.workspaceId = :workspaceId AND c.isArchived = 0
       ORDER BY c.isPinned DESC, c.updatedAtEpochMs DESC"""
  )
  fun observeActiveWorkflowConversations(userId: String, workspaceId: String): Flow<List<AiWorkflowConversationWithCount>>

  @Query(
    """SELECT c.*,
       (SELECT COUNT(*) FROM ai_workflow_messages m WHERE m.conversationId = c.conversationId) AS messageCount,
       (SELECT COUNT(*) FROM ai_workflow_versions v WHERE v.conversationId = c.conversationId) AS versionCount
       FROM ai_workflow_conversations c
       WHERE c.userId = :userId AND c.workspaceId = :workspaceId AND c.isArchived = 1
       ORDER BY c.updatedAtEpochMs DESC"""
  )
  fun observeArchivedWorkflowConversations(userId: String, workspaceId: String): Flow<List<AiWorkflowConversationWithCount>>

  @Query(
    """SELECT c.*,
       (SELECT COUNT(*) FROM ai_workflow_messages m WHERE m.conversationId = c.conversationId) AS messageCount,
       (SELECT COUNT(*) FROM ai_workflow_versions v WHERE v.conversationId = c.conversationId) AS versionCount
       FROM ai_workflow_conversations c
       WHERE c.userId = :userId AND c.workspaceId = :workspaceId
       AND (c.title LIKE :query OR c.conversationId IN (
         SELECT conversationId FROM ai_workflow_messages WHERE text LIKE :query
       ))
       ORDER BY c.isPinned DESC, c.updatedAtEpochMs DESC"""
  )
  fun searchWorkflowConversations(userId: String, workspaceId: String, query: String): Flow<List<AiWorkflowConversationWithCount>>

  @Query("SELECT * FROM ai_workflow_conversations WHERE conversationId = :conversationId")
  suspend fun getWorkflowConversation(conversationId: String): AiWorkflowConversationEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWorkflowConversation(conversation: AiWorkflowConversationEntity)

  @Update
  suspend fun updateWorkflowConversation(conversation: AiWorkflowConversationEntity)

  @Query("UPDATE ai_workflow_conversations SET updatedAtEpochMs = :updatedAt WHERE conversationId = :conversationId")
  suspend fun touchWorkflowConversationUpdatedAt(conversationId: String, updatedAt: Long)

  @Query("DELETE FROM ai_workflow_conversations WHERE conversationId = :conversationId")
  suspend fun deleteWorkflowConversation(conversationId: String)

  @Query("UPDATE ai_workflow_conversations SET isArchived = 1, updatedAtEpochMs = :updatedAt WHERE conversationId = :conversationId")
  suspend fun archiveWorkflowConversation(conversationId: String, updatedAt: Long = System.currentTimeMillis())

  @Query("UPDATE ai_workflow_conversations SET isArchived = 0, updatedAtEpochMs = :updatedAt WHERE conversationId = :conversationId")
  suspend fun unarchiveWorkflowConversation(conversationId: String, updatedAt: Long = System.currentTimeMillis())

  @Query("UPDATE ai_workflow_conversations SET isPinned = 1, updatedAtEpochMs = :updatedAt WHERE conversationId = :conversationId")
  suspend fun pinWorkflowConversation(conversationId: String, updatedAt: Long = System.currentTimeMillis())

  @Query("UPDATE ai_workflow_conversations SET isPinned = 0, updatedAtEpochMs = :updatedAt WHERE conversationId = :conversationId")
  suspend fun unpinWorkflowConversation(conversationId: String, updatedAt: Long = System.currentTimeMillis())

  @Query("UPDATE ai_workflow_conversations SET title = :title, updatedAtEpochMs = :updatedAt WHERE conversationId = :conversationId")
  suspend fun renameWorkflowConversation(conversationId: String, title: String, updatedAt: Long = System.currentTimeMillis())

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

  // ============================================================================
  // Plugin Mentions Persistence
  // ============================================================================
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMentionRecord(record: PluginMentionRecordEntity)

  @Query("SELECT * FROM plugin_mention_records WHERE contextType = :contextType AND contextId = :contextId ORDER BY createdAtEpochMs DESC")
  fun observeMentionsForContext(contextType: String, contextId: String): Flow<List<PluginMentionRecordEntity>>
}

@Database(
  entities = [
    CachedWorkflowEntity::class,
    RecentSearchEntity::class,
    NotificationAlertEntity::class,
    AiChatConversationEntity::class,
    AiChatMessageEntity::class,
    AiChatTaskEntity::class,
    AiWorkflowConversationEntity::class,
    AiWorkflowMessageEntity::class,
    AiWorkflowVersionEntity::class,
    PluginMentionRecordEntity::class,
  ],
  version = 5,
  exportSchema = false,
)
abstract class LwflowDatabase : RoomDatabase() {
  abstract fun localDao(): LwflowLocalDao

  companion object {
    @Volatile private var instance: LwflowDatabase? = null

    val MIGRATION_3_4 =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE ai_chat_messages ADD COLUMN taskId TEXT")
          db.execSQL("ALTER TABLE ai_chat_messages ADD COLUMN cardType TEXT")
          db.execSQL("ALTER TABLE ai_chat_messages ADD COLUMN cardPayloadJson TEXT")
          db.execSQL(
            """CREATE TABLE IF NOT EXISTS ai_chat_tasks (
              taskId TEXT NOT NULL PRIMARY KEY,
              conversationId TEXT NOT NULL,
              userId TEXT NOT NULL,
              workspaceId TEXT NOT NULL,
              status TEXT NOT NULL,
              cardType TEXT NOT NULL,
              taskJson TEXT NOT NULL,
              workflowId TEXT,
              executionId TEXT,
              pendingApprovalId TEXT,
              createdAtEpochMs INTEGER NOT NULL,
              updatedAtEpochMs INTEGER NOT NULL
            )"""
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_chat_task_conv ON ai_chat_tasks (conversationId)")
          db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_chat_task_user_ws ON ai_chat_tasks (userId, workspaceId)")
          db.execSQL("CREATE INDEX IF NOT EXISTS idx_ai_chat_task_updated ON ai_chat_tasks (updatedAtEpochMs)")
        }
      }

    val MIGRATION_4_5 =
      object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """CREATE TABLE IF NOT EXISTS plugin_mention_records (
              id TEXT NOT NULL PRIMARY KEY,
              contextType TEXT NOT NULL,
              contextId TEXT NOT NULL,
              pluginId TEXT NOT NULL,
              pluginName TEXT NOT NULL,
              actionId TEXT,
              actionName TEXT,
              connectionStatus TEXT NOT NULL,
              requiresApproval INTEGER NOT NULL,
              createdAtEpochMs INTEGER NOT NULL
            )"""
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS idx_mention_ctx ON plugin_mention_records (contextType, contextId)")
          db.execSQL("CREATE INDEX IF NOT EXISTS idx_mention_plugin_act ON plugin_mention_records (pluginId, actionId)")
        }
      }

    fun getInstance(context: Context): LwflowDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                LwflowDatabase::class.java,
                "lwflow_local.db",
              )
              .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
              // Versions 1 and 2 previously used destructive upgrades before the
              // version 3 schema was introduced. Keep that legacy behavior scoped
              // to those old schemas while preserving migrations from 3 onward.
              .fallbackToDestructiveMigrationFrom(1, 2)
              .fallbackToDestructiveMigrationOnDowngrade(true)
              .build()
              .also { instance = it }
        }
  }
}
