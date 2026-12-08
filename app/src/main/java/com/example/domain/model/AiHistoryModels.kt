package com.example.domain.model

import com.example.data.local.AiChatConversationEntity
import com.example.data.local.AiChatMessageEntity
import com.example.data.local.AiWorkflowConversationEntity
import com.example.data.local.AiWorkflowMessageEntity
import com.example.data.local.AiWorkflowVersionEntity
import com.example.domain.engine.GeneratedWorkflowProposal
import com.example.domain.model.WorkflowDocument
import java.util.UUID

// ============================================================================
// AI Chat History Domain Models
// ============================================================================

data class AiChatConversation(
  val conversationId: String,
  val userId: String,
  val workspaceId: String,
  val title: String,
  val isArchived: Boolean = false,
  val isPinned: Boolean = false,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
  val messageCount: Int = 0,
) {
  fun toEntity(): AiChatConversationEntity =
    AiChatConversationEntity(
      conversationId = conversationId,
      userId = userId,
      workspaceId = workspaceId,
      title = title,
      isArchived = isArchived,
      isPinned = isPinned,
      createdAtEpochMs = createdAtEpochMs,
      updatedAtEpochMs = updatedAtEpochMs,
    )

  companion object {
    fun fromEntity(entity: AiChatConversationEntity, messageCount: Int = 0): AiChatConversation =
      AiChatConversation(
        conversationId = entity.conversationId,
        userId = entity.userId,
        workspaceId = entity.workspaceId,
        title = entity.title,
        isArchived = entity.isArchived,
        isPinned = entity.isPinned,
        createdAtEpochMs = entity.createdAtEpochMs,
        updatedAtEpochMs = entity.updatedAtEpochMs,
        messageCount = messageCount,
      )
  }
}

data class AiChatMessage(
  val messageId: String,
  val conversationId: String,
  val isUser: Boolean,
  val text: String,
  val attachments: List<String> = emptyList(),
  val proposalJson: String? = null,
  val isError: Boolean = false,
  val timestamp: Long,
  val taskId: String? = null,
  val cardType: String? = null,
  val cardPayloadJson: String? = null,
) {
  fun toEntity(): AiChatMessageEntity =
    AiChatMessageEntity(
      messageId = messageId,
      conversationId = conversationId,
      isUser = isUser,
      text = text,
      attachments = attachments.joinToString(","),
      proposalJson = proposalJson,
      isError = isError,
      timestamp = timestamp,
      taskId = taskId,
      cardType = cardType,
      cardPayloadJson = cardPayloadJson,
    )

  companion object {
    fun fromEntity(entity: AiChatMessageEntity): AiChatMessage =
      AiChatMessage(
        messageId = entity.messageId,
        conversationId = entity.conversationId,
        isUser = entity.isUser,
        text = entity.text,
        attachments = entity.attachments.split(",").filter { it.isNotEmpty() },
        proposalJson = entity.proposalJson,
        isError = entity.isError,
        timestamp = entity.timestamp,
        taskId = entity.taskId,
        cardType = entity.cardType,
        cardPayloadJson = entity.cardPayloadJson,
      )
  }
}

// ============================================================================
// AI Workflow History Domain Models
// ============================================================================

data class AiWorkflowConversation(
  val conversationId: String,
  val userId: String,
  val workspaceId: String,
  val title: String,
  val isArchived: Boolean = false,
  val isPinned: Boolean = false,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
  val messageCount: Int = 0,
  val versionCount: Int = 0,
) {
  fun toEntity(): AiWorkflowConversationEntity =
    AiWorkflowConversationEntity(
      conversationId = conversationId,
      userId = userId,
      workspaceId = workspaceId,
      title = title,
      isArchived = isArchived,
      isPinned = isPinned,
      createdAtEpochMs = createdAtEpochMs,
      updatedAtEpochMs = updatedAtEpochMs,
    )

  companion object {
    fun fromEntity(
      entity: AiWorkflowConversationEntity,
      messageCount: Int = 0,
      versionCount: Int = 0,
    ): AiWorkflowConversation =
      AiWorkflowConversation(
        conversationId = entity.conversationId,
        userId = entity.userId,
        workspaceId = entity.workspaceId,
        title = entity.title,
        isArchived = entity.isArchived,
        isPinned = entity.isPinned,
        createdAtEpochMs = entity.createdAtEpochMs,
        updatedAtEpochMs = entity.updatedAtEpochMs,
        messageCount = messageCount,
        versionCount = versionCount,
      )
  }
}

