package com.example.data.remote

import android.content.Context
import com.example.data.local.CachedWorkflowEntity
import com.example.data.local.AiChatConversationEntity
import com.example.data.local.AiChatMessageEntity
import com.example.data.local.AiWorkflowConversationEntity
import com.example.data.local.AiWorkflowMessageEntity
import com.example.data.local.AiWorkflowVersionEntity
import com.example.data.local.LwflowLocalDao
import com.example.data.local.NotificationAlertEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.domain.model.AiChatConversation
import com.example.domain.model.AiChatMessage
import com.example.domain.model.AiHistoryItem
import com.example.domain.model.AiHistoryType
import com.example.domain.model.AiWorkflowConversation
import com.example.domain.model.AiWorkflowMessage
import com.example.domain.model.AiWorkflowVersion
import com.example.data.remote.ai.AiChatTurn
import com.example.data.remote.ai.AiModelService
import com.example.data.remote.ai.KeystoreAiSecretStore
import com.example.data.security.AndroidKeystoreVault
import com.example.domain.engine.AgentExecutionOutcome
import com.example.domain.engine.AgentMemoryStore
import com.example.domain.engine.AiAgentExecutionRuntime
import com.example.domain.engine.AiAgentModelDelegate
import com.example.domain.engine.AiAgentToolDelegate
import com.example.domain.engine.ApprovalCheckOutcome
import com.example.domain.engine.NodeConfigurationEngine
import com.example.domain.engine.ProductionAiAgentModelDelegate
import com.example.domain.engine.WorkflowEngine
import com.example.domain.engine.WorkflowGraphValidator
import com.example.domain.model.AiAgentConfig
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiProviderType
import com.example.domain.model.ApprovalPolicyConfig
import com.example.domain.model.ApprovalRequestStatus
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.CustomIntegration
import com.example.domain.model.ExecutionMode
import com.example.domain.model.ExecutionNodeResult
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.HttpExecutionPreview
import com.example.domain.model.McpServerConnection
import com.example.domain.model.McpServerStatus
import com.example.domain.model.NodeImplementationStatus
import com.example.domain.model.PendingApprovalRequest
import com.example.domain.model.ResolvedNodeConfigSnapshot
import com.example.domain.model.SecretSanitizer
import com.example.domain.model.UserProfile
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowExecution
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowStatus
import com.example.domain.model.Workspace
import com.example.domain.model.WorkspaceNotification
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class AutomationRepository(
  private val db: FirebaseFirestore?,
  private val localDao: LwflowLocalDao,
  private val auth: FirebaseAuth?,
  private val vault: AndroidKeystoreVault,
  private val httpClient: AutomationHttpClient,
  private val aiExecutor: AiAgentExecutor,
  private val preferences: UserPreferencesDataStore? = null,
  private val aiModelService: AiModelService = AiModelService(KeystoreAiSecretStore(vault)),
) {
  constructor(
    context: Context,
    localDao: LwflowLocalDao,
  ) : this(
    db = safeFirestore(context),
    localDao = localDao,
    auth = safeFirebaseAuth(context),
    vault = AndroidKeystoreVault(context),
    httpClient = AutomationHttpClient(AndroidKeystoreVault(context)),
    aiExecutor = AiAgentExecutor(context.applicationContext),
    preferences = UserPreferencesDataStore(context.applicationContext),
    aiModelService = AiModelService(KeystoreAiSecretStore(AndroidKeystoreVault(context))),
  )

  private suspend fun loadConfiguredAiModels(): List<AiModelConfig> {
    val raw = preferences?.aiProvidersRaw?.first().orEmpty()
    return AiModelConfig.parseList(raw)
  }

  private val offlineWorkspaces =
    MutableStateFlow(
      listOf(
        Workspace(
          workspaceId = "ws_default",
          name = "Primary Workspace",
          slug = "primary-workspace",
          role = "owner",
          environmentLabel = "sandbox",
        )
      )
    )
  private val offlineWorkflows = MutableStateFlow<List<WorkflowDocument>>(emptyList())
  private val offlineConnections = MutableStateFlow<List<ConnectedAccount>>(emptyList())
  private val offlineMcpServers = MutableStateFlow<List<McpServerConnection>>(emptyList())
  private val offlineCustomIntegrations = MutableStateFlow<List<CustomIntegration>>(emptyList())
  private val offlineAgents = MutableStateFlow<List<AiAgentConfig>>(emptyList())
  private val offlineExecutions = MutableStateFlow<List<WorkflowExecution>>(emptyList())

  val isCloudBacked: Boolean get() = db != null && auth?.currentUser != null

  private fun isCloudSessionActive(expectedUid: String? = null): Boolean {
    val activeAuth = auth ?: return false
    val uid = activeAuth.currentUser?.uid ?: return false
    return expectedUid == null || (expectedUid.isNotBlank() && uid == expectedUid)
  }

  private fun requireUserId(expectedUid: String? = null): String {
    val activeAuth =
      auth ?: throw IllegalStateException("Firebase is not configured; cloud sync unavailable.")
    val uid =
      activeAuth.currentUser?.uid
        ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    if (expectedUid != null) {
      check(uid == expectedUid) { "Signed-in user changed; refusing cross-user operation." }
    }
    return uid
  }

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      emit(
        UserProfile(
          userId = userId.ifBlank { "local_sandbox" },
          displayName = "Sandbox Operator",
          email = "Local sandbox mode",
          role = "owner",
          activeWorkspaceId = "ws_default",
        )
      )
      return@flow
    }
    val path = "users/$userId"
    emitAll(
      firestore.collection("users")
        .document(userId)
        .snapshots()
        .map { snap ->
          if (snap.exists()) snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          else null
        }
        .catch { e -> handleStreamError(e, OperationType.GET, path, userId) }
    )
  }

  fun observeWorkspaces(userId: String): Flow<List<Workspace>> = flow {
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      emitAll(offlineWorkspaces)
      return@flow
    }
    val path = "users/$userId/workspaces"
    emitAll(
      firestore.collection("users").document(userId).collection("workspaces")
        .orderBy("createdAt", Query.Direction.ASCENDING)
        .snapshots()
        .map { it.toObjects(Workspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { e -> handleStreamError(e, OperationType.LIST, path, userId) }
    )
  }

  fun observeWorkflows(userId: String): Flow<List<WorkflowDocument>> = flow {
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      emitAll(offlineWorkflows)
      return@flow
    }
    val path = "users/$userId/workflows"
    emitAll(
      firestore.collection("users").document(userId).collection("workflows")
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { it.toObjects(WorkflowDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .onEach { workflows ->
          localDao.upsertCachedWorkflows(
            workflows.map { wf ->
              CachedWorkflowEntity(
                workflowId = wf.workflowId,
                userId = userId,
                workspaceId = wf.workspaceId,
                name = wf.name,
                status = wf.status,
                triggerType = wf.triggerType,
                nodeCount = wf.nodeCount,
                updatedAtEpochMs = (wf.updatedAt?.seconds ?: 0L) * 1000L,
              )
            }
          )
        }
        .catch { e -> handleStreamError(e, OperationType.LIST, path, userId) }
    )
  }

  fun observeConnections(userId: String): Flow<List<ConnectedAccount>> = flow {
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      emitAll(offlineConnections)
      return@flow
    }
    val path = "users/$userId/connections"
    emitAll(
      firestore.collection("users").document(userId).collection("connections")
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { it.toObjects(ConnectedAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { e -> handleStreamError(e, OperationType.LIST, path, userId) }
    )
  }

  fun observeMcpServers(userId: String): Flow<List<McpServerConnection>> = flow {
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      emitAll(offlineMcpServers)
      return@flow
    }
    val path = "users/$userId/mcpServers"
    emitAll(
      firestore.collection("users").document(userId).collection("mcpServers")
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { it.toObjects(McpServerConnection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { e -> handleStreamError(e, OperationType.LIST, path, userId) }
    )
  }

  fun observeCustomIntegrations(userId: String): Flow<List<CustomIntegration>> = flow {
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      emitAll(offlineCustomIntegrations)
      return@flow
    }
    val path = "users/$userId/customIntegrations"
    emitAll(
      firestore.collection("users").document(userId).collection("customIntegrations")
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { it.toObjects(CustomIntegration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { e -> handleStreamError(e, OperationType.LIST, path, userId) }
    )
  }

  fun observeAiAgents(userId: String): Flow<List<AiAgentConfig>> = flow {
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      emitAll(offlineAgents)
      return@flow
    }
    val path = "users/$userId/aiAgents"
    emitAll(
      firestore.collection("users").document(userId).collection("aiAgents")
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { it.toObjects(AiAgentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { e -> handleStreamError(e, OperationType.LIST, path, userId) }
    )
  }

  fun observeExecutions(userId: String): Flow<List<WorkflowExecution>> = flow {
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      emitAll(offlineExecutions)
      return@flow
    }
    val path = "users/$userId/executions"
    emitAll(
      firestore.collection("users").document(userId).collection("executions")
        .orderBy("startedAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { it.toObjects(WorkflowExecution::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { e -> handleStreamError(e, OperationType.LIST, path, userId) }
    )
  }

  fun observeNotifications(userId: String): Flow<List<WorkspaceNotification>> =
    localDao.observeNotifications(userId).map { rows ->
      rows.map {
        WorkspaceNotification(
          id = it.id,
          title = it.title,
          message = it.message,
          severity = it.severity,
          targetRoute = it.targetRoute,
          createdAtEpochMs = it.createdAtEpochMs,
          unread = it.unread,
        )
      }
    }

  suspend fun markAllNotificationsRead(userId: String) {
    localDao.markAllNotificationsRead(userId)
  }

  suspend fun ensureOperatorAndDefaultWorkspace(user: FirebaseUser): Result<Unit> {
    val firestore = db ?: return Result.success(Unit)
    val path = "users/${user.uid}"
    return try {
      val uid = requireUserId(user.uid)
      val userRef = firestore.collection("users").document(uid)
      val wsRef = userRef.collection("workspaces").document("ws_default")
      val displayName =
        (user.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "LWflow Operator").take(80)
      val email = user.email?.trim()?.takeIf { it.isNotEmpty() }?.take(160)
      val photoUrl = user.photoUrl?.toString()?.takeIf { it.isNotEmpty() }?.take(500)

      firestore.runTransaction { tx ->
          val userSnap = tx.get(userRef)
          val wsSnap = tx.get(wsRef)
          if (!userSnap.exists()) {
            val profileMap =
              mapOf(
                  "userId" to uid,
                  "displayName" to displayName,
                  "email" to email,
                  "photoUrl" to photoUrl,
                  "role" to "owner",
                  "activeWorkspaceId" to "ws_default",
                  "createdAt" to FieldValue.serverTimestamp(),
                  "updatedAt" to FieldValue.serverTimestamp(),
                )
                .filterValues { it != null }
            tx.set(userRef, profileMap)
          } else {
            val updateMap =
              mapOf(
                  "displayName" to displayName,
                  "email" to email,
                  "photoUrl" to photoUrl,
                  "updatedAt" to FieldValue.serverTimestamp(),
                )
                .filterValues { it != null }
            tx.update(userRef, updateMap)
          }

          if (!wsSnap.exists()) {
            tx.set(
              wsRef,
              mapOf(
                "workspaceId" to "ws_default",
                "name" to "Primary Workspace",
                "slug" to "primary-workspace",
                "role" to "owner",
                "environmentLabel" to "production",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          null
        }
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun createWorkspace(
    userId: String,
    name: String,
    environmentLabel: String = "production",
  ): Result<String> {
    val cleanName = name.trim().take(80)
    if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Workspace name is required."))
    val wsId = "ws_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { wsId }.take(80)
    val env = if (environmentLabel in listOf("production", "staging", "sandbox")) environmentLabel else "production"

    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      offlineWorkspaces.value =
        offlineWorkspaces.value +
          Workspace(workspaceId = wsId, name = cleanName, slug = slug, role = "owner", environmentLabel = env)
      return Result.success(wsId)
    }
    return try {
      val uid = requireUserId(userId)
      val userRef = firestore.collection("users").document(uid)
      val wsRef = userRef.collection("workspaces").document(wsId)
      firestore.runTransaction { tx ->
          tx.set(
            wsRef,
            mapOf(
              "workspaceId" to wsId,
              "name" to cleanName,
              "slug" to slug,
              "role" to "owner",
              "environmentLabel" to env,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          tx.update(
            userRef,
            mapOf(
              "activeWorkspaceId" to wsId,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          null
        }
        .await()
      Result.success(wsId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "users/$userId/workspaces/$wsId")
      Result.failure(e)
    }
  }

  suspend fun switchWorkspace(userId: String, workspaceId: String): Result<Unit> {
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) return Result.success(Unit)
    return try {
      val uid = requireUserId(userId)
      firestore.collection("users").document(uid)
        .update(
          mapOf(
            "activeWorkspaceId" to workspaceId,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
      Result.failure(e)
    }
  }

  suspend fun saveWorkflow(
    userId: String,
    workspaceId: String,
    existingWorkflowId: String?,
    name: String,
    description: String,
    status: WorkflowStatus,
    nodes: List<WorkflowNode>,
    connections: List<WorkflowConnection>,
    currentVersion: Int = 1,
  ): Result<String> {
    val cleanName = name.trim().take(120)
    if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Workflow name is required."))
    val wfId = existingWorkflowId?.takeIf { it.isNotBlank() } ?: "wf_${UUID.randomUUID().toString().replace("-", "").take(14)}"
    val (migratedNodes, migratedEdges) =
      WorkflowGraphValidator.migrateLegacyWorkflow(
        workflowId = wfId,
        nodes = nodes,
        connections = connections,
      )
    val triggerType = migratedNodes.firstOrNull { it.type.isTrigger }?.type?.wireValue ?: WorkflowNodeType.TRIGGER_MANUAL.wireValue
    val nodeMaps = migratedNodes.map { it.toFirestoreMap() }
    val edgeMaps = migratedEdges.map { it.toFirestoreMap() }
    val boundedNodes = migratedNodes

    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      val now = Timestamp.now()
      val updatedDoc =
        WorkflowDocument(
          workflowId = wfId,
          workspaceId = workspaceId,
          name = cleanName,
          description = description.trim().take(500),
          status = status.wireValue,
          version = if (existingWorkflowId == null) 1 else currentVersion + 1,
          triggerType = triggerType,
          nodeCount = boundedNodes.size,
          nodes = nodeMaps,
          connections = edgeMaps,
          createdAt = now,
          updatedAt = now,
        )
      offlineWorkflows.value =
        listOf(updatedDoc) + offlineWorkflows.value.filterNot { it.workflowId == wfId }
      return Result.success(wfId)
    }

    val path = "users/$userId/workflows/$wfId"
    return try {
      val uid = requireUserId(userId)
      val ref = firestore.collection("users").document(uid).collection("workflows").document(wfId)
      val desc = description.trim().take(500)

      firestore.runTransaction { tx ->
          val snap = tx.get(ref)
          if (!snap.exists()) {
            tx.set(
              ref,
              mapOf(
                "workflowId" to wfId,
                "workspaceId" to workspaceId,
                "name" to cleanName,
                "description" to desc,
                "status" to status.wireValue,
                "version" to 1L,
                "triggerType" to triggerType,
                "nodeCount" to boundedNodes.size.toLong(),
                "nodes" to nodeMaps,
                "connections" to edgeMaps,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          } else {
            val prevVersion = (snap.getLong("version") ?: currentVersion.toLong()).coerceAtLeast(1L)
            tx.update(
              ref,
              mapOf(
                "name" to cleanName,
                "description" to desc,
                "status" to status.wireValue,
                "version" to (prevVersion + 1L),
                "triggerType" to triggerType,
                "nodeCount" to boundedNodes.size.toLong(),
                "nodes" to nodeMaps,
                "connections" to edgeMaps,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          null
        }
        .await()
      Result.success(wfId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateWorkflowStatus(
    userId: String,
    workflowId: String,
    status: WorkflowStatus,
  ): Result<Unit> {
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      offlineWorkflows.value =
        offlineWorkflows.value.map {
          if (it.workflowId == workflowId) it.copy(status = status.wireValue) else it
        }
      return Result.success(Unit)
    }
    val path = "users/$userId/workflows/$workflowId"
    return try {
      val uid = requireUserId(userId)
      firestore.collection("users").document(uid).collection("workflows").document(workflowId)
        .update(
          mapOf(
            "status" to status.wireValue,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteWorkflow(userId: String, workflowId: String): Result<Unit> {
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      offlineWorkflows.value = offlineWorkflows.value.filterNot { it.workflowId == workflowId }
      return Result.success(Unit)
    }
    return try {
      val uid = requireUserId(userId)
      firestore.collection("users").document(uid).collection("workflows").document(workflowId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "users/$userId/workflows/$workflowId")
      Result.failure(e)
    }
  }

  suspend fun connectIntegration(
    userId: String,
    workspaceId: String,
    integrationId: String,
    integrationName: String,
    authType: String,
    accountLabel: String,
    scopes: List<String>,
    rawSecret: String,
  ): Result<Unit> {
    val cleanLabel = accountLabel.trim().take(120)
    if (cleanLabel.isEmpty()) return Result.failure(IllegalArgumentException("Account label is required."))
    val connId = "conn_${integrationId.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_${workspaceId.take(16)}"
    val hasSecret = rawSecret.trim().isNotEmpty()
    if (hasSecret) {
      vault.storeSecret(connId, rawSecret)
    }
    val masked = AndroidKeystoreVault.maskSecret(rawSecret)
    val cleanScopes = scopes.take(20).map { it.take(64) }

    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      val item =
        ConnectedAccount(
          connectionId = connId,
          workspaceId = workspaceId,
          integrationId = integrationId,
          integrationName = integrationName,
          authType = authType,
          accountLabel = cleanLabel,
          status = "connected",
          scopes = cleanScopes,
          maskedSecretHint = masked,
          hasLocalSecret = hasSecret,
          lastCheckedAt = Timestamp.now(),
        )
      offlineConnections.value = listOf(item) + offlineConnections.value.filterNot { it.connectionId == connId }
      return Result.success(Unit)
    }

    val path = "users/$userId/connections/$connId"
    return try {
      val uid = requireUserId(userId)
      val ref = firestore.collection("users").document(uid).collection("connections").document(connId)
      firestore.runTransaction { tx ->
          val snap = tx.get(ref)
          if (!snap.exists()) {
            tx.set(
              ref,
              mapOf(
                "connectionId" to connId,
                "workspaceId" to workspaceId,
                "integrationId" to integrationId.take(80),
                "integrationName" to integrationName.take(120),
                "authType" to authType.take(40),
                "accountLabel" to cleanLabel,
                "status" to "connected",
                "scopes" to cleanScopes,
                "maskedSecretHint" to masked,
                "hasLocalSecret" to hasSecret,
                "lastCheckedAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          } else {
            tx.update(
              ref,
              mapOf(
                "authType" to authType.take(40),
                "accountLabel" to cleanLabel,
                "status" to "connected",
                "scopes" to cleanScopes,
                "maskedSecretHint" to masked,
                "hasLocalSecret" to hasSecret,
                "lastCheckedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          null
        }
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun disconnectIntegration(userId: String, connectionId: String): Result<Unit> {
    vault.deleteSecret(connectionId)
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      offlineConnections.value = offlineConnections.value.filterNot { it.connectionId == connectionId }
      return Result.success(Unit)
    }
    return try {
      val uid = requireUserId(userId)
      firestore.collection("users").document(uid).collection("connections").document(connectionId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "users/$userId/connections/$connectionId")
      Result.failure(e)
    }
  }

  suspend fun grantConnectionScopes(
    userId: String,
    connectionId: String,
    additionalScopes: List<String>,
  ): Result<Unit> {
    val cleanExtra = additionalScopes.map { it.trim().take(64) }.filter { it.isNotEmpty() }
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      offlineConnections.value =
        offlineConnections.value.map { acct ->
          if (acct.connectionId == connectionId) {
            acct.copy(
              scopes = (acct.scopes + cleanExtra).distinct(),
              status = if (acct.status == "expired" || acct.status == "revoked") "connected" else acct.status,
              lastCheckedAt = Timestamp.now(),
            )
          } else {
            acct
          }
        }
      return Result.success(Unit)
    }
    val path = "users/$userId/connections/$connectionId"
    return try {
      val uid = requireUserId(userId)
      val ref = firestore.collection("users").document(uid).collection("connections").document(connectionId)
      firestore.runTransaction { tx ->
          val snap = tx.get(ref)
          if (snap.exists()) {
            @Suppress("UNCHECKED_CAST")
            val existing = (snap.get("scopes") as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()
            tx.update(
              ref,
              mapOf(
                "scopes" to (existing + cleanExtra).distinct().take(20),
                "lastCheckedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          null
        }
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun verifyConnectedIntegration(account: ConnectedAccount): Pair<Boolean, String> {
    val secret = vault.readSecret(account.connectionId)?.trim().orEmpty()
    if (secret.isEmpty()) {
      return false to "${account.integrationName} (${account.accountLabel}): Missing local credential in Android Keystore. Reconnect this account."
    }
    return when (account.authType.lowercase()) {
      "http", "custom_headers" -> {
        val parts = secret.split(" ", limit = 2)
        val method = if (parts.size == 2) parts[0].uppercase() else "GET"
        val url = if (parts.size == 2) parts[1].trim() else secret
        if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
          return false to "${account.integrationName} (${account.accountLabel}): Saved secret is not an HTTP URL."
        }
        val preview =
          httpClient.executeHttpRequest(
            url = url,
            method = method,
            headersRaw = "",
            bodyPayload = "",
            authType = "none",
            secretId = null,
          )
        if (preview.succeeded) {
          true to "${account.integrationName} ($method): HTTP ${preview.statusCode} in ${preview.durationMs}ms."
        } else {
          false to "${account.integrationName} ($method): ${preview.errorMessage ?: "HTTP ${preview.statusCode} failed"}."
        }
      }
      "google_oauth", "oauth2" -> {
        true to "${account.integrationName} (${account.accountLabel}): Google ID token present in Android Keystore. API scopes (${account.scopes.joinToString(", ").ifBlank { "default" }}) require OAuth backend consent when calling external Google APIs."
      }
      else -> {
        true to "${account.integrationName} (${account.accountLabel}): Credential stored securely in Android Keystore (${secret.length} chars). Provider auth is verified on node or workflow run."
      }
    }
  }

  suspend fun saveAndSyncMcpServer(
    userId: String,
    workspaceId: String,
    existingServerId: String?,
    name: String,
    endpointUrl: String,
    transport: String,
    authMode: String,
    requiresApproval: Boolean,
    rawToken: String,
  ): Result<McpDiscoveryResult> {
    val cleanName = name.trim().take(120)
    val cleanUrl = endpointUrl.trim().take(500)
    if (cleanName.isEmpty() || cleanUrl.isEmpty()) {
      return Result.failure(IllegalArgumentException("Server name and HTTPS endpoint are required."))
    }
    val serverId = existingServerId?.takeIf { it.isNotBlank() } ?: "mcp_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    if (rawToken.trim().isNotEmpty()) {
      vault.storeSecret(serverId, rawToken)
    }

    val discovery = httpClient.discoverMcpCapabilities(cleanUrl, authMode, serverId)
    val status = if (discovery.ok) McpServerStatus.CONNECTED.wireValue else McpServerStatus.ERROR.wireValue
    val toolMaps = discovery.tools.take(50).map { it.toFirestoreMap() }

    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      val item =
        McpServerConnection(
          serverId = serverId,
          workspaceId = workspaceId,
          name = cleanName,
          endpointUrl = cleanUrl,
          transport = transport,
          authMode = authMode,
          requiresApproval = requiresApproval,
          status = status,
          discoveredTools = toolMaps,
          resourcesCount = discovery.resourcesCount,
          promptsCount = discovery.promptsCount,
          lastError = discovery.errorMessage,
          lastSyncedAt = Timestamp.now(),
        )
      offlineMcpServers.value = listOf(item) + offlineMcpServers.value.filterNot { it.serverId == serverId }
      return Result.success(discovery)
    }

    val path = "users/$userId/mcpServers/$serverId"
    return try {
      val uid = requireUserId(userId)
      val ref = firestore.collection("users").document(uid).collection("mcpServers").document(serverId)
      firestore.runTransaction { tx ->
          val snap = tx.get(ref)
          if (!snap.exists()) {
            tx.set(
              ref,
              mapOf(
                  "serverId" to serverId,
                  "workspaceId" to workspaceId,
                  "name" to cleanName,
                  "endpointUrl" to cleanUrl,
                  "transport" to transport,
                  "authMode" to authMode,
                  "requiresApproval" to requiresApproval,
                  "status" to status,
                  "discoveredTools" to toolMaps,
                  "resourcesCount" to discovery.resourcesCount.toLong(),
                  "promptsCount" to discovery.promptsCount.toLong(),
                  "lastError" to discovery.errorMessage?.take(300),
                  "lastSyncedAt" to FieldValue.serverTimestamp(),
                  "createdAt" to FieldValue.serverTimestamp(),
                  "updatedAt" to FieldValue.serverTimestamp(),
                )
                .filterValues { it != null },
            )
          } else {
            tx.update(
              ref,
              mapOf(
                "name" to cleanName,
                "endpointUrl" to cleanUrl,
                "transport" to transport,
                "authMode" to authMode,
                "requiresApproval" to requiresApproval,
                "status" to status,
                "discoveredTools" to toolMaps,
                "resourcesCount" to discovery.resourcesCount.toLong(),
                "promptsCount" to discovery.promptsCount.toLong(),
                "lastError" to discovery.errorMessage?.take(300),
                "lastSyncedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          null
        }
        .await()
      Result.success(discovery)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteMcpServer(userId: String, serverId: String): Result<Unit> {
    vault.deleteSecret(serverId)
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      offlineMcpServers.value = offlineMcpServers.value.filterNot { it.serverId == serverId }
      return Result.success(Unit)
    }
    return try {
      val uid = requireUserId(userId)
      firestore.collection("users").document(uid).collection("mcpServers").document(serverId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "users/$userId/mcpServers/$serverId")
      Result.failure(e)
    }
  }

  /**
   * Invoke a tool on a connected MCP server via JSON-RPC 2.0 `tools/call`.
   * Reads the stored bearer/API token from Android Keystore (keyed by serverId).
   */
  suspend fun callMcpTool(
    userId: String,
    serverId: String,
    toolName: String,
    arguments: Map<String, Any>?,
  ): McpToolCallResult {
    val server = offlineMcpServers.value.firstOrNull { it.serverId == serverId }
      ?: return McpToolCallResult(
        ok = false,
        toolName = toolName,
        isError = true,
        errorMessage = "MCP server '$serverId' not found. Add and connect it first.",
      )
    val secretValue = vault.readSecret(serverId)
    return try {
      httpClient.callMcpTool(
        endpointUrl = server.endpointUrl,
        authMode = server.authMode,
        secretId = serverId,
        toolName = toolName,
        arguments = arguments,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      McpToolCallResult(
        ok = false,
        toolName = toolName,
        isError = true,
        errorMessage = e.localizedMessage ?: "MCP tool call failed.",
      )
    }
  }

  suspend fun testCustomHttpRequest(
    url: String,
    method: String,
    headersRaw: String,
    bodyPayload: String,
    authType: String,
    secretValue: String,
  ): HttpExecutionPreview {
    val tempSecretId =
      if (secretValue.isNotBlank()) "tmp_http_test".also { vault.storeSecret(it, secretValue) } else null
    return try {
      httpClient.executeHttpRequest(
        url = url,
        method = method,
        headersRaw = headersRaw,
        bodyPayload = bodyPayload,
        authType = authType,
        secretId = tempSecretId,
      )
    } finally {
      if (tempSecretId != null) {
        vault.deleteSecret(tempSecretId)
      }
    }
  }

  suspend fun saveCustomIntegration(
    userId: String,
    workspaceId: String,
    name: String,
    description: String,
    connectorType: String,
    baseUrl: String,
    httpMethod: String,
    authType: String,
    headersSummary: String,
    samplePayload: String,
    published: Boolean,
    secretToken: String,
  ): Result<String> {
    val cleanName = name.trim().take(120)
    if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Connector name is required."))
    val customId = "custom_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    if (secretToken.isNotBlank()) {
      vault.storeSecret(customId, secretToken)
    }

    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      val item =
        CustomIntegration(
          customId = customId,
          workspaceId = workspaceId,
          name = cleanName,
          description = description.trim().take(500),
          connectorType = connectorType,
          baseUrl = baseUrl.trim().take(500),
          httpMethod = httpMethod,
          authType = authType,
          headersSummary = headersSummary.take(1000),
          samplePayload = samplePayload.take(4000),
          published = published,
          version = 1,
        )
      offlineCustomIntegrations.value = listOf(item) + offlineCustomIntegrations.value
      return Result.success(customId)
    }

    val path = "users/$userId/customIntegrations/$customId"
    return try {
      val uid = requireUserId(userId)
      firestore.collection("users").document(uid).collection("customIntegrations").document(customId)
        .set(
          mapOf(
            "customId" to customId,
            "workspaceId" to workspaceId,
            "name" to cleanName,
            "description" to description.trim().take(500),
            "connectorType" to connectorType,
            "baseUrl" to baseUrl.trim().take(500),
            "httpMethod" to httpMethod,
            "authType" to authType,
            "headersSummary" to headersSummary.take(1000),
            "samplePayload" to samplePayload.take(4000),
            "published" to published,
            "version" to 1L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(customId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteCustomIntegration(userId: String, customId: String): Result<Unit> {
    vault.deleteSecret(customId)
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      offlineCustomIntegrations.value = offlineCustomIntegrations.value.filterNot { it.customId == customId }
      return Result.success(Unit)
    }
    return try {
      val uid = requireUserId(userId)
      firestore.collection("users").document(uid).collection("customIntegrations").document(customId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "users/$userId/customIntegrations/$customId")
      Result.failure(e)
    }
  }

  suspend fun saveAiAgent(
    userId: String,
    workspaceId: String,
    name: String,
    provider: AiProviderType,
    modelId: String,
    systemPrompt: String,
    allowedTools: List<String>,
    requireApproval: Boolean,
    temperature: Double,
  ): Result<String> {
    val cleanName = name.trim().take(120)
    if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Agent name is required."))
    val agentId = "agent_${UUID.randomUUID().toString().replace("-", "").take(12)}"
    val cleanTools = allowedTools.take(20).map { it.take(64) }
    val cleanTemp = temperature.coerceIn(0.0, 2.0)

    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      val agent =
        AiAgentConfig(
          agentId = agentId,
          workspaceId = workspaceId,
          name = cleanName,
          provider = provider.wireValue,
          modelId = modelId.take(100),
          systemPrompt = systemPrompt.take(4000),
          allowedTools = cleanTools,
          requireApproval = requireApproval,
          temperature = cleanTemp,
        )
      offlineAgents.value = listOf(agent) + offlineAgents.value
      return Result.success(agentId)
    }

    val path = "users/$userId/aiAgents/$agentId"
    return try {
      val uid = requireUserId(userId)
      firestore.collection("users").document(uid).collection("aiAgents").document(agentId)
        .set(
          mapOf(
            "agentId" to agentId,
            "workspaceId" to workspaceId,
            "name" to cleanName,
            "provider" to provider.wireValue,
            "modelId" to modelId.take(100),
            "systemPrompt" to systemPrompt.take(4000),
            "allowedTools" to cleanTools,
            "requireApproval" to requireApproval,
            "temperature" to cleanTemp,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(agentId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteAiAgent(userId: String, agentId: String): Result<Unit> {
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      offlineAgents.value = offlineAgents.value.filterNot { it.agentId == agentId }
      return Result.success(Unit)
    }
    return try {
      val uid = requireUserId(userId)
      firestore.collection("users").document(uid).collection("aiAgents").document(agentId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "users/$userId/aiAgents/$agentId")
      Result.failure(e)
    }
  }

  suspend fun runAiAgentAndLog(
    userId: String,
    workspaceId: String,
    agent: AiAgentConfig,
    userPrompt: String,
  ): Result<String> {
    val provider = AiProviderType.fromWire(agent.provider)
    val startedMs = System.currentTimeMillis()
    val execId = "exec_${UUID.randomUUID().toString().replace("-", "").take(14)}"
    val effectiveSystemPrompt =
      buildString {
        append(agent.systemPrompt.trim())
        if (agent.allowedTools.isNotEmpty()) {
          if (isNotEmpty()) append("\n\n")
          append("Allowed MCP tools for this agent: ${agent.allowedTools.joinToString(", ")}.")
        }
        if (agent.requireApproval) {
          if (isNotEmpty()) append("\n")
          append("Guardrail: Human approval is required before executing any external tool side-effects. Propose tool calls and ask for confirmation instead of assuming execution.")
        }
      }

    val configuredModels = loadConfiguredAiModels()
    val aiResult =
      aiModelService.generateWithConfiguredModel(
        models = configuredModels,
        preferredIdOrName = agent.modelId,
        systemPrompt = effectiveSystemPrompt,
        messages = listOf(AiChatTurn(isUser = true, text = userPrompt.ifBlank { "Summarize workspace readiness." })),
        temperature = agent.temperature.toFloat().coerceIn(0f, 2f),
        maxTokens = 1600,
      ).map { it.text }

    val elapsed = (System.currentTimeMillis() - startedMs).coerceAtLeast(1L)
    val succeeded = aiResult.isSuccess
    val stepResult =
      ExecutionNodeResult(
        nodeId = agent.agentId,
        nodeLabel = agent.name,
        nodeType = WorkflowNodeType.AI_AGENT.wireValue,
        status = if (succeeded) ExecutionStatus.SUCCEEDED.wireValue else ExecutionStatus.FAILED.wireValue,
        durationMs = elapsed,
        outputPreview = aiResult.getOrNull()?.take(380) ?: "",
        errorMessage = aiResult.exceptionOrNull()?.localizedMessage,
      )

    recordExecution(
      userId = userId,
      executionId = execId,
      workspaceId = workspaceId,
      workflowId = agent.agentId,
      workflowName = "Agent: ${agent.name}",
      triggerType = "manual_agent",
      status = if (succeeded) ExecutionStatus.SUCCEEDED else ExecutionStatus.FAILED,
      mode = ExecutionMode.AGENT_RUN,
      durationMs = elapsed,
      errorSummary = aiResult.exceptionOrNull()?.localizedMessage,
      nodeResults = listOf(stepResult),
    )
    return aiResult
  }

  data class SingleNodeTestResult(
    val succeeded: Boolean,
    val outputPreview: String,
    val durationMs: Long,
    val errorMessage: String? = null,
  )

  data class WorkflowTestRunOutcome(
    val execution: WorkflowExecution,
    val pendingApproval: PendingApprovalRequest? = null,
  )

  private fun createToolDelegate(
    userId: String,
    mcpServers: List<McpServerConnection>,
  ): AiAgentToolDelegate =
    object : AiAgentToolDelegate {
      override suspend fun callMcpTool(
        server: McpServerConnection,
        toolName: String,
        arguments: Map<String, Any>,
        timeoutMs: Int,
      ): McpToolCallResult =
        httpClient.callMcpTool(
          endpointUrl = server.endpointUrl,
          authMode = server.authMode,
          secretId = server.serverId,
          toolName = toolName,
          arguments = arguments,
        )

      override suspend fun callHttpToolNode(
        node: WorkflowNode,
        resolvedUrl: String,
        method: String,
        body: String,
        timeoutMs: Int,
      ): HttpExecutionPreview =
        httpClient.executeHttpRequest(
          url = resolvedUrl,
          method = method,
          headersRaw = "Accept: application/json",
          bodyPayload = body,
        )
    }

  private data class InternalStepOutcome(
    val result: ExecutionNodeResult,
    val rawContextOutput: String,
    val selectedBranch: String? = null,
    val pendingApproval: PendingApprovalRequest? = null,
    val errorBehaviorApplied: String = "fail",
  )

  private fun buildInitialContextValues(
    sampleInputJson: String,
    extra: Map<String, String> = emptyMap(),
  ): MutableMap<String, String> {
    val cleanInput = sampleInputJson.trim().ifBlank { "{}" }
    val ctx =
      mutableMapOf(
        "n1" to cleanInput,
        "input" to cleanInput,
        "now" to WorkflowEngine.currentUtcIsoTimestamp(),
      )
    ctx.putAll(extra)
    runCatching {
      if (cleanInput.startsWith("{")) {
        val obj = JSONObject(cleanInput)
        val keys = obj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          if (k !in ctx) {
            ctx[k] = obj.opt(k)?.toString().orEmpty()
          }
        }
      }
    }
    return ctx
  }

  private fun parseHeadersJsonToHeaderText(headersJsonRaw: String, contextValues: Map<String, String>): String {
    val resolved = WorkflowEngine.resolveExpressions(headersJsonRaw, contextValues).trim()
    if (resolved.isEmpty() || resolved == "{}") return "Accept: application/json"
    return runCatching {
      val obj = JSONObject(resolved)
      val lines = mutableListOf<String>()
      var hasAccept = false
      val keys = obj.keys()
      while (keys.hasNext()) {
        val k = keys.next().trim()
        val v = obj.opt(k)?.toString()?.trim().orEmpty()
        if (k.isNotEmpty() && v.isNotEmpty()) {
          if (k.equals("Accept", ignoreCase = true)) hasAccept = true
          lines += "$k: $v"
        }
      }
      if (!hasAccept) lines.add(0, "Accept: application/json")
      lines.joinToString("\n")
    }.getOrElse { "Accept: application/json" }
  }

  private fun appendQueryParamsToUrl(baseUrl: String, queryParamsRaw: String, contextValues: Map<String, String>): String {
    val cleanQuery = WorkflowEngine.resolveExpressions(queryParamsRaw, contextValues).trim()
    if (cleanQuery.isEmpty() || cleanQuery == "{}") return baseUrl
    val parsedUrl = baseUrl.toHttpUrlOrNull() ?: return baseUrl
    return runCatching {
      val obj = JSONObject(cleanQuery)
      val builder = parsedUrl.newBuilder()
      val keys = obj.keys()
      while (keys.hasNext()) {
        val k = keys.next().trim()
        val v = obj.opt(k)?.toString().orEmpty()
        if (k.isNotEmpty()) {
          builder.addQueryParameter(k, v)
        }
      }
      builder.build().toString()
    }.getOrDefault(baseUrl)
  }

  private fun mapConnectionAuthType(rawAuthType: String?): String =
    when (rawAuthType?.trim()?.lowercase()) {
      "api_key", "apikey", "x-api-key" -> "api_key"
      "none", "" -> "none"
      else -> "bearer"
    }

  private fun jsonArrayFromContextOrKey(
    rawItemsKey: String,
    contextValues: Map<String, String>,
  ): JSONArray? {
    val resolvedExpr = WorkflowEngine.resolveExpressions(rawItemsKey, contextValues).trim()
    if (resolvedExpr.startsWith("[")) {
      runCatching { return JSONArray(resolvedExpr) }
    }
    contextValues[rawItemsKey]?.trim()?.takeIf { it.startsWith("[") }?.let { raw ->
      runCatching { return JSONArray(raw) }
    }
    val inputRaw = contextValues["input"]?.trim().orEmpty()
    if (inputRaw.startsWith("[")) {
      runCatching { return JSONArray(inputRaw) }
    }
    if (inputRaw.startsWith("{")) {
      runCatching {
        val obj = JSONObject(inputRaw)
        val candidate = obj.opt(rawItemsKey)
        if (candidate is JSONArray) return candidate
        if (candidate is String && candidate.trim().startsWith("[")) {
          return JSONArray(candidate.trim())
        }
      }
    }
    return null
  }

  private fun parseJsonObjectSafe(raw: String?): JSONObject? {
    val clean = raw?.trim().orEmpty()
    if (!clean.startsWith("{")) return null
    return runCatching { JSONObject(clean) }.getOrNull()
  }

  private suspend fun executeConfiguredNodeStep(
    node: WorkflowNode,
    contextValues: MutableMap<String, String>,
    allNodes: List<WorkflowNode>,
    allConnections: List<WorkflowConnection>,
    workspaceId: String,
    userId: String,
    executionId: String,
    workflowId: String,
    workflowName: String,
    mcpServers: List<McpServerConnection>,
    selectedMcpToolIds: Set<String>,
    connectedAccounts: List<ConnectedAccount>,
    availableWorkflows: List<WorkflowDocument>,
    configuredModels: List<AiModelConfig>,
    modelDelegate: AiAgentModelDelegate,
    toolDelegate: AiAgentToolDelegate,
    approvalPolicy: ApprovalPolicyConfig,
    approvedNodeIds: Set<String>,
    enforceAgentApprovalGate: Boolean,
    subWorkflowDepth: Int,
    incomingBranchPayloads: List<Pair<String, String>> = emptyList(),
  ): InternalStepOutcome {
    val snapshot = NodeConfigurationEngine.readSnapshot(node)
    val settings = snapshot.settings
    val startedAt = System.currentTimeMillis()

    if (!settings.enabled) {
      return InternalStepOutcome(
        result =
          ExecutionNodeResult(
            nodeId = node.id,
            nodeLabel = node.label,
            nodeType = node.type.wireValue,
            status = ExecutionStatus.CANCELLED.wireValue,
            durationMs = 0L,
            outputPreview = "Node disabled; skipped.",
          ),
        rawContextOutput = "{}",
        errorBehaviorApplied = settings.errorBehavior,
      )
    }

    if (snapshot.effectiveStatus == NodeImplementationStatus.PLANNED) {
      val msg = "'${node.label}' uses a Planned / Future integration and cannot execute live yet."
      return applyFailureBehavior(
        node = node,
        settings = settings,
        errorMessage = msg,
        durationMs = 1L,
      )
    }

    val validationErrors =
      NodeConfigurationEngine.validateNode(node, snapshot).filterNot { err ->
        err.key == "modelName" &&
          node.type == WorkflowNodeType.AI_MODEL &&
          node.parsedConfigObject().optString("aiModelConfigId").isNotBlank()
      }
    if (validationErrors.isNotEmpty()) {
      val msg = validationErrors.joinToString("; ") { it.message }
      return applyFailureBehavior(
        node = node,
        settings = settings,
        errorMessage = msg,
        durationMs = 1L,
      )
    }

    // Apply optional inputMapping & executeOnce scoping cleanly without mutating sibling branches
    val stepContext = contextValues.toMutableMap()
    val rawMapping = snapshot.values["inputMapping"].orEmpty().trim()
    if (rawMapping.isNotEmpty()) {
      val mapped = WorkflowEngine.resolveExpressions(rawMapping, stepContext).trim()
      if (mapped.isNotEmpty()) {
        stepContext["mappedInput"] = mapped
        stepContext["input"] = mapped
        parseJsonObjectSafe(mapped)?.let { obj ->
          val keys = obj.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            stepContext[k] = obj.opt(k)?.toString().orEmpty()
          }
        }
      }
    }
    if (settings.executeOnce) {
      val inputArr = stepContext["input"]?.trim().orEmpty()
      if (inputArr.startsWith("[")) {
        runCatching {
          val arr = JSONArray(inputArr)
          if (arr.length() > 0) {
            stepContext["input"] = arr.get(0).toString()
          }
        }
      }
    }

    val maxRetries = if (settings.retryOnFail) settings.retryCount.coerceIn(0, 5) else 0
    val timeoutMs = settings.timeoutMs.coerceIn(1000, 120000).toLong()
    var lastOutcome: InternalStepOutcome? = null

    for (attempt in 0..maxRetries) {
      val attemptOutcome =
        try {
          withTimeout(timeoutMs) {
            executeSingleAttempt(
              node = node,
              snapshot = snapshot,
              stepContext = stepContext,
              allNodes = allNodes,
              allConnections = allConnections,
              workspaceId = workspaceId,
              userId = userId,
              executionId = executionId,
              workflowId = workflowId,
              workflowName = workflowName,
              mcpServers = mcpServers,
              selectedMcpToolIds = selectedMcpToolIds,
              connectedAccounts = connectedAccounts,
              availableWorkflows = availableWorkflows,
              configuredModels = configuredModels,
              modelDelegate = modelDelegate,
              toolDelegate = toolDelegate,
              approvalPolicy = approvalPolicy,
              approvedNodeIds = approvedNodeIds,
              enforceAgentApprovalGate = enforceAgentApprovalGate,
              subWorkflowDepth = subWorkflowDepth,
              incomingBranchPayloads = incomingBranchPayloads,
            )
          }
        } catch (_: TimeoutCancellationException) {
          val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
          InternalStepOutcome(
            result =
              ExecutionNodeResult(
                nodeId = node.id,
                nodeLabel = node.label,
                nodeType = node.type.wireValue,
                status = ExecutionStatus.FAILED.wireValue,
                durationMs = elapsed,
                outputPreview = "",
                errorMessage = "Node '${node.label}' timed out after ${timeoutMs}ms.",
              ),
            rawContextOutput = "{}",
          )
        } catch (ce: CancellationException) {
          throw ce
        } catch (e: Exception) {
          val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
          InternalStepOutcome(
            result =
              ExecutionNodeResult(
                nodeId = node.id,
                nodeLabel = node.label,
                nodeType = node.type.wireValue,
                status = ExecutionStatus.FAILED.wireValue,
                durationMs = elapsed,
                outputPreview = "",
                errorMessage = e.localizedMessage ?: "Execution failed.",
              ),
            rawContextOutput = "{}",
          )
        }

      lastOutcome = attemptOutcome
      val st = attemptOutcome.result.status
      if (st == ExecutionStatus.SUCCEEDED.wireValue || st == ExecutionStatus.WAITING.wireValue) {
        val retryNote = if (attempt > 0) "\n[Succeeded after $attempt retry attempt(s)]" else ""
        val rawOut = attemptOutcome.rawContextOutput
        val isEmptyOut = rawOut.isBlank() || rawOut.trim() == "{}" || rawOut.trim() == "[]"
        val finalRawOut = if (settings.alwaysOutputData && isEmptyOut) """{"empty":true}""" else rawOut
        val prevTrim = attemptOutcome.result.outputPreview.trim()
        val finalPreview =
          if (settings.alwaysOutputData && (prevTrim.isEmpty() || prevTrim == "{}" || prevTrim == "[]")) {
            """{"empty":true}"""
          } else {
            attemptOutcome.result.outputPreview
          }
        val finalResult =
          attemptOutcome.result.copy(
            outputPreview = (finalPreview + retryNote).take(1400),
          )
        return attemptOutcome.copy(
          result = finalResult,
          rawContextOutput = finalRawOut,
          errorBehaviorApplied = settings.errorBehavior,
        )
      }

      if (attempt < maxRetries && settings.retryBackoffMs > 0) {
        delay(settings.retryBackoffMs.coerceIn(0, 10000).toLong())
      }
    }

    val failed =
      lastOutcome
        ?: return applyFailureBehavior(
          node = node,
          settings = settings,
          errorMessage = "Step '${node.label}' failed.",
          durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
          attemptsUsed = maxRetries + 1,
        )
    val totalElapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(failed.result.durationMs)
    return applyFailureBehavior(
      node = node,
      settings = settings,
      errorMessage = failed.result.errorMessage ?: "Step '${node.label}' failed.",
      durationMs = totalElapsed,
      attemptsUsed = maxRetries + 1,
    )
  }

  private fun applyFailureBehavior(
    node: WorkflowNode,
    settings: com.example.domain.model.NodeRuntimeSettingsValues,
    errorMessage: String,
    durationMs: Long,
    attemptsUsed: Int = 1,
  ): InternalStepOutcome {
    val sanitizedErr = SecretSanitizer.sanitizeText(errorMessage)
    val errJson =
      JSONObject().apply {
        put("error", sanitizedErr)
        put("nodeId", node.id)
        put("node", node.label)
        put("attempts", attemptsUsed)
      }.toString()
    return when (settings.errorBehavior) {
      "continue" ->
        InternalStepOutcome(
          result =
            ExecutionNodeResult(
              nodeId = node.id,
              nodeLabel = node.label,
              nodeType = node.type.wireValue,
              status = ExecutionStatus.SUCCEEDED.wireValue,
              durationMs = durationMs,
              outputPreview = errJson,
              errorMessage = sanitizedErr,
            ),
          rawContextOutput = errJson,
          selectedBranch = "main",
          errorBehaviorApplied = "continue",
        )
      "fallback" ->
        InternalStepOutcome(
          result =
            ExecutionNodeResult(
              nodeId = node.id,
              nodeLabel = node.label,
              nodeType = node.type.wireValue,
              status = ExecutionStatus.FAILED.wireValue,
              durationMs = durationMs,
              outputPreview = errJson,
              errorMessage = sanitizedErr,
            ),
          rawContextOutput = errJson,
          selectedBranch = "error",
          errorBehaviorApplied = "fallback",
        )
      else ->
        InternalStepOutcome(
          result =
            ExecutionNodeResult(
              nodeId = node.id,
              nodeLabel = node.label,
              nodeType = node.type.wireValue,
              status = ExecutionStatus.FAILED.wireValue,
              durationMs = durationMs,
              outputPreview = "",
              errorMessage = sanitizedErr,
            ),
          rawContextOutput = errJson,
          errorBehaviorApplied = "fail",
        )
    }
  }

  private suspend fun executeSingleAttempt(
    node: WorkflowNode,
    snapshot: ResolvedNodeConfigSnapshot,
    stepContext: MutableMap<String, String>,
    allNodes: List<WorkflowNode>,
    allConnections: List<WorkflowConnection>,
    workspaceId: String,
    userId: String,
    executionId: String,
    workflowId: String,
    workflowName: String,
    mcpServers: List<McpServerConnection>,
    selectedMcpToolIds: Set<String>,
    connectedAccounts: List<ConnectedAccount>,
    availableWorkflows: List<WorkflowDocument>,
    configuredModels: List<AiModelConfig>,
    modelDelegate: AiAgentModelDelegate,
    toolDelegate: AiAgentToolDelegate,
    approvalPolicy: ApprovalPolicyConfig,
    approvedNodeIds: Set<String>,
    enforceAgentApprovalGate: Boolean,
    subWorkflowDepth: Int,
    incomingBranchPayloads: List<Pair<String, String>>,
  ): InternalStepOutcome {
    val startedAt = System.currentTimeMillis()
    val vals = snapshot.values

    fun ok(preview: String, rawOut: String = preview, branch: String? = null): InternalStepOutcome {
      val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
      return InternalStepOutcome(
        result =
          ExecutionNodeResult(
            nodeId = node.id,
            nodeLabel = node.label,
            nodeType = node.type.wireValue,
            status = ExecutionStatus.SUCCEEDED.wireValue,
            durationMs = elapsed,
            outputPreview = SecretSanitizer.sanitizeText(preview).take(1400),
          ),
        rawContextOutput = SecretSanitizer.sanitizeText(rawOut),
        selectedBranch = branch,
      )
    }

    fun fail(err: String): InternalStepOutcome {
      val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
      return InternalStepOutcome(
        result =
          ExecutionNodeResult(
            nodeId = node.id,
            nodeLabel = node.label,
            nodeType = node.type.wireValue,
            status = ExecutionStatus.FAILED.wireValue,
            durationMs = elapsed,
            outputPreview = "",
            errorMessage = SecretSanitizer.sanitizeText(err),
          ),
        rawContextOutput = "{}",
      )
    }

    return when (node.type) {
      WorkflowNodeType.TRIGGER_MANUAL -> {
        val rawPayload = WorkflowEngine.resolveExpressions(vals["samplePayload"].orEmpty().ifBlank { "{}" }, stepContext)
        val out =
          JSONObject().apply {
            put("trigger", "manual")
            put("timestamp", WorkflowEngine.currentUtcIsoTimestamp())
            put("payload", parseJsonObjectSafe(rawPayload) ?: stepContext["input"] ?: rawPayload)
          }.toString(2)
        ok(out, out)
      }

      WorkflowNodeType.TRIGGER_WEBHOOK -> {
        val authMode = vals["authentication"].orEmpty().ifBlank { "none" }
        val credId = vals["credentialId"].orEmpty().trim()
        if (authMode != "none") {
          val secretPresent = credId.isNotBlank() && !vault.readSecret(credId).isNullOrBlank()
          if (!secretPresent) {
            return fail("Webhook authentication '$authMode' requires a stored Keystore credential.")
          }
        }
        val rawBody = WorkflowEngine.resolveExpressions(vals["samplePayload"].orEmpty().ifBlank { "{}" }, stepContext)
        val out =
          JSONObject().apply {
            put("trigger", "webhook")
            put("method", vals["httpMethod"].orEmpty().ifBlank { "POST" })
            put("path", vals["webhookPath"].orEmpty())
            put("authentication", authMode)
            put("body", parseJsonObjectSafe(rawBody) ?: rawBody)
          }.toString(2)
        ok(out, out)
      }

      WorkflowNodeType.TRIGGER_SCHEDULE -> {
        val rawPayload = WorkflowEngine.resolveExpressions(vals["samplePayload"].orEmpty().ifBlank { "{}" }, stepContext)
        val out =
          JSONObject().apply {
            put("trigger", "schedule")
            put("cron", vals["cronExpression"].orEmpty())
            put("timezone", vals["timezone"].orEmpty().ifBlank { "UTC" })
            put("timestamp", WorkflowEngine.currentUtcIsoTimestamp())
            put("payload", parseJsonObjectSafe(rawPayload) ?: rawPayload)
          }.toString(2)
        ok(out, out)
      }

      WorkflowNodeType.TRIGGER_APP_EVENT -> {
        val provider = vals["providerKey"].orEmpty().trim()
        val credId = vals["credentialId"].orEmpty().trim()
        val secret = if (credId.isNotBlank()) vault.readSecret(credId) else null
        if (secret.isNullOrBlank()) {
          return fail("App Event Trigger for '$provider' requires a valid connected credential in Android Keystore.")
        }
        val rawPayload = WorkflowEngine.resolveExpressions(vals["samplePayload"].orEmpty().ifBlank { "{}" }, stepContext)
        val out =
          JSONObject().apply {
            put("trigger", "app_event")
            put("provider", provider)
            put("event", vals["eventType"].orEmpty())
            put("credentialId", credId)
            put("payload", parseJsonObjectSafe(rawPayload) ?: rawPayload)
          }.toString(2)
        ok(out, out)
      }

      WorkflowNodeType.TRIGGER_POLLING -> {
        val rawUrl = WorkflowEngine.resolveExpressions(vals["pollUrl"].orEmpty(), stepContext).trim()
        val credId = vals["credentialId"].orEmpty().trim()
        val linkedAccount = connectedAccounts.firstOrNull { it.connectionId == credId }
        val authType =
          if (credId.isNotBlank()) {
            if (vault.readSecret(credId).isNullOrBlank()) {
              return fail("Selected polling credential '$credId' is missing in Android Keystore.")
            }
            mapConnectionAuthType(linkedAccount?.authType ?: "bearer")
          } else {
            "none"
          }
        val headersText = parseHeadersJsonToHeaderText(vals["headers"].orEmpty(), stepContext)
        val resp =
          httpClient.executeHttpRequest(
            url = rawUrl,
            method = "GET",
            headersRaw = headersText,
            bodyPayload = "",
            authType = authType,
            secretId = credId.takeIf { it.isNotBlank() },
          )
        if (resp.succeeded) {
          ok(
            preview = "POLL GET ${resp.statusCode} (${resp.durationMs}ms)\n${resp.responseBody.take(1200)}",
            rawOut = resp.responseBody.ifBlank { """{"statusCode":${resp.statusCode}}""" },
          )
        } else {
          fail(resp.errorMessage ?: "Polling HTTP ${resp.statusCode} failed")
        }
      }

      WorkflowNodeType.ACTION_HTTP -> {
        val baseUrl = WorkflowEngine.resolveExpressions(vals["url"].orEmpty(), stepContext).trim()
        val resolvedUrl = appendQueryParamsToUrl(baseUrl, vals["queryParams"].orEmpty(), stepContext)
        val method = vals["method"].orEmpty().ifBlank { "GET" }.uppercase()
        val resolvedBody =
          if (method in listOf("POST", "PUT", "PATCH")) {
            WorkflowEngine.resolveExpressions(vals["body"].orEmpty().ifBlank { "{}" }, stepContext)
          } else {
            ""
          }
        val headersText = parseHeadersJsonToHeaderText(vals["headers"].orEmpty(), stepContext)
        val authMode = vals["authentication"].orEmpty().ifBlank { "none" }
        val credId = vals["credentialId"].orEmpty().trim()
        var authType = "none"
        var secretId: String? = null
        if (authMode == "predefined_credential") {
          val secret = if (credId.isNotBlank()) vault.readSecret(credId) else null
          if (secret.isNullOrBlank()) {
            return fail("Selected HTTP credential '$credId' is missing from Android Keystore.")
          }
          val acct = connectedAccounts.firstOrNull { it.connectionId == credId }
          authType = mapConnectionAuthType(acct?.authType ?: "bearer")
          secretId = credId
        }
        val resp =
          httpClient.executeHttpRequest(
            url = resolvedUrl,
            method = method,
            headersRaw = headersText,
            bodyPayload = resolvedBody,
            authType = authType,
            secretId = secretId,
          )
        if (resp.succeeded) {
          ok(
            preview = "HTTP $method ${resp.statusCode} (${resp.durationMs}ms)\n${resp.responseBody.take(1200)}",
            rawOut = resp.responseBody.ifBlank { """{"statusCode":${resp.statusCode}}""" },
          )
        } else {
          fail(resp.errorMessage ?: "HTTP $method ${resp.statusCode} failed")
        }
      }

      WorkflowNodeType.ACTION_APP -> {
        val provider = vals["providerKey"].orEmpty().trim()
        val credId = vals["credentialId"].orEmpty().trim()
        val operation = WorkflowEngine.resolveExpressions(vals["operation"].orEmpty(), stepContext).trim()
        val secret = if (credId.isNotBlank()) vault.readSecret(credId) else null
        if (secret.isNullOrBlank()) {
          return fail("Missing encrypted credential '$credId' for '$provider' in Android Keystore.")
        }
        if (!httpClient.isAllowedEndpointUrl(operation)) {
          return fail("App Action '$operation' must specify a valid HTTPS endpoint or local relay URL (no simulated SaaS dispatch).")
        }
        val body = WorkflowEngine.resolveExpressions(vals["body"].orEmpty().ifBlank { "{}" }, stepContext)
        val explicitMethod = node.parsedConfigObject().optString("method").trim().uppercase()
        val method =
          if (explicitMethod in setOf("GET", "POST", "PUT", "PATCH", "DELETE")) {
            explicitMethod
          } else if (body.trim() in setOf("", "{}")) {
            "GET"
          } else {
            "POST"
          }
        val idemKey = stepContext["_currentIdempotencyKey"].orEmpty().trim()
        val baseHeaders = parseHeadersJsonToHeaderText(vals["headers"].orEmpty(), stepContext)
        val headersText =
          if (idemKey.isNotEmpty() && method != "GET") {
            listOf(baseHeaders.trim(), "X-Idempotency-Key: $idemKey").filter { it.isNotEmpty() }.joinToString("\n")
          } else {
            baseHeaders
          }
        val acct = connectedAccounts.firstOrNull { it.connectionId == credId }
        val authType = mapConnectionAuthType(acct?.authType ?: "bearer")
        val resp =
          httpClient.executeHttpRequest(
            url = operation,
            method = method,
            headersRaw = headersText,
            bodyPayload = body,
            authType = authType,
            secretId = credId,
          )
        if (resp.succeeded) {
          ok(
            preview = "$provider $method ${resp.statusCode} (${resp.durationMs}ms)\n${resp.responseBody.take(1200)}",
            rawOut = resp.responseBody.ifBlank { """{"provider":"$provider","statusCode":${resp.statusCode}}""" },
          )
        } else {
          fail("$provider HTTP ${resp.statusCode}: ${resp.errorMessage ?: "Action failed"}")
        }
      }

      WorkflowNodeType.LOGIC_IF -> {
        val expr = vals["expression"].orEmpty()
        val resolvedExpr = WorkflowEngine.resolveExpressions(expr, stepContext)
        val matched = WorkflowEngine.evaluateCondition(expr, stepContext)
        val branch = if (matched) "true" else "false"
        val out =
          JSONObject().apply {
            put("matched", matched)
            put("branch", branch)
            put("expression", resolvedExpr.ifBlank { "default true" })
          }.toString(2)
        ok(out, out, branch = branch)
      }

      WorkflowNodeType.LOGIC_SWITCH -> {
        val rawFieldExpr = vals["field"].orEmpty()
        val evaluatedValue = WorkflowEngine.resolveExpressions(rawFieldExpr, stepContext).trim()
        val casesArr = runCatching { JSONArray(vals["cases"].orEmpty().ifBlank { "[]" }) }.getOrElse { JSONArray() }
        var matchedIndex = -1
        for (i in 0 until casesArr.length()) {
          val candidate = casesArr.opt(i)?.toString()?.trim().orEmpty()
          if (candidate == evaluatedValue) {
            matchedIndex = i
            break
          }
        }
        val fallbackPort = vals["fallbackPort"].orEmpty().ifBlank { "default" }
        val branch =
          when {
            matchedIndex >= 0 -> "case_$matchedIndex"
            fallbackPort == "drop" -> "__drop__"
            else -> "default"
          }
        val out =
          JSONObject().apply {
            put("matched", matchedIndex >= 0)
            put("caseIndex", matchedIndex)
            put("branch", branch)
            put("value", evaluatedValue)
          }.toString(2)
        ok(out, out, branch = branch)
      }

      WorkflowNodeType.LOGIC_MERGE -> {
        val mergeMode = vals["mergeMode"].orEmpty().ifBlank { "append" }
        val sources =
          if (incomingBranchPayloads.isNotEmpty()) incomingBranchPayloads
          else listOf("input" to (stepContext["input"] ?: "{}"))
        val outObj =
          when (mergeMode) {
            "keep_primary" -> {
              val primary = sources.firstOrNull()?.second ?: "{}"
              JSONObject().apply {
                put("mode", "keep_primary")
                put("payload", parseJsonObjectSafe(primary) ?: primary)
              }
            }
            "combine_by_key" -> {
              val joinKey = vals["joinField"].orEmpty().ifBlank { "id" }
              val combined = JSONObject()
              sources.forEach { (_, raw) ->
                parseJsonObjectSafe(raw)?.let { obj ->
                  val ks = obj.keys()
                  while (ks.hasNext()) {
                    val k = ks.next()
                    combined.put(k, obj.opt(k))
                  }
                }
              }
              JSONObject().apply {
                put("mode", "combine_by_key")
                put("joinField", joinKey)
                put("merged", combined)
              }
            }
            else -> {
              val arr = JSONArray()
              sources.forEach { (srcId, raw) ->
                arr.put(
                  JSONObject().apply {
                    put("source", srcId)
                    put("data", parseJsonObjectSafe(raw) ?: raw)
                  }
                )
              }
              JSONObject().apply {
                put("mode", "append")
                put("count", arr.length())
                put("items", arr)
              }
            }
          }
        val out = outObj.toString(2)
        ok(out, out)
      }

      WorkflowNodeType.LOGIC_LOOP -> {
        val itemsKey = vals["itemsKey"].orEmpty().ifBlank { "items" }
        val maxIterations = vals["maxIterations"].orEmpty().toIntOrNull()?.coerceIn(1, 500) ?: 50
        val batchSize = vals["batchSize"].orEmpty().toIntOrNull()?.coerceAtLeast(1) ?: 1
        val array =
          jsonArrayFromContextOrKey(itemsKey, stepContext)
            ?: return fail("Loop node could not find a JSON array at '$itemsKey'.")
        val cappedCount = array.length().coerceAtMost(maxIterations)
        val processed = JSONArray()
        for (i in 0 until cappedCount) {
          processed.put(array.opt(i))
        }
        val out =
          JSONObject().apply {
            put("itemsKey", itemsKey)
            put("totalItems", array.length())
            put("processedCount", cappedCount)
            put("batchSize", batchSize)
            put("batches", (cappedCount + batchSize - 1) / batchSize)
            put("items", processed)
          }.toString(2)
        ok(out, out)
      }

      WorkflowNodeType.LOGIC_WAIT -> {
        val resumeMode = vals["resumeMode"].orEmpty().ifBlank { "delay_ms" }
        if (resumeMode == "condition") {
          val cond = vals["resumeCondition"].orEmpty()
          val passed = WorkflowEngine.evaluateCondition(cond, stepContext)
          if (!passed) {
            return fail("Wait resume condition was not satisfied: '$cond'.")
          }
          val out = JSONObject().put("resumed", true).put("mode", "condition").put("condition", cond).toString(2)
          ok(out, out)
        } else {
          val delayMs = vals["delayMs"].orEmpty().toLongOrNull()?.coerceAtLeast(0L) ?: 0L
          val boundedDelay = delayMs.coerceAtMost(5000L)
          if (boundedDelay > 0L) delay(boundedDelay)
          val out =
            JSONObject()
              .put("resumed", true)
              .put("mode", "delay_ms")
              .put("waitedMs", boundedDelay)
              .toString(2)
          ok(out, out)
        }
      }

      WorkflowNodeType.DATA_FILTER -> {
        val predicate = vals["predicate"].orEmpty()
        val resolved = WorkflowEngine.resolveExpressions(predicate, stepContext)
        val passed = WorkflowEngine.evaluateCondition(predicate, stepContext)
        val branch = if (passed) "true" else "false"
        val out =
          JSONObject().apply {
            put("passed", passed)
            put("rejected", !passed)
            put("branch", branch)
            put("predicate", resolved.ifBlank { "default true" })
          }.toString(2)
        ok(out, out, branch = branch)
      }

      WorkflowNodeType.DATA_TRANSFORM -> {
        val rawMapping = vals["mapping"].orEmpty().ifBlank { "{}" }
        val resolvedMapping = WorkflowEngine.resolveExpressions(rawMapping, stepContext)
        val mappedObj =
          parseJsonObjectSafe(resolvedMapping)
            ?: return fail("Transform mapping must be a valid JSON object.")
        val resultObj = JSONObject()
        val keepOriginal = vals["keepOriginalFields"]?.equals("true", ignoreCase = true) ?: true
        if (keepOriginal) {
          parseJsonObjectSafe(stepContext["input"])?.let { upstream ->
            val ks = upstream.keys()
            while (ks.hasNext()) {
              val k = ks.next()
              resultObj.put(k, upstream.opt(k))
            }
          }
        }
        val mKeys = mappedObj.keys()
        while (mKeys.hasNext()) {
          val k = mKeys.next()
          resultObj.put(k, mappedObj.opt(k))
        }
        val out = resultObj.toString(2)
        ok(out, out)
      }

      WorkflowNodeType.AI_MODEL -> {
        val sysPrompt = WorkflowEngine.resolveExpressions(vals["systemPrompt"].orEmpty(), stepContext)
        val rawPrompt =
          vals["prompt"].orEmpty().ifBlank { node.configSummary }.ifBlank { node.payloadTemplate }.ifBlank { "Summarize: {{ \$json.input }}" }
        val resolvedPrompt = WorkflowEngine.resolveExpressions(rawPrompt, stepContext)
        val effectivePrompt =
          if (sysPrompt.isNotBlank()) "System: $sysPrompt\n\n$resolvedPrompt" else resolvedPrompt
        val outcome =
          AiAgentExecutionRuntime.executeStandaloneModelNode(
            modelNode = node,
            configuredModels = configuredModels,
            prompt = effectivePrompt,
            modelDelegate = modelDelegate,
          )
        if (outcome.status == ExecutionStatus.SUCCEEDED) {
          ok(outcome.outputText, outcome.outputText)
        } else {
          fail(outcome.errorMessage ?: "AI Model step failed.")
        }
      }

      WorkflowNodeType.AI_AGENT -> {
        val sysMsg = WorkflowEngine.resolveExpressions(vals["systemMessage"].orEmpty(), stepContext)
        val promptSource = vals["promptSource"].orEmpty().ifBlank { "define" }
        val effectiveAgentNode =
          if (promptSource == "trigger") {
            val triggerPrompt = stepContext["input"].orEmpty().ifBlank { "Process trigger payload." }
            node.copy(configSummary = triggerPrompt)
          } else {
            node
          }
        val contextWithSys =
          if (sysMsg.isNotBlank()) (stepContext + ("agentSystemMessage" to sysMsg)) else stepContext
        val outcome =
          AiAgentExecutionRuntime.executeAgentNode(
            agentNode = effectiveAgentNode,
            nodes = allNodes,
            connections = allConnections,
            configuredModels = configuredModels,
            mcpServers = mcpServers,
            selectedMcpToolIds = selectedMcpToolIds,
            workspaceId = workspaceId,
            userId = userId,
            contextValues = contextWithSys,
            approvalPolicy = approvalPolicy,
            approvedNodeIds = approvedNodeIds,
            modelDelegate = modelDelegate,
            toolDelegate = toolDelegate,
            enforceApprovalGate = enforceAgentApprovalGate,
          )
        if (outcome.status == ExecutionStatus.WAITING) {
          val reason = outcome.requiresApprovalReason ?: "Human approval required for AI Agent."
          val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
          return InternalStepOutcome(
            result =
              ExecutionNodeResult(
                nodeId = node.id,
                nodeLabel = node.label,
                nodeType = node.type.wireValue,
                status = ExecutionStatus.WAITING.wireValue,
                durationMs = elapsed,
                outputPreview = reason,
              ),
            rawContextOutput = "{}",
            pendingApproval =
              PendingApprovalRequest(
                id = "apr_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                executionId = executionId,
                workflowId = workflowId,
                workflowName = workflowName,
                nodeId = node.id,
                nodeLabel = node.label,
                actionSummary = outcome.approvalSummary ?: "${node.type.label}: ${node.label}",
                payloadPreview = node.payloadTemplate.take(300),
                policyReason = reason,
                status = ApprovalRequestStatus.PENDING,
              ),
          )
        }
        val modelTag = outcome.diagnostic?.let { "[${it.modelName}/${it.role.wireValue}] " }.orEmpty()
        if (outcome.status == ExecutionStatus.SUCCEEDED) {
          val textOut = modelTag + outcome.outputText
          ok(textOut, outcome.outputText)
        } else {
          fail(outcome.errorMessage ?: "AI Agent step failed.")
        }
      }

      WorkflowNodeType.MEMORY -> {
        val ns = vals["namespace"].orEmpty().ifBlank { "default" }
        val mode = vals["memoryMode"].orEmpty().ifBlank { "read_write" }
        val limit = vals["retrievalLimit"].orEmpty().toIntOrNull()?.coerceIn(1, 200) ?: 10
        val retentionDays = vals["retentionDays"].orEmpty().toIntOrNull()?.coerceIn(1, 365) ?: 30
        val incomingText = stepContext["input"]?.trim().orEmpty()
        if (mode == "read_write" && incomingText.isNotBlank() && incomingText != "{}") {
          AgentMemoryStore.appendEntry(workspaceId, userId, ns, mode, incomingText.take(400))
        }
        val entries = AgentMemoryStore.readEntries(workspaceId, userId, ns, limit, retentionDays)
        val entriesArr = JSONArray()
        entries.forEach { e ->
          entriesArr.put(
            JSONObject().apply {
              put("text", e.text)
              put("createdAtEpochMs", e.createdAtEpochMs)
            }
          )
        }
        val out =
          JSONObject().apply {
            put("namespace", ns)
            put("memoryMode", mode)
            put("entryCount", entries.size)
            put("entries", entriesArr)
          }.toString(2)
        ok(out, out)
      }

      WorkflowNodeType.MCP_TOOL -> {
        val serverId = vals["mcpServerId"].orEmpty().trim()
        val toolName = WorkflowEngine.resolveExpressions(vals["toolName"].orEmpty(), stepContext).trim()
        val server =
          mcpServers.firstOrNull { it.serverId == serverId }
            ?: return fail("MCP server '$serverId' not found in workspace.")
        if (selectedMcpToolIds.isNotEmpty()) {
          val compoundId = "$serverId::$toolName"
          if (compoundId !in selectedMcpToolIds && toolName !in selectedMcpToolIds) {
            return fail("MCP tool '$toolName' is disabled in tool permissions.")
          }
        }
        val argsRaw = WorkflowEngine.resolveExpressions(vals["argumentsJson"].orEmpty().ifBlank { "{}" }, stepContext)
        val argsObj =
          parseJsonObjectSafe(argsRaw)
            ?: return fail("MCP Tool Arguments must be valid JSON object.")
        val argsMap = buildMap<String, Any> {
          val keys = argsObj.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            argsObj.opt(k)?.let { put(k, it) }
          }
        }
        val callRes = toolDelegate.callMcpTool(server, toolName, argsMap, snapshot.settings.timeoutMs)
        if (callRes.ok && !callRes.isError) {
          val textOut = callRes.output.orEmpty().ifBlank { """{"tool":"$toolName","ok":true}""" }
          ok(textOut, textOut)
        } else {
          fail(callRes.errorMessage ?: "MCP tool '$toolName' failed.")
        }
      }

      WorkflowNodeType.CUSTOM_CODE -> {
        val mode = vals["executionMode"].orEmpty().ifBlank { "json_template" }
        val script = vals["expressionScript"].orEmpty().trim()
        val outputKey = vals["outputKey"].orEmpty().ifBlank { "result" }
        if (mode == "expression_eval") {
          val resultBool = WorkflowEngine.evaluateCondition(script, stepContext)
          val out = JSONObject().put(outputKey, resultBool).put("mode", mode).toString(2)
          ok(out, out)
        } else {
          val resolved = WorkflowEngine.resolveExpressions(script, stepContext)
          val parsedObj = parseJsonObjectSafe(resolved)
          val out =
            if (parsedObj != null) {
              parsedObj.toString(2)
            } else {
              JSONObject().put(outputKey, resolved).toString(2)
            }
          ok(out, out)
        }
      }

      WorkflowNodeType.SUB_WORKFLOW -> {
        if (subWorkflowDepth >= 3) {
          return fail("Sub-workflow recursion depth limit (3) exceeded.")
        }
        val targetWfId = vals["targetWorkflowId"].orEmpty().trim()
        val targetDoc =
          availableWorkflows.firstOrNull { it.workflowId == targetWfId }
            ?: return fail("Target workflow '$targetWfId' not found.")
        val childNodes = targetDoc.parsedNodes()
        val childConnections = targetDoc.parsedConnections()
        if (childNodes.isEmpty()) {
          return fail("Target sub-workflow '${targetDoc.name}' has no nodes.")
        }
        val passInput = vals["passInputPayload"]?.equals("true", ignoreCase = true) ?: true
        val overridesRaw = WorkflowEngine.resolveExpressions(vals["inputOverrides"].orEmpty().ifBlank { "{}" }, stepContext)
        val childInitCtx = mutableMapOf<String, String>()
        if (passInput && !stepContext["input"].isNullOrBlank()) {
          childInitCtx["input"] = stepContext["input"].orEmpty()
        }
        parseJsonObjectSafe(overridesRaw)?.let { ov ->
          if (ov.length() > 0) childInitCtx["input"] = ov.toString()
          val ks = ov.keys()
          while (ks.hasNext()) {
            val k = ks.next()
            childInitCtx[k] = ov.opt(k)?.toString().orEmpty()
          }
        }
        val subRes =
          runWorkflowTestPreviewWithApproval(
            userId = userId,
            workflow = targetDoc,
            nodes = childNodes,
            connections = childConnections,
            policy = approvalPolicy,
            approvedNodeIds = approvedNodeIds,
            mcpServers = mcpServers,
            selectedMcpToolIds = selectedMcpToolIds,
            connectedAccounts = connectedAccounts,
            availableWorkflows = availableWorkflows,
            subWorkflowDepth = subWorkflowDepth + 1,
            initialContextValues = childInitCtx,
          )
        val subOutcome =
          subRes.getOrElse { err ->
            return fail(err.localizedMessage ?: "Sub-workflow invocation failed.")
          }
        if (subOutcome.execution.parsedStatus() == ExecutionStatus.FAILED) {
          return fail(subOutcome.execution.errorSummary ?: "Sub-workflow '${targetDoc.name}' failed.")
        }
        val out =
          JSONObject().apply {
            put("subWorkflowId", targetDoc.workflowId)
            put("subWorkflowName", targetDoc.name)
            put("executionId", subOutcome.execution.executionId)
            put("status", subOutcome.execution.status)
            put("stepsExecuted", subOutcome.execution.parsedNodeResults().size)
          }.toString(2)
        ok(out, out)
      }

      WorkflowNodeType.ERROR_HANDLER -> {
        val handlerMode = vals["handlerMode"].orEmpty().ifBlank { "catch_and_recover" }
        val summary = WorkflowEngine.resolveExpressions(vals["actionSummary"].orEmpty(), stepContext)
        if (handlerMode == "approval_gate") {
          val out =
            JSONObject().apply {
              put("handlerMode", "approval_gate")
              put("riskLevel", vals["riskLevel"].orEmpty().ifBlank { "medium" })
              put("actionSummary", summary)
              put("gateStatus", "passed")
            }.toString(2)
          ok(out, out)
        } else {
          val fallbackRaw = WorkflowEngine.resolveExpressions(vals["fallbackPayload"].orEmpty().ifBlank { "{\"recovered\":true}" }, stepContext)
          val fallbackObj = parseJsonObjectSafe(fallbackRaw) ?: JSONObject().put("recovered", true)
          fallbackObj.put("handlerMode", "catch_and_recover")
          fallbackObj.put("actionSummary", summary)
          val out = fallbackObj.toString(2)
          ok(out, out)
        }
      }
    }
  }

  suspend fun runSingleNodeTestPreview(
    node: WorkflowNode,
    sampleInputJson: String = "{}",
    allNodes: List<WorkflowNode> = listOf(node),
    allConnections: List<WorkflowConnection> = emptyList(),
    workspaceId: String = "ws_default",
    userId: String = "local_sandbox",
    mcpServers: List<McpServerConnection> = offlineMcpServers.value,
    selectedMcpToolIds: Set<String> = emptySet(),
    connectedAccounts: List<ConnectedAccount> = offlineConnections.value,
    availableWorkflows: List<WorkflowDocument> = offlineWorkflows.value,
  ): SingleNodeTestResult {
    val contextValues = buildInitialContextValues(sampleInputJson)
    val configuredModels = loadConfiguredAiModels()
    val modelDelegate =
      ProductionAiAgentModelDelegate(
        aiModelService = aiModelService,
        configuredModelsProvider = { configuredModels },
        fallbackPromptRunner = { m, sys, p, temp -> aiExecutor.runPrompt(m, sys, p, temp) },
      )
    val toolDelegate = createToolDelegate(userId, mcpServers)
    val outcome =
      executeConfiguredNodeStep(
        node = node,
        contextValues = contextValues,
        allNodes = allNodes,
        allConnections = allConnections,
        workspaceId = workspaceId,
        userId = userId,
        executionId = "single_${node.id}",
        workflowId = "single_node_test",
        workflowName = node.label,
        mcpServers = mcpServers,
        selectedMcpToolIds = selectedMcpToolIds,
        connectedAccounts = connectedAccounts,
        availableWorkflows = availableWorkflows,
        configuredModels = configuredModels,
        modelDelegate = modelDelegate,
        toolDelegate = toolDelegate,
        approvalPolicy = ApprovalPolicyConfig(mode = com.example.domain.model.ApprovalMode.AUTO, pauseOnMutations = false),
        approvedNodeIds = setOf(node.id),
        enforceAgentApprovalGate = false,
        subWorkflowDepth = 0,
      )
    val ok = outcome.result.status == ExecutionStatus.SUCCEEDED.wireValue
    return SingleNodeTestResult(
      succeeded = ok,
      outputPreview = outcome.result.outputPreview,
      durationMs = outcome.result.durationMs,
      errorMessage = if (ok) null else outcome.result.errorMessage,
    )
  }

  suspend fun runWorkflowTestPreviewWithApproval(
    userId: String,
    workflow: WorkflowDocument,
    nodes: List<WorkflowNode>,
    connections: List<WorkflowConnection>,
    policy: ApprovalPolicyConfig = ApprovalPolicyConfig(),
    approvedNodeIds: Set<String> = emptySet(),
    mcpServers: List<McpServerConnection> = offlineMcpServers.value,
    selectedMcpToolIds: Set<String> = emptySet(),
    connectedAccounts: List<ConnectedAccount> = offlineConnections.value,
    availableWorkflows: List<WorkflowDocument> = offlineWorkflows.value,
    subWorkflowDepth: Int = 0,
    initialContextValues: Map<String, String> = emptyMap(),
    priorCompletedOutputs: Map<String, String> = emptyMap(),
    priorIdempotencyKeys: Set<String> = emptySet(),
    onStepProgress: (suspend (ExecutionNodeResult, String, String) -> Unit)? = null,
  ): Result<WorkflowTestRunOutcome> {
    val ordered = WorkflowEngine.topologicalOrder(nodes, connections)
    val execId = "exec_${UUID.randomUUID().toString().replace("-", "").take(14)}"
    val startedAt = System.currentTimeMillis()
    val stepResults = mutableListOf<ExecutionNodeResult>()
    val contextValues =
      buildInitialContextValues(
        sampleInputJson = initialContextValues["input"] ?: "{}",
        extra = initialContextValues + mapOf("workflowName" to workflow.name, "workflowId" to workflow.workflowId),
      )
    val incomingFlowByTarget =
      connections.filter { !it.parsedConnectionType().isAiResource }.groupBy { it.targetId }
    val outgoingResourceBySource =
      connections.filter { it.parsedConnectionType().isAiResource }.groupBy { it.sourceId }
    val activeEdgeIds = mutableSetOf<String>()
    val nodeRawOutputs = mutableMapOf<String, String>()
    val configuredModels = loadConfiguredAiModels()
    val modelDelegate =
      ProductionAiAgentModelDelegate(
        aiModelService = aiModelService,
        configuredModelsProvider = { configuredModels },
        fallbackPromptRunner = { m, sys, p, temp -> aiExecutor.runPrompt(m, sys, p, temp) },
      )
    val toolDelegate = createToolDelegate(userId, mcpServers)
    var failureSummary: String? = null
    var pendingApproval: PendingApprovalRequest? = null

    for (node in ordered) {
      if (!node.enabled) continue

      val incomingFlow = incomingFlowByTarget[node.id].orEmpty()
      val isPureAiResourceProvider =
        node.type.isAiResourceNode && incomingFlow.isEmpty() && outgoingResourceBySource[node.id].orEmpty().isNotEmpty()
      if (isPureAiResourceProvider) {
        continue
      }

      if (!node.type.isTrigger && incomingFlow.isNotEmpty() && incomingFlow.none { it.id in activeEdgeIds }) {
        continue
      }

      val stepIdempotencyKey =
        node.parsedConfigObject().optString("idempotencyKey").trim().ifBlank { "${workflow.workflowId}_${node.id}" }

      // Idempotent resume: never duplicate an already-completed external step or side effect on retry/approval resume.
      val priorRaw = priorCompletedOutputs[node.id]
      if (priorRaw != null || stepIdempotencyKey in priorIdempotencyKeys) {
        val cachedOut = priorRaw ?: "{}"
        val restoredOutcome =
          ExecutionNodeResult(
            nodeId = node.id,
            nodeLabel = node.label,
            nodeType = node.type.wireValue,
            status = ExecutionStatus.SUCCEEDED.wireValue,
            durationMs = 0L,
            outputPreview = cachedOut.take(1200),
          )
        stepResults += restoredOutcome
        nodeRawOutputs[node.id] = cachedOut
        contextValues[node.id] = cachedOut
        contextValues["input"] = cachedOut
        parseJsonObjectSafe(cachedOut)?.let { outObj ->
          val ks = outObj.keys()
          while (ks.hasNext()) {
            val k = ks.next()
            contextValues[k] = outObj.opt(k)?.toString().orEmpty()
          }
        }
        onStepProgress?.invoke(restoredOutcome, cachedOut, stepIdempotencyKey)
        connections.filter { it.sourceId == node.id && !it.parsedConnectionType().isAiResource && it.enabled }
          .filterNot { it.branchLabel.equals("error", ignoreCase = true) || it.effectiveSourcePort.equals("error", ignoreCase = true) }
          .forEach { activeEdgeIds += it.id }
        continue
      }

      if (node.type != WorkflowNodeType.AI_AGENT && node.id !in approvedNodeIds) {
        when (val decision = WorkflowEngine.evaluateApprovalDecision(node, policy, contextValues)) {
          is ApprovalCheckOutcome.RequiresHumanApproval -> {
            val waitingResult =
              ExecutionNodeResult(
                nodeId = node.id,
                nodeLabel = node.label,
                nodeType = node.type.wireValue,
                status = ExecutionStatus.WAITING.wireValue,
                durationMs = 0L,
                outputPreview = decision.reason,
              )
            stepResults += waitingResult
            pendingApproval =
              PendingApprovalRequest(
                id = "apr_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                executionId = execId,
                workflowId = workflow.workflowId,
                workflowName = workflow.name,
                nodeId = node.id,
                nodeLabel = node.label,
                actionSummary = "${node.type.label}: ${node.configSummary.ifBlank { node.endpointOrExpression }}",
                payloadPreview = node.payloadTemplate.take(300),
                policyReason = decision.reason,
                status = ApprovalRequestStatus.PENDING,
              )
            onStepProgress?.invoke(waitingResult, "{}", stepIdempotencyKey)
            break
          }
          is ApprovalCheckOutcome.AutoApproved -> Unit
        }
      }

      val branchInputs =
        incomingFlow
          .filter { it.id in activeEdgeIds }
          .map { it.sourceId to (nodeRawOutputs[it.sourceId] ?: "{}") }

      contextValues["_currentIdempotencyKey"] = stepIdempotencyKey

      val stepOutcome =
        executeConfiguredNodeStep(
          node = node,
          contextValues = contextValues,
          allNodes = nodes,
          allConnections = connections,
          workspaceId = workflow.workspaceId,
          userId = userId,
          executionId = execId,
          workflowId = workflow.workflowId,
          workflowName = workflow.name,
          mcpServers = mcpServers,
          selectedMcpToolIds = selectedMcpToolIds,
          connectedAccounts = connectedAccounts,
          availableWorkflows = availableWorkflows,
          configuredModels = configuredModels,
          modelDelegate = modelDelegate,
          toolDelegate = toolDelegate,
          approvalPolicy = policy,
          approvedNodeIds = approvedNodeIds,
          enforceAgentApprovalGate = true,
          subWorkflowDepth = subWorkflowDepth,
          incomingBranchPayloads = branchInputs,
        )

      if (stepOutcome.pendingApproval != null) {
        stepResults += stepOutcome.result
        pendingApproval = stepOutcome.pendingApproval
        onStepProgress?.invoke(stepOutcome.result, "{}", stepIdempotencyKey)
        break
      }

      val outcome = stepOutcome.result
      stepResults += outcome
      nodeRawOutputs[node.id] = stepOutcome.rawContextOutput
      contextValues[node.id] = stepOutcome.rawContextOutput
      contextValues["input"] = stepOutcome.rawContextOutput
      parseJsonObjectSafe(stepOutcome.rawContextOutput)?.let { outObj ->
        val ks = outObj.keys()
        while (ks.hasNext()) {
          val k = ks.next()
          contextValues[k] = outObj.opt(k)?.toString().orEmpty()
        }
      }
      onStepProgress?.invoke(outcome, stepOutcome.rawContextOutput, stepIdempotencyKey)

      val outgoing = connections.filter { it.sourceId == node.id && !it.parsedConnectionType().isAiResource && it.enabled }
      if (outcome.status == ExecutionStatus.FAILED.wireValue) {
        val errorEdges = outgoing.filter { it.branchLabel.equals("error", ignoreCase = true) || it.effectiveSourcePort.equals("error", ignoreCase = true) }
        when {
          stepOutcome.errorBehaviorApplied == "fail" && errorEdges.isEmpty() -> {
            failureSummary = outcome.errorMessage ?: "Step '${node.label}' failed."
            break
          }
          errorEdges.isNotEmpty() -> {
            errorEdges.forEach { activeEdgeIds += it.id }
          }
          stepOutcome.errorBehaviorApplied == "fallback" -> {
            // No error edge connected on fallback behavior -> halt cleanly
            failureSummary = outcome.errorMessage ?: "Step '${node.label}' failed."
            break
          }
          else -> {
            failureSummary = outcome.errorMessage ?: "Step '${node.label}' failed."
            break
          }
        }
      } else if (stepOutcome.selectedBranch != "__drop__") {
        val selected = stepOutcome.selectedBranch
        outgoing.forEach { edge ->
          val branch = edge.effectiveSourcePort.ifBlank { edge.branchLabel }.lowercase()
          val matches =
            when {
              selected != null -> branch == selected.lowercase() || (selected == "main" && branch == "main")
              branch == "error" -> false
              else -> true
            }
          if (matches) activeEdgeIds += edge.id
        }
      }
    }

    val totalDuration = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
    val finalStatus =
      when {
        pendingApproval != null -> ExecutionStatus.WAITING
        failureSummary == null -> ExecutionStatus.SUCCEEDED
        else -> ExecutionStatus.FAILED
      }
    val saved =
      recordExecution(
        userId = userId,
        executionId = execId,
        workspaceId = workflow.workspaceId,
        workflowId = workflow.workflowId,
        workflowName = workflow.name,
        triggerType = workflow.triggerType,
        status = finalStatus,
        mode = ExecutionMode.TEST_PREVIEW,
        durationMs = totalDuration,
        errorSummary = pendingApproval?.policyReason ?: failureSummary,
        nodeResults = stepResults,
      )

    if (failureSummary != null) {
      localDao.upsertNotification(
        NotificationAlertEntity(
          id = "notif_$execId",
          userId = userId,
          title = "Execution failed: ${workflow.name}",
          message = failureSummary.take(220),
          severity = "error",
          targetRoute = "execution/$execId",
          createdAtEpochMs = System.currentTimeMillis(),
          unread = true,
        )
      )
    } else if (pendingApproval != null) {
      localDao.upsertNotification(
        NotificationAlertEntity(
          id = "notif_apr_$execId",
          userId = userId,
          title = "Approval required: ${workflow.name}",
          message = pendingApproval.policyReason.take(220),
          severity = "warning",
          targetRoute = "approvals",
          createdAtEpochMs = System.currentTimeMillis(),
          unread = true,
        )
      )
    }

    return saved.map { WorkflowTestRunOutcome(execution = it, pendingApproval = pendingApproval) }
  }

  suspend fun runWorkflowTestPreview(
    userId: String,
    workflow: WorkflowDocument,
    nodes: List<WorkflowNode>,
    connections: List<WorkflowConnection>,
  ): Result<WorkflowExecution> =
    runWorkflowTestPreviewWithApproval(
      userId = userId,
      workflow = workflow,
      nodes = nodes,
      connections = connections,
      policy = ApprovalPolicyConfig(mode = com.example.domain.model.ApprovalMode.AUTO, autoApproveReadOnly = true, pauseOnMutations = false, autoApproveTrustedHttps = true),
      approvedNodeIds = nodes.map { it.id }.toSet(),
    ).map { it.execution }

  suspend fun syncWorkspaceIfSignedIn(
    backendUrl: String,
    workspaceId: String,
  ): Result<BackendHealthSnapshot> {
    val activeUser = auth?.currentUser
      ?: return Result.failure(IllegalStateException("Running in Guest/Local mode. Sign in to enable cloud sync."))
    if (backendUrl.isBlank()) {
      return Result.success(
        BackendHealthSnapshot(
          reachable = true,
          status = "firestore_synced",
          storageDetail = "Firebase Firestore (${activeUser.uid.take(8)})",
          redisDetail = "in_app",
          temporalDetail = "ready",
        )
      )
    }
    val idToken =
      runCatching { activeUser.getIdToken(false).await()?.token }.getOrNull()
        ?: return Result.failure(IllegalStateException("Could not obtain Bearer ID token for signed-in operator."))
    val backendClient = LwflowBackendClient()
    val res =
      backendClient.getJson(
        baseUrl = backendUrl,
        apiPath = "/health/ready",
        bearerToken = idToken,
        workspaceId = workspaceId,
      )
    return if (res.ok) {
      Result.success(
        BackendHealthSnapshot(
          reachable = true,
          status = "synced",
          storageDetail = "lwflow-backend",
          redisDetail = "connected",
          temporalDetail = "ready",
        )
      )
    } else {
      Result.failure(IllegalStateException(res.errorMessage ?: "Backend sync HTTP ${res.statusCode}"))
    }
  }

  private suspend fun recordExecution(
    userId: String,
    executionId: String,
    workspaceId: String,
    workflowId: String,
    workflowName: String,
    triggerType: String,
    status: ExecutionStatus,
    mode: ExecutionMode,
    durationMs: Long,
    errorSummary: String?,
    nodeResults: List<ExecutionNodeResult>,
  ): Result<WorkflowExecution> {
    val resultMaps = nodeResults.take(50).map { it.toFirestoreMap() }
    val now = Timestamp.now()
    val model =
      WorkflowExecution(
        executionId = executionId,
        workspaceId = workspaceId,
        workflowId = workflowId,
        workflowName = workflowName.take(120),
        triggerType = triggerType.take(40),
        status = status.wireValue,
        mode = mode.wireValue,
        durationMs = durationMs.coerceIn(0L, 86_400_000L),
        errorSummary = errorSummary?.take(500),
        nodeResults = resultMaps,
        startedAt = now,
        finishedAt = now,
        createdAt = now,
      )

    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      offlineExecutions.value = listOf(model) + offlineExecutions.value
      return Result.success(model)
    }

    val path = "users/$userId/executions/$executionId"
    return try {
      val uid = requireUserId(userId)
      val payload =
        mapOf(
            "executionId" to executionId,
            "workspaceId" to workspaceId,
            "workflowId" to workflowId.take(128),
            "workflowName" to workflowName.take(120),
            "triggerType" to triggerType.take(40),
            "status" to status.wireValue,
            "mode" to mode.wireValue,
            "durationMs" to durationMs.coerceIn(0L, 86_400_000L),
            "errorSummary" to errorSummary?.take(500),
            "nodeResults" to resultMaps,
            "startedAt" to FieldValue.serverTimestamp(),
            "finishedAt" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp(),
          )
          .filterValues { it != null }
      firestore.collection("users").document(uid).collection("executions").document(executionId)
        .set(payload)
        .await()
      Result.success(model)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteAllWorkspaceCloudData(userId: String): Result<Unit> {
    vault.clearAllSecrets()
    localDao.clearCachedWorkflows(userId)
    localDao.clearNotificationsForUser(userId)
    val firestore = db
    if (firestore == null || !isCloudSessionActive(userId)) {
      offlineWorkspaces.value =
        listOf(
          Workspace(
            workspaceId = "ws_default",
            name = "Primary Workspace",
            slug = "primary-workspace",
            role = "owner",
            environmentLabel = "sandbox",
          )
        )
      offlineWorkflows.value = emptyList()
      offlineConnections.value = emptyList()
      offlineMcpServers.value = emptyList()
      offlineCustomIntegrations.value = emptyList()
      offlineAgents.value = emptyList()
      offlineExecutions.value = emptyList()
      return Result.success(Unit)
    }
    return try {
      val uid = requireUserId(userId)
      val userDoc = firestore.collection("users").document(uid)
      val subcollections =
        listOf("workflows", "connections", "mcpServers", "customIntegrations", "aiAgents", "executions", "workspaces")
      for (sub in subcollections) {
        val docs = userDoc.collection(sub).get().await().documents
        docs.chunked(400).forEach { chunk ->
          val batch = firestore.batch()
          chunk.forEach { batch.delete(it.reference) }
          batch.commit().await()
        }
      }
      userDoc.delete().await()
      auth?.currentUser?.takeIf { it.uid == uid }?.let { ensureOperatorAndDefaultWorkspace(it) }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "users/$userId")
      Result.failure(e)
    }
  }

  private fun handleStreamError(
    error: Throwable,
    op: OperationType,
    path: String,
    expectedUid: String,
  ): Nothing {
    val firestoreError =
      generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val exceptionToLog = firestoreError ?: (error as? Exception)
    if (exceptionToLog != null && auth?.currentUser?.uid == expectedUid) {
      handleFirestoreError(exceptionToLog, op, path)
    }
    throw error
  }

  // ============================================================================
  // AI Chat History Repository Methods
  // ============================================================================

  suspend fun saveChatConversation(
    userId: String,
    workspaceId: String,
    conversationId: String?,
    title: String,
    isArchived: Boolean? = null,
    isPinned: Boolean? = null,
    createdAtEpochMs: Long? = null,
    updatedAtEpochMs: Long? = null,
  ): Result<String> {
    val now = updatedAtEpochMs ?: System.currentTimeMillis()
    val id = conversationId?.takeIf { it.isNotBlank() } ?: "chat_${UUID.randomUUID().toString().replace("-", "").take(14)}"
    val existing = localDao.getChatConversation(id)
    val entity =
      AiChatConversationEntity(
        conversationId = id,
        userId = userId,
        workspaceId = workspaceId,
        title = title.trim().ifBlank { existing?.title ?: "New Chat" }.take(120),
        isArchived = isArchived ?: existing?.isArchived ?: false,
        isPinned = isPinned ?: existing?.isPinned ?: false,
        createdAtEpochMs = existing?.createdAtEpochMs ?: createdAtEpochMs ?: now,
        updatedAtEpochMs = now,
      )
    return try {
      localDao.upsertChatConversation(entity)
      Result.success(id)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun getChatConversation(conversationId: String): AiChatConversation? =
    localDao.getChatConversation(conversationId = conversationId)?.let { AiChatConversation.fromEntity(it) }

  fun observeActiveChatConversations(userId: String, workspaceId: String): Flow<List<AiChatConversation>> =
    localDao.observeActiveChatConversations(userId, workspaceId)
      .map { rows -> rows.map { AiChatConversation.fromEntity(it.conversation, it.messageCount) } }

  fun observeArchivedChatConversations(userId: String, workspaceId: String): Flow<List<AiChatConversation>> =
    localDao.observeArchivedChatConversations(userId, workspaceId)
      .map { rows -> rows.map { AiChatConversation.fromEntity(it.conversation, it.messageCount) } }

  fun searchChatConversations(userId: String, workspaceId: String, query: String): Flow<List<AiChatConversation>> =
    localDao.searchChatConversations(userId, workspaceId, "%$query%")
      .map { rows -> rows.map { AiChatConversation.fromEntity(it.conversation, it.messageCount) } }

  suspend fun saveChatMessage(
    conversationId: String,
    isUser: Boolean,
    text: String,
    attachments: List<String> = emptyList(),
    proposalJson: String? = null,
    isError: Boolean = false,
    messageId: String? = null,
    timestampEpochMs: Long? = null,
    taskId: String? = null,
    cardType: String? = null,
    cardPayloadJson: String? = null,
  ): Result<String> {
    val now = timestampEpochMs ?: System.currentTimeMillis()
    val id = messageId?.takeIf { it.isNotBlank() } ?: "msg_${UUID.randomUUID().toString().replace("-", "").take(14)}"
    val entity =
      AiChatMessageEntity(
        messageId = id,
        conversationId = conversationId,
        isUser = isUser,
        text = text,
        attachments = attachments.joinToString(","),
        proposalJson = proposalJson,
        isError = isError,
        timestamp = now,
        taskId = taskId,
        cardType = cardType,
        cardPayloadJson = cardPayloadJson,
      )
    return try {
      localDao.upsertChatMessage(entity)
      localDao.touchChatConversationUpdatedAt(conversationId, now)
      Result.success(id)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun upsertChatMessages(messages: List<AiChatMessage>) {
    if (messages.isEmpty()) return
    localDao.upsertChatMessages(messages.map { it.toEntity() })
  }

  suspend fun getChatMessages(conversationId: String): List<AiChatMessage> =
    localDao.observeChatMessages(conversationId).first().map { AiChatMessage.fromEntity(it) }

  suspend fun saveChatTask(
    userId: String,
    workspaceId: String,
    task: com.example.domain.model.ChatOrchestrationTask,
  ): Result<Unit> =
    try {
      localDao.upsertChatTask(
        com.example.data.local.AiChatTaskEntity(
          taskId = task.taskId,
          conversationId = task.conversationId,
          userId = userId,
          workspaceId = workspaceId,
          status = task.status.wireValue,
          cardType = task.cardType.wireValue,
          taskJson = task.toJsonString(),
          workflowId = task.workflowId,
          executionId = task.executionId,
          pendingApprovalId = task.pendingApprovalId,
          createdAtEpochMs = task.createdAtEpochMs,
          updatedAtEpochMs = task.updatedAtEpochMs,
        )
      )
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(e)
    }

  suspend fun getChatTask(taskId: String): com.example.domain.model.ChatOrchestrationTask? =
    localDao.getChatTask(taskId)?.let { com.example.domain.model.ChatOrchestrationTask.fromJsonStringOrNull(it.taskJson) }

  suspend fun getChatTaskByApprovalId(approvalId: String): com.example.domain.model.ChatOrchestrationTask? =
    localDao.getChatTaskByApprovalId(approvalId)?.let { com.example.domain.model.ChatOrchestrationTask.fromJsonStringOrNull(it.taskJson) }

  suspend fun getChatTasksForConversation(conversationId: String): List<com.example.domain.model.ChatOrchestrationTask> =
    localDao.observeChatTasksForConversation(conversationId).first()
      .mapNotNull { com.example.domain.model.ChatOrchestrationTask.fromJsonStringOrNull(it.taskJson) }

  suspend fun getLatestPendingChatTask(userId: String, workspaceId: String): com.example.domain.model.ChatOrchestrationTask? =
    localDao.getPendingChatTasks(userId, workspaceId)
      .firstOrNull()
      ?.let { com.example.domain.model.ChatOrchestrationTask.fromJsonStringOrNull(it.taskJson) }

  suspend fun archiveChatConversation(conversationId: String) =
    localDao.archiveChatConversation(conversationId)

  suspend fun unarchiveChatConversation(conversationId: String) =
    localDao.unarchiveChatConversation(conversationId)

  suspend fun pinChatConversation(conversationId: String) =
    localDao.pinChatConversation(conversationId)

  suspend fun unpinChatConversation(conversationId: String) =
    localDao.unpinChatConversation(conversationId)

  suspend fun renameChatConversation(conversationId: String, title: String) {
    val clean = title.trim().take(120)
    if (clean.isNotEmpty()) {
      localDao.renameChatConversation(conversationId, clean)
    }
  }

  suspend fun deleteChatConversation(conversationId: String) {
    localDao.deleteChatTasksForConversation(conversationId)
    localDao.deleteChatConversation(conversationId)
  }

  // ============================================================================
  // AI Workflow History Repository Methods
  // ============================================================================

  suspend fun saveWorkflowConversation(
    userId: String,
    workspaceId: String,
    conversationId: String?,
    title: String,
    isArchived: Boolean? = null,
    isPinned: Boolean? = null,
    createdAtEpochMs: Long? = null,
    updatedAtEpochMs: Long? = null,
  ): Result<String> {
    val now = updatedAtEpochMs ?: System.currentTimeMillis()
    val id = conversationId?.takeIf { it.isNotBlank() } ?: "wf_${UUID.randomUUID().toString().replace("-", "").take(14)}"
    val existing = localDao.getWorkflowConversation(id)
    val entity =
      AiWorkflowConversationEntity(
        conversationId = id,
        userId = userId,
        workspaceId = workspaceId,
        title = title.trim().ifBlank { existing?.title ?: "New Workflow" }.take(120),
        isArchived = isArchived ?: existing?.isArchived ?: false,
        isPinned = isPinned ?: existing?.isPinned ?: false,
        createdAtEpochMs = existing?.createdAtEpochMs ?: createdAtEpochMs ?: now,
        updatedAtEpochMs = now,
      )
    return try {
      localDao.upsertWorkflowConversation(entity)
      Result.success(id)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun getWorkflowConversation(conversationId: String): AiWorkflowConversation? =
    localDao.getWorkflowConversation(conversationId)?.let { AiWorkflowConversation.fromEntity(it) }

  fun observeActiveWorkflowConversations(userId: String, workspaceId: String): Flow<List<AiWorkflowConversation>> =
    localDao.observeActiveWorkflowConversations(userId, workspaceId)
      .map { rows -> rows.map { AiWorkflowConversation.fromEntity(it.conversation, it.messageCount, it.versionCount) } }

  fun observeArchivedWorkflowConversations(userId: String, workspaceId: String): Flow<List<AiWorkflowConversation>> =
    localDao.observeArchivedWorkflowConversations(userId, workspaceId)
      .map { rows -> rows.map { AiWorkflowConversation.fromEntity(it.conversation, it.messageCount, it.versionCount) } }

  fun searchWorkflowConversations(userId: String, workspaceId: String, query: String): Flow<List<AiWorkflowConversation>> =
    localDao.searchWorkflowConversations(userId, workspaceId, "%$query%")
      .map { rows -> rows.map { AiWorkflowConversation.fromEntity(it.conversation, it.messageCount, it.versionCount) } }

  suspend fun saveWorkflowMessage(
    conversationId: String,
    isUser: Boolean,
    text: String,
    proposalJson: String? = null,
    modelUsed: String? = null,
    messageId: String? = null,
    timestampEpochMs: Long? = null,
  ): Result<String> {
    val now = timestampEpochMs ?: System.currentTimeMillis()
    val id = messageId?.takeIf { it.isNotBlank() } ?: "wf_msg_${UUID.randomUUID().toString().replace("-", "").take(14)}"
    val entity =
      AiWorkflowMessageEntity(
        messageId = id,
        conversationId = conversationId,
        isUser = isUser,
        text = text,
        proposalJson = proposalJson,
        modelUsed = modelUsed,
        timestamp = now,
      )
    return try {
      localDao.upsertWorkflowMessage(entity)
      localDao.touchWorkflowConversationUpdatedAt(conversationId, now)
      Result.success(id)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun getWorkflowMessages(conversationId: String): List<AiWorkflowMessage> =
    localDao.observeWorkflowMessages(conversationId).first().map { AiWorkflowMessage.fromEntity(it) }

  suspend fun archiveWorkflowConversation(conversationId: String) =
    localDao.archiveWorkflowConversation(conversationId)

  suspend fun unarchiveWorkflowConversation(conversationId: String) =
    localDao.unarchiveWorkflowConversation(conversationId)

  suspend fun pinWorkflowConversation(conversationId: String) =
    localDao.pinWorkflowConversation(conversationId)

  suspend fun unpinWorkflowConversation(conversationId: String) =
    localDao.unpinWorkflowConversation(conversationId)

  suspend fun renameWorkflowConversation(conversationId: String, title: String) {
    val clean = title.trim().take(120)
    if (clean.isNotEmpty()) {
      localDao.renameWorkflowConversation(conversationId, clean)
    }
  }

  suspend fun deleteWorkflowConversation(conversationId: String) =
    localDao.deleteWorkflowConversation(conversationId)

  suspend fun saveWorkflowVersion(
    conversationId: String,
    version: Int,
    workflowName: String,
    workflowJson: String,
    promptUsed: String,
    modelUsed: String,
    versionId: String? = null,
  ): Result<String> {
    val now = System.currentTimeMillis()
    val id = versionId?.takeIf { it.isNotBlank() } ?: "wf_ver_${UUID.randomUUID().toString().replace("-", "").take(14)}"
    val entity =
      AiWorkflowVersionEntity(
        versionId = id,
        conversationId = conversationId,
        version = version,
        workflowName = workflowName,
        workflowJson = workflowJson,
        promptUsed = promptUsed,
        modelUsed = modelUsed,
        createdAtEpochMs = now,
      )
    return try {
      localDao.upsertWorkflowVersion(entity)
      localDao.touchWorkflowConversationUpdatedAt(conversationId, now)
      Result.success(id)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun getWorkflowVersions(conversationId: String): List<AiWorkflowVersion> =
    localDao.observeWorkflowVersions(conversationId).first().map { AiWorkflowVersion.fromEntity(it) }

  /**
   * Executes a single App Plugin HTTPS call directly on behalf of AI Chat without creating,
   * saving, or executing any workflow document or workflow node graph.
   */
  suspend fun executeDirectChatPluginCall(
    pluginId: String,
    credentialId: String,
    method: String,
    endpointUrl: String,
    bodyPayload: String = "{}",
    headersRaw: String = "",
    idempotencyKey: String = "",
    connectedAccounts: List<ConnectedAccount> = emptyList(),
  ): DirectPluginCallResult {
    val cleanPlugin = pluginId.trim()
    val cleanCredId = credentialId.trim()
    val cleanUrl = endpointUrl.trim()
    val normalizedMethod =
      method.trim().uppercase().takeIf { it in setOf("GET", "POST", "PUT", "PATCH", "DELETE") }
        ?: if (bodyPayload.trim() in setOf("", "{}")) "GET" else "POST"

    val secret = if (cleanCredId.isNotBlank()) vault.readSecret(cleanCredId) else null
    if (secret.isNullOrBlank()) {
      return DirectPluginCallResult(
        pluginId = cleanPlugin,
        method = normalizedMethod,
        endpointUrl = cleanUrl,
        statusCode = 0,
        durationMs = 0L,
        succeeded = false,
        sanitizedBody = "",
        errorMessage = "Missing encrypted credential '$cleanCredId' for '$cleanPlugin' in Android Keystore. Reconnect this App Plugin first.",
      )
    }

    val unresolvedPlaceholder = Regex("\\{\\{\\s*([^}]+?)\\s*\\}\\}").find(cleanUrl)?.groupValues?.getOrNull(1)
    if (!unresolvedPlaceholder.isNullOrBlank()) {
      return DirectPluginCallResult(
        pluginId = cleanPlugin,
        method = normalizedMethod,
        endpointUrl = cleanUrl,
        statusCode = 0,
        durationMs = 0L,
        succeeded = false,
        sanitizedBody = "",
        errorMessage = "Missing required endpoint parameter '$unresolvedPlaceholder' for '$cleanPlugin'. Provide that value in chat to run the call.",
      )
    }

    if (!httpClient.isAllowedEndpointUrl(cleanUrl)) {
      return DirectPluginCallResult(
        pluginId = cleanPlugin,
        method = normalizedMethod,
        endpointUrl = cleanUrl,
        statusCode = 0,
        durationMs = 0L,
        succeeded = false,
        sanitizedBody = "",
        errorMessage = "Plugin endpoint '$cleanUrl' must be a valid HTTPS URL (no simulated App Plugin responses).",
      )
    }

    val finalHeaders =
      if (idempotencyKey.isNotBlank() && normalizedMethod != "GET") {
        listOf(headersRaw.trim(), "X-Idempotency-Key: ${idempotencyKey.trim()}")
          .filter { it.isNotEmpty() }
          .joinToString("\n")
      } else {
        headersRaw.trim()
      }

    val acct =
      connectedAccounts.firstOrNull {
        it.connectionId.equals(cleanCredId, ignoreCase = true) ||
          it.integrationId.equals(cleanPlugin, ignoreCase = true)
      }
    val authType = mapConnectionAuthType(acct?.authType ?: "bearer")

    val resp =
      httpClient.executeHttpRequest(
        url = cleanUrl,
        method = normalizedMethod,
        headersRaw = finalHeaders,
        bodyPayload = if (normalizedMethod == "GET") "" else bodyPayload,
        authType = authType,
        secretId = cleanCredId,
      )

    val safeBody = SecretSanitizer.sanitizeText(resp.responseBody)
    val safeErr =
      if (resp.succeeded) {
        null
      } else {
        SecretSanitizer.sanitizeText(
          "$cleanPlugin HTTP ${resp.statusCode}: ${resp.errorMessage ?: "Plugin request failed"}"
        )
      }

    return DirectPluginCallResult(
      pluginId = cleanPlugin,
      method = normalizedMethod,
      endpointUrl = cleanUrl,
      statusCode = resp.statusCode,
      durationMs = resp.durationMs,
      succeeded = resp.succeeded,
      sanitizedBody = safeBody,
      errorMessage = safeErr,
    )
  }
}

data class DirectPluginCallResult(
  val pluginId: String,
  val method: String,
  val endpointUrl: String,
  val statusCode: Int,
  val durationMs: Long,
  val succeeded: Boolean,
  val sanitizedBody: String,
  val errorMessage: String?,
)