data class AiWorkflowMessage(
  val messageId: String,
  val conversationId: String,
  val isUser: Boolean,
  val text: String,
  val proposalJson: String? = null,
  val modelUsed: String? = null,
  val timestamp: Long,
) {
  fun toEntity(): AiWorkflowMessageEntity =
    AiWorkflowMessageEntity(
      messageId = messageId,
      conversationId = conversationId,
      isUser = isUser,
      text = text,
      proposalJson = proposalJson,
      modelUsed = modelUsed,
      timestamp = timestamp,
    )

  companion object {
    fun fromEntity(entity: AiWorkflowMessageEntity): AiWorkflowMessage =
      AiWorkflowMessage(
        messageId = entity.messageId,
        conversationId = entity.conversationId,
        isUser = entity.isUser,
        text = entity.text,
        proposalJson = entity.proposalJson,
        modelUsed = entity.modelUsed,
        timestamp = entity.timestamp,
      )
  }
}

data class AiWorkflowVersion(
  val versionId: String,
  val conversationId: String,
  val version: Int,
  val workflowName: String,
  val workflowJson: String, // JSON of WorkflowDocument
  val promptUsed: String,
  val modelUsed: String,
  val createdAtEpochMs: Long,
) {
  fun toEntity(): AiWorkflowVersionEntity =
    AiWorkflowVersionEntity(
      versionId = versionId,
      conversationId = conversationId,
      version = version,
      workflowName = workflowName,
      workflowJson = workflowJson,
      promptUsed = promptUsed,
      modelUsed = modelUsed,
      createdAtEpochMs = createdAtEpochMs,
    )

  companion object {
    fun fromEntity(entity: AiWorkflowVersionEntity): AiWorkflowVersion =
      AiWorkflowVersion(
        versionId = entity.versionId,
        conversationId = entity.conversationId,
        version = entity.version,
        workflowName = entity.workflowName,
        workflowJson = entity.workflowJson,
        promptUsed = entity.promptUsed,
        modelUsed = entity.modelUsed,
        createdAtEpochMs = entity.createdAtEpochMs,
      )
  }
}

/**
 * Combined history item for display in history lists.
 * Distinguishes between chat and workflow history (never mixed).
 */
sealed interface AiHistoryItem {
  val conversationId: String
  val title: String
  val isArchived: Boolean
  val isPinned: Boolean
  val createdAtEpochMs: Long
  val updatedAtEpochMs: Long
  val itemType: AiHistoryType
}

enum class AiHistoryType(val wireValue: String, val label: String) {
  CHAT("chat", "AI Chat"),
  WORKFLOW("workflow", "AI Workflow");
}

data class AiChatHistoryItem(
  override val conversationId: String,
  override val title: String,
  override val isArchived: Boolean,
  override val isPinned: Boolean,
  override val createdAtEpochMs: Long,
  override val updatedAtEpochMs: Long,
  val messageCount: Int,
  val lastMessagePreview: String?,
) : AiHistoryItem {
  override val itemType: AiHistoryType = AiHistoryType.CHAT
}

data class AiWorkflowHistoryItem(
  override val conversationId: String,
  override val title: String,
  override val isArchived: Boolean,
  override val isPinned: Boolean,
  override val createdAtEpochMs: Long,
  override val updatedAtEpochMs: Long,
  val messageCount: Int,
  val versionCount: Int,
  val lastWorkflowName: String?,
) : AiHistoryItem {
  override val itemType: AiHistoryType = AiHistoryType.WORKFLOW
}
