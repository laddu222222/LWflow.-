package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppFontChoice
import com.example.data.local.ConnectivityObserver
import com.example.data.local.LwflowLocalDao
import com.example.data.local.RecentSearchEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.AutomationRepository
import com.example.data.remote.McpDiscoveryResult
import com.example.domain.engine.AiConversationMessage
import com.example.domain.engine.AiErrorDiagnosis
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.engine.EnhancedPromptResult
import com.example.domain.engine.GeneratedWorkflowProposal
import com.example.domain.engine.WorkflowEngine
import com.example.domain.model.AiAgentConfig
import com.example.domain.model.AiProviderType
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.CustomIntegration
import com.example.domain.model.DashboardMetrics
import com.example.domain.model.HttpExecutionPreview
import com.example.domain.model.McpServerConnection
import com.example.domain.model.ThemePreference
import com.example.domain.model.UiState
import com.example.domain.model.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import com.example.domain.model.WorkflowConnection
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowExecution
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowStatus
import com.example.domain.model.WorkflowValidationResult
import com.example.domain.model.Workspace
import com.example.domain.model.WorkspaceNotification
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class WorkspaceDashboardSnapshot(
  val profile: UserProfile?,
  val workspaces: List<Workspace>,
  val activeWorkspace: Workspace,
  val workflows: List<WorkflowDocument>,
  val connections: List<ConnectedAccount>,
  val mcpServers: List<McpServerConnection>,
  val customIntegrations: List<CustomIntegration>,
  val aiAgents: List<AiAgentConfig>,
  val executions: List<WorkflowExecution>,
  val notifications: List<WorkspaceNotification>,
  val metrics: DashboardMetrics,
  val isOnline: Boolean,
  val isCloudBacked: Boolean,
)

data class WorkflowGraphSnapshot(
  val nodes: List<WorkflowNode>,
  val connections: List<WorkflowConnection>,
)

data class WorkflowEditorState(
  val workflowId: String? = null,
  val workspaceId: String = "ws_default",
  val name: String = "Untitled Workflow",
  val description: String = "",
  val status: WorkflowStatus = WorkflowStatus.DRAFT,
  val version: Int = 1,
  val nodes: List<WorkflowNode> = emptyList(),
  val connections: List<WorkflowConnection> = emptyList(),
  val selectedNodeId: String? = null,
  val validationResult: WorkflowValidationResult? = null,
  val isDirty: Boolean = false,
  val isSaving: Boolean = false,
  val isTesting: Boolean = false,
  val undoStack: List<WorkflowGraphSnapshot> = emptyList(),
  val redoStack: List<WorkflowGraphSnapshot> = emptyList(),
)

data class HttpTestUiState(
  val isRunning: Boolean = false,
  val preview: HttpExecutionPreview? = null,
)

data class AiTestUiState(
  val isRunning: Boolean = false,
  val agentId: String? = null,
  val outputText: String? = null,
  val errorText: String? = null,
)

private data class WorkspaceCoreStreams(
  val profile: UserProfile?,
  val workspaces: List<Workspace>,
  val workflows: List<WorkflowDocument>,
  val connections: List<ConnectedAccount>,
  val mcpServers: List<McpServerConnection>,
)

private data class WorkspaceSecondaryStreams(
  val customIntegrations: List<CustomIntegration>,
  val aiAgents: List<AiAgentConfig>,
  val executions: List<WorkflowExecution>,
  val notifications: List<WorkspaceNotification>,
  val isOnline: Boolean,
)

class LwflowViewModel(
  private val appContext: Context,
  private val repository: AutomationRepository,
  private val localDao: LwflowLocalDao,
  private val preferences: UserPreferencesDataStore,
  connectivityObserver: ConnectivityObserver,
  private val currentUserId: String,
  private val currentUser: FirebaseUser?,
) : ViewModel() {

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  private val _selectedOfflineWorkspaceId = MutableStateFlow("ws_default")

  private val _editorState = MutableStateFlow(WorkflowEditorState())
  val editorState: StateFlow<WorkflowEditorState> = _editorState.asStateFlow()

  private val _isCreatingStarter = MutableStateFlow(false)
  val isCreatingStarter: StateFlow<Boolean> = _isCreatingStarter.asStateFlow()

  private val _chromeHttpTestState = MutableStateFlow(HttpTestUiState())
  val chromeHttpTestState: StateFlow<HttpTestUiState> = _chromeHttpTestState.asStateFlow()

  private val _customHttpTestState = MutableStateFlow(HttpTestUiState())
  val customHttpTestState: StateFlow<HttpTestUiState> = _customHttpTestState.asStateFlow()

  private val _isSyncingMcp = MutableStateFlow(false)
  val isSyncingMcp: StateFlow<Boolean> = _isSyncingMcp.asStateFlow()

  private val _syncingMcpServerId = MutableStateFlow<String?>(null)
  val syncingMcpServerId: StateFlow<String?> = _syncingMcpServerId.asStateFlow()

  private val _isConnectingIntegration = MutableStateFlow(false)
  val isConnectingIntegration: StateFlow<Boolean> = _isConnectingIntegration.asStateFlow()

  private val _isSavingCustomConnector = MutableStateFlow(false)
  val isSavingCustomConnector: StateFlow<Boolean> = _isSavingCustomConnector.asStateFlow()

  private val _isSavingAiAgent = MutableStateFlow(false)
  val isSavingAiAgent: StateFlow<Boolean> = _isSavingAiAgent.asStateFlow()

  private val _lastMcpDiscovery = MutableStateFlow<McpDiscoveryResult?>(null)
  val lastMcpDiscovery: StateFlow<McpDiscoveryResult?> = _lastMcpDiscovery.asStateFlow()

  private val _aiTestState = MutableStateFlow(AiTestUiState())
  val aiTestState: StateFlow<AiTestUiState> = _aiTestState.asStateFlow()

  private val _aiConversation =
    MutableStateFlow<List<AiConversationMessage>>(
      listOf(
        AiConversationMessage(
          isUser = false,
          text = "Welcome to LWflow AI Workflow Creator. Describe any task, trigger, or app integration in everyday language, and I will generate a complete, validated visual automation for your workspace.",
        )
      )
    )
  val aiConversation: StateFlow<List<AiConversationMessage>> = _aiConversation.asStateFlow()

  private val _enhancedPrompt = MutableStateFlow<EnhancedPromptResult?>(null)
  val enhancedPrompt: StateFlow<EnhancedPromptResult?> = _enhancedPrompt.asStateFlow()

  private val _isGeneratingWorkflow = MutableStateFlow(false)
  val isGeneratingWorkflow: StateFlow<Boolean> = _isGeneratingWorkflow.asStateFlow()

  private val _isEnhancingPrompt = MutableStateFlow(false)
  val isEnhancingPrompt: StateFlow<Boolean> = _isEnhancingPrompt.asStateFlow()

  private val _aiErrorDiagnosis = MutableStateFlow<AiErrorDiagnosis?>(null)
  val aiErrorDiagnosis: StateFlow<AiErrorDiagnosis?> = _aiErrorDiagnosis.asStateFlow()

  private val _isDiagnosingError = MutableStateFlow(false)
  val isDiagnosingError: StateFlow<Boolean> = _isDiagnosingError.asStateFlow()

  val recentSearches: StateFlow<List<String>> =
    localDao.observeRecentSearches()
      .map { rows -> rows.map { it.query } }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val themePreference: StateFlow<ThemePreference> =
    preferences.themePreference.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000L),
      ThemePreference.SYSTEM,
    )

  val themePresetId: StateFlow<String> =
    preferences.themePresetId.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000L),
      "signature_lwflow",
    )

  val fontChoice: StateFlow<AppFontChoice> =
    preferences.fontChoice.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000L),
      AppFontChoice.PLUS_JAKARTA_SANS,
    )

  val cornerRadiusDp: StateFlow<Int> =
    preferences.cornerRadiusDp.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000L),
      14,
    )

  val favoriteWorkflowIds: StateFlow<Set<String>> =
    preferences.favoriteWorkflowIds.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000L),
      emptySet(),
    )

  val activeEnvironment: StateFlow<String> =
    preferences.activeEnvironment.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000L),
      "sandbox",
    )

  val workflowFolders: StateFlow<Map<String, String>> =
    preferences.workflowFoldersRaw
      .map { raw ->
        try {
          val obj = JSONObject(raw)
          buildMap {
            obj.keys().forEach { k -> put(k, obj.optString(k)) }
          }
        } catch (_: Exception) {
          emptyMap()
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

  val envVariables: StateFlow<Map<String, String>> =
    preferences.envVariablesRaw
      .map { raw ->
        try {
          val obj = JSONObject(raw)
          buildMap {
            obj.keys().forEach { k -> put(k, obj.optString(k)) }
          }
        } catch (_: Exception) {
          emptyMap()
        }
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

  val notificationsEnabled: StateFlow<Boolean> =
    preferences.notificationsEnabled.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000L),
      true,
    )

  val failureAlertsEnabled: StateFlow<Boolean> =
    preferences.failureAlertsEnabled.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000L),
      true,
    )

  private val primaryStreams: Flow<WorkspaceCoreStreams> =
    combine(
      repository.observeUserProfile(currentUserId),
      repository.observeWorkspaces(currentUserId),
      repository.observeWorkflows(currentUserId),
      repository.observeConnections(currentUserId),
      repository.observeMcpServers(currentUserId),
    ) { profile, workspaces, workflows, connections, mcpServers ->
      WorkspaceCoreStreams(profile, workspaces, workflows, connections, mcpServers)
    }

  private val secondaryStreams: Flow<WorkspaceSecondaryStreams> =
    combine(
      repository.observeCustomIntegrations(currentUserId),
      repository.observeAiAgents(currentUserId),
      repository.observeExecutions(currentUserId),
      repository.observeNotifications(currentUserId),
      connectivityObserver.isOnline,
    ) { customIntegrations, aiAgents, executions, notifications, isOnline ->
      WorkspaceSecondaryStreams(customIntegrations, aiAgents, executions, notifications, isOnline)
    }

  val dashboardState: StateFlow<UiState<WorkspaceDashboardSnapshot>> =
    combine(
        primaryStreams,
        secondaryStreams,
        _selectedOfflineWorkspaceId,
      ) { primary, secondary, offlineWsId ->
        val fallbackWs =
          Workspace(
            workspaceId = "ws_default",
            name = "Primary Workspace",
            slug = "primary-workspace",
            role = "owner",
            environmentLabel = if (repository.isCloudBacked) "production" else "sandbox",
          )
        val workspaces = primary.workspaces.ifEmpty { listOf(fallbackWs) }
        val desiredWsId =
          if (repository.isCloudBacked) {
            primary.profile?.activeWorkspaceId?.takeIf { it.isNotBlank() } ?: "ws_default"
          } else {
            offlineWsId
          }
        val activeWs =
          workspaces.firstOrNull { it.workspaceId == desiredWsId } ?: workspaces.first()

        val wsId = activeWs.workspaceId
        val wsWorkflows = primary.workflows.filter { it.workspaceId == wsId }
        val wsConnections = primary.connections.filter { it.workspaceId == wsId }
        val wsMcp = primary.mcpServers.filter { it.workspaceId == wsId }
        val wsCustom = secondary.customIntegrations.filter { it.workspaceId == wsId }
        val wsAgents = secondary.aiAgents.filter { it.workspaceId == wsId }
        val wsExecutions = secondary.executions.filter { it.workspaceId == wsId }

        val metrics =
          WorkflowEngine.computeMetrics(
            workflows = wsWorkflows,
            executions = wsExecutions,
            connections = wsConnections,
            mcpServers = wsMcp,
          )

        UiState.Success(
          WorkspaceDashboardSnapshot(
            profile = primary.profile,
            workspaces = workspaces,
            activeWorkspace = activeWs,
            workflows = wsWorkflows,
            connections = wsConnections,
            mcpServers = wsMcp,
            customIntegrations = wsCustom,
            aiAgents = wsAgents,
            executions = wsExecutions,
            notifications = secondary.notifications,
            metrics = metrics,
            isOnline = secondary.isOnline,
            isCloudBacked = repository.isCloudBacked,
          )
        ) as UiState<WorkspaceDashboardSnapshot>
      }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        emit(UiState.Error(rootError.message ?: "Unable to load workspace automation data."))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  init {
    if (currentUser != null) {
      viewModelScope.launch {
        repository.ensureOperatorAndDefaultWorkspace(currentUser)
      }
    }
  }

  fun dismissSnackbar() {
    _snackbarMessage.value = null
  }

  fun showMessage(message: String) {
    _snackbarMessage.value = message
  }

  fun saveSearchHistory(query: String) {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return
    viewModelScope.launch {
      localDao.upsertRecentSearch(
        RecentSearchEntity(query = trimmed, searchedAtEpochMs = System.currentTimeMillis())
      )
    }
  }

  fun setThemePreference(preference: ThemePreference) {
    viewModelScope.launch { preferences.setThemePreference(preference) }
  }

  fun setThemePresetId(presetId: String) {
    viewModelScope.launch { preferences.setThemePresetId(presetId) }
  }

  fun setFontChoice(choice: AppFontChoice) {
    viewModelScope.launch { preferences.setFontChoice(choice) }
  }

  fun setCornerRadiusDp(dp: Int) {
    viewModelScope.launch { preferences.setCornerRadiusDp(dp) }
  }

  fun resetThemeDefaults() {
    viewModelScope.launch {
      preferences.resetThemeDefaults()
      _snackbarMessage.value = "Theme restored to Signature LWflow default"
    }
  }

  fun toggleFavoriteWorkflow(workflowId: String) {
    viewModelScope.launch { preferences.toggleFavoriteWorkflow(workflowId) }
  }

  fun assignWorkflowFolder(workflowId: String, folderName: String) {
    viewModelScope.launch {
      val current = workflowFolders.value.toMutableMap()
      if (folderName.isBlank()) current.remove(workflowId) else current[workflowId] = folderName.trim()
      val json = JSONObject()
      current.forEach { (k, v) -> json.put(k, v) }
      preferences.saveWorkflowFoldersRaw(json.toString())
      _snackbarMessage.value =
        if (folderName.isBlank()) "Removed folder assignment"
        else "Moved workflow to '${folderName.trim()}'"
    }
  }

  fun setActiveEnvironment(env: String) {
    viewModelScope.launch {
      preferences.setActiveEnvironment(env)
      _snackbarMessage.value = "Environment switched to ${env.uppercase()}"
    }
  }

  fun upsertEnvVariable(key: String, value: String) {
    val cleanKey = key.trim()
    if (cleanKey.isBlank()) return
    viewModelScope.launch {
      val current = envVariables.value.toMutableMap()
      current[cleanKey] = value
      val json = JSONObject()
      current.forEach { (k, v) -> json.put(k, v) }
      preferences.saveEnvVariablesRaw(json.toString())
      _snackbarMessage.value = "Saved variable $cleanKey"
    }
  }

  fun removeEnvVariable(key: String) {
    viewModelScope.launch {
      val current = envVariables.value.toMutableMap()
      current.remove(key)
      val json = JSONObject()
      current.forEach { (k, v) -> json.put(k, v) }
      preferences.saveEnvVariablesRaw(json.toString())
    }
  }

  fun setNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch { preferences.setNotificationsEnabled(enabled) }
  }

  fun setFailureAlertsEnabled(enabled: Boolean) {
    viewModelScope.launch { preferences.setFailureAlertsEnabled(enabled) }
  }

  fun markAllNotificationsRead() {
    viewModelScope.launch { repository.markAllNotificationsRead(currentUserId) }
  }

  fun createWorkspace(name: String, environmentLabel: String) {
    viewModelScope.launch {
      val result = repository.createWorkspace(currentUserId, name, environmentLabel)
      result.fold(
        onSuccess = { wsId ->
          if (!repository.isCloudBacked) _selectedOfflineWorkspaceId.value = wsId
          _snackbarMessage.value = "Workspace '$name' created"
        },
        onFailure = { err ->
          _snackbarMessage.value = err.localizedMessage ?: "Failed to create workspace"
        },
      )
    }
  }

  fun switchWorkspace(workspaceId: String) {
    viewModelScope.launch {
      if (!repository.isCloudBacked) {
        _selectedOfflineWorkspaceId.value = workspaceId
      } else {
        repository.switchWorkspace(currentUserId, workspaceId)
      }
      _snackbarMessage.value = "Switched workspace"
    }
  }

  // ---- Workflow Editor State & Graph Mutation ----

  fun openNewWorkflowEditor(
    workspaceId: String,
    starterName: String = "New Automation Workflow",
    starterDescription: String = "",
    starterNodes: List<WorkflowNode>? = null,
    starterConnections: List<WorkflowConnection>? = null,
  ) {
    val defaultTrigger =
      WorkflowNode(
        id = "node_${UUID.randomUUID().toString().replace("-", "").take(8)}",
        type = WorkflowNodeType.TRIGGER_MANUAL,
        label = "Manual Trigger",
        configSummary = "Starts when triggered manually or via Test Run",
        posX = 80f,
        posY = 120f,
      )
    val nodes = starterNodes ?: listOf(defaultTrigger)
    val edges = starterConnections ?: emptyList()
    _editorState.value =
      WorkflowEditorState(
        workflowId = null,
        workspaceId = workspaceId,
        name = starterName,
        description = starterDescription,
        status = WorkflowStatus.DRAFT,
        version = 1,
        nodes = nodes,
        connections = edges,
        selectedNodeId = nodes.firstOrNull()?.id,
        validationResult = WorkflowEngine.validateWorkflow(nodes, edges),
        isDirty = false,
      )
  }

  fun openExistingWorkflowEditor(workflow: WorkflowDocument) {
    val parsedNodes = workflow.parsedNodes()
    val parsedEdges = workflow.parsedConnections()
    _editorState.value =
      WorkflowEditorState(
        workflowId = workflow.workflowId,
        workspaceId = workflow.workspaceId,
        name = workflow.name,
        description = workflow.description.orEmpty(),
        status = workflow.parsedStatus(),
        version = workflow.version,
        nodes = parsedNodes,
        connections = parsedEdges,
        selectedNodeId = parsedNodes.firstOrNull()?.id,
        validationResult = WorkflowEngine.validateWorkflow(parsedNodes, parsedEdges),
        isDirty = false,
      )
  }

  fun updateEditorMetadata(name: String, description: String) {
    _editorState.update { state ->
      state.copy(name = name, description = description, isDirty = true)
    }
  }

  fun selectEditorNode(nodeId: String?) {
    _editorState.update { it.copy(selectedNodeId = nodeId) }
  }

  fun addEditorNode(
    type: WorkflowNodeType,
    label: String,
    integrationId: String = "",
    configSummary: String = "",
    endpointOrExpression: String = "",
    payloadTemplate: String = "{}",
    connectFromNodeId: String? = null,
  ) {
    _editorState.update { state ->
      val prev = WorkflowGraphSnapshot(state.nodes, state.connections)
      val idx = state.nodes.size
      val newNodeId = "node_${UUID.randomUUID().toString().replace("-", "").take(8)}"
      val col = idx % 3
      val row = idx / 3
      val newNode =
        WorkflowNode(
          id = newNodeId,
          type = type,
          label = label.ifBlank { type.label },
          integrationId = integrationId,
          configSummary = configSummary,
          endpointOrExpression = endpointOrExpression,
          payloadTemplate = payloadTemplate.ifBlank { "{}" },
          posX = 80f + col * 240f,
          posY = 120f + row * 170f,
        )
      val sourceId = connectFromNodeId ?: state.selectedNodeId ?: state.nodes.lastOrNull()?.id
      val newEdges =
        if (sourceId != null && state.nodes.any { it.id == sourceId } && !type.isTrigger) {
          state.connections +
            WorkflowConnection(
              id = "edge_${UUID.randomUUID().toString().replace("-", "").take(8)}",
              sourceId = sourceId,
              targetId = newNodeId,
              branchLabel = "main",
            )
        } else {
          state.connections
        }
      val nextNodes = state.nodes + newNode
      state.copy(
        nodes = nextNodes,
        connections = newEdges,
        selectedNodeId = newNodeId,
        validationResult = WorkflowEngine.validateWorkflow(nextNodes, newEdges),
        isDirty = true,
        undoStack = (state.undoStack + prev).takeLast(20),
        redoStack = emptyList(),
      )
    }
  }

  fun updateEditorNode(updated: WorkflowNode) {
    _editorState.update { state ->
      val prev = WorkflowGraphSnapshot(state.nodes, state.connections)
      val nextNodes = state.nodes.map { if (it.id == updated.id) updated else it }
      state.copy(
        nodes = nextNodes,
        validationResult = WorkflowEngine.validateWorkflow(nextNodes, state.connections),
        isDirty = true,
        undoStack = (state.undoStack + prev).takeLast(20),
        redoStack = emptyList(),
      )
    }
  }

  fun updateEditorNodePosition(nodeId: String, posX: Float, posY: Float) {
    _editorState.update { state ->
      val existing = state.nodes.firstOrNull { it.id == nodeId } ?: return@update state
      val clampedX = posX.coerceIn(0f, 3000f)
      val clampedY = posY.coerceIn(0f, 3000f)
      if (existing.posX == clampedX && existing.posY == clampedY) return@update state
      val prev = WorkflowGraphSnapshot(state.nodes, state.connections)
      val nextNodes = state.nodes.map { if (it.id == nodeId) it.copy(posX = clampedX, posY = clampedY) else it }
      state.copy(
        nodes = nextNodes,
        isDirty = true,
        undoStack = (state.undoStack + prev).takeLast(20),
        redoStack = emptyList(),
      )
    }
  }

  fun deleteEditorNode(nodeId: String) {
    _editorState.update { state ->
      val prev = WorkflowGraphSnapshot(state.nodes, state.connections)
      val nextNodes = state.nodes.filterNot { it.id == nodeId }
      val nextEdges = state.connections.filterNot { it.sourceId == nodeId || it.targetId == nodeId }
      state.copy(
        nodes = nextNodes,
        connections = nextEdges,
        selectedNodeId = if (state.selectedNodeId == nodeId) nextNodes.firstOrNull()?.id else state.selectedNodeId,
        validationResult = WorkflowEngine.validateWorkflow(nextNodes, nextEdges),
        isDirty = true,
        undoStack = (state.undoStack + prev).takeLast(20),
        redoStack = emptyList(),
      )
    }
  }

  fun addEditorConnection(sourceId: String, targetId: String, branchLabel: String = "main") {
    if (sourceId == targetId) {
      _snackbarMessage.value = "Cannot connect a node to itself"
      return
    }
    _editorState.update { state ->
      if (state.connections.any { it.sourceId == sourceId && it.targetId == targetId }) {
        return@update state
      }
      val prev = WorkflowGraphSnapshot(state.nodes, state.connections)
      val nextEdges =
        state.connections +
          WorkflowConnection(
            id = "edge_${UUID.randomUUID().toString().replace("-", "").take(8)}",
            sourceId = sourceId,
            targetId = targetId,
            branchLabel = branchLabel.ifBlank { "main" },
          )
      state.copy(
        connections = nextEdges,
        validationResult = WorkflowEngine.validateWorkflow(state.nodes, nextEdges),
        isDirty = true,
        undoStack = (state.undoStack + prev).takeLast(20),
        redoStack = emptyList(),
      )
    }
  }

  fun removeEditorConnection(connectionId: String) {
    _editorState.update { state ->
      val prev = WorkflowGraphSnapshot(state.nodes, state.connections)
      val nextEdges = state.connections.filterNot { it.id == connectionId }
      state.copy(
        connections = nextEdges,
        validationResult = WorkflowEngine.validateWorkflow(state.nodes, nextEdges),
        isDirty = true,
        undoStack = (state.undoStack + prev).takeLast(20),
        redoStack = emptyList(),
      )
    }
  }

  fun undoEditor() {
    _editorState.update { state ->
      val last = state.undoStack.lastOrNull() ?: return@update state
      val current = WorkflowGraphSnapshot(state.nodes, state.connections)
      val validSelection =
        state.selectedNodeId?.takeIf { id -> last.nodes.any { it.id == id } }
          ?: last.nodes.firstOrNull()?.id
      state.copy(
        nodes = last.nodes,
        connections = last.connections,
        selectedNodeId = validSelection,
        validationResult = WorkflowEngine.validateWorkflow(last.nodes, last.connections),
        isDirty = true,
        undoStack = state.undoStack.dropLast(1),
        redoStack = (state.redoStack + current).takeLast(20),
      )
    }
  }

  fun redoEditor() {
    _editorState.update { state ->
      val next = state.redoStack.lastOrNull() ?: return@update state
      val current = WorkflowGraphSnapshot(state.nodes, state.connections)
      val validSelection =
        state.selectedNodeId?.takeIf { id -> next.nodes.any { it.id == id } }
          ?: next.nodes.firstOrNull()?.id
      state.copy(
        nodes = next.nodes,
        connections = next.connections,
        selectedNodeId = validSelection,
        validationResult = WorkflowEngine.validateWorkflow(next.nodes, next.connections),
        isDirty = true,
        undoStack = (state.undoStack + current).takeLast(20),
        redoStack = state.redoStack.dropLast(1),
      )
    }
  }

  fun validateCurrentWorkflow(): WorkflowValidationResult {
    val state = _editorState.value
    val result = WorkflowEngine.validateWorkflow(state.nodes, state.connections)
    _editorState.update { it.copy(validationResult = result) }
    _snackbarMessage.value =
      if (result.passed) "Validation passed (${state.nodes.size} nodes)"
      else "${result.issues.count { it.isBlocking }} blocking issue(s) found"
    return result
  }

  fun saveCurrentWorkflow(targetStatus: WorkflowStatus? = null, onSaved: (String) -> Unit = {}) {
    val current = _editorState.value
    if (current.isSaving) return
    val cleanName = current.name.trim()
    if (cleanName.isEmpty()) {
      _snackbarMessage.value = "Workflow name is required before saving"
      return
    }
    val statusToSave = targetStatus ?: current.status
    val validation = WorkflowEngine.validateWorkflow(current.nodes, current.connections)
    if (statusToSave == WorkflowStatus.ACTIVE && !validation.passed) {
      _editorState.update { it.copy(validationResult = validation) }
      _snackbarMessage.value = "Fix blocking validation errors before activating"
      return
    }
    viewModelScope.launch {
      _editorState.update { it.copy(isSaving = true) }
      val result =
        repository.saveWorkflow(
          userId = currentUserId,
          workspaceId = current.workspaceId,
          existingWorkflowId = current.workflowId,
          name = cleanName,
          description = current.description,
          status = statusToSave,
          nodes = current.nodes,
          connections = current.connections,
          currentVersion = current.version,
        )
      result.fold(
        onSuccess = { wfId ->
          _editorState.update { latest ->
            val modifiedDuringSave =
              latest.nodes != current.nodes ||
                latest.connections != current.connections ||
                latest.name.trim() != cleanName ||
                latest.description != current.description
            latest.copy(
              workflowId = wfId,
              status = statusToSave,
              version = if (current.workflowId == null) 1 else current.version + 1,
              isDirty = modifiedDuringSave,
              isSaving = false,
              validationResult = if (modifiedDuringSave) latest.validationResult else validation,
            )
          }
          _snackbarMessage.value = "Workflow saved (${statusToSave.label})"
          onSaved(wfId)
        },
        onFailure = { err ->
          _editorState.update { it.copy(isSaving = false) }
          _snackbarMessage.value = err.localizedMessage ?: "Failed to save workflow"
        },
      )
    }
  }

  fun runCurrentWorkflowTestPreview(onExecutionCreated: (String) -> Unit) {
    val current = _editorState.value
    if (current.isTesting) return
    val validation = WorkflowEngine.validateWorkflow(current.nodes, current.connections)
    _editorState.update { it.copy(validationResult = validation) }
    if (!validation.passed) {
      _snackbarMessage.value = "Fix blocking errors before running a test preview"
      return
    }
    viewModelScope.launch {
      _editorState.update { it.copy(isTesting = true) }
      val wfDoc =
        WorkflowDocument(
          workflowId = current.workflowId ?: "wf_preview",
          workspaceId = current.workspaceId,
          name = current.name.ifBlank { "Untitled Workflow" },
          description = current.description,
          status = current.status.wireValue,
          triggerType = current.nodes.firstOrNull { it.type.isTrigger }?.type?.wireValue ?: "trigger_manual",
          nodeCount = current.nodes.size,
        )
      val result =
        repository.runWorkflowTestPreview(
          userId = currentUserId,
          workflow = wfDoc,
          nodes = current.nodes,
          connections = current.connections,
        )
      _editorState.update { it.copy(isTesting = false) }
      result.fold(
        onSuccess = { exec ->
          _snackbarMessage.value = "Test preview ${exec.parsedStatus().label.lowercase()}"
          onExecutionCreated(exec.executionId)
        },
        onFailure = { err ->
          _snackbarMessage.value = err.localizedMessage ?: "Test preview failed"
        },
      )
    }
  }

  // ---- Workflow List Actions ----

  fun createStarterWorkflow(
    workspaceId: String,
    name: String,
    description: String,
    nodes: List<WorkflowNode>,
    connections: List<WorkflowConnection>,
    onCreated: (WorkflowDocument) -> Unit,
  ) {
    if (_isCreatingStarter.value) return
    viewModelScope.launch {
      _isCreatingStarter.value = true
      val result =
        repository.saveWorkflow(
          userId = currentUserId,
          workspaceId = workspaceId,
          existingWorkflowId = null,
          name = name,
          description = description,
          status = WorkflowStatus.DRAFT,
          nodes = nodes,
          connections = connections,
        )
      _isCreatingStarter.value = false
      result.fold(
        onSuccess = { wfId ->
          val doc =
            WorkflowDocument(
              workflowId = wfId,
              workspaceId = workspaceId,
              name = name,
              description = description,
              status = WorkflowStatus.DRAFT.wireValue,
              version = 1,
              triggerType = nodes.firstOrNull { it.type.isTrigger }?.type?.wireValue ?: "trigger_manual",
              nodeCount = nodes.size,
              nodes = nodes.map { it.toFirestoreMap() },
              connections = connections.map { it.toFirestoreMap() },
            )
          _snackbarMessage.value = "Created '$name'"
          onCreated(doc)
        },
        onFailure = { err ->
          _snackbarMessage.value = err.localizedMessage ?: "Failed to create workflow"
        },
      )
    }
  }

  fun toggleWorkflowStatus(workflow: WorkflowDocument) {
    val nextStatus =
      if (workflow.parsedStatus() == WorkflowStatus.ACTIVE) WorkflowStatus.INACTIVE
      else WorkflowStatus.ACTIVE
    if (nextStatus == WorkflowStatus.ACTIVE) {
      val validation = WorkflowEngine.validateWorkflow(workflow.parsedNodes(), workflow.parsedConnections())
      if (!validation.passed) {
        val count = validation.issues.count { it.isBlocking }
        _snackbarMessage.value = "Fix $count blocking validation error(s) in Editor before activating"
        return
      }
    }
    viewModelScope.launch {
      val res = repository.updateWorkflowStatus(currentUserId, workflow.workflowId, nextStatus)
      _snackbarMessage.value =
        if (res.isSuccess) "${workflow.name} is now ${nextStatus.label}"
        else res.exceptionOrNull()?.localizedMessage ?: "Status update failed"
    }
  }

  fun archiveWorkflow(workflow: WorkflowDocument) {
    if (workflow.parsedStatus() == WorkflowStatus.ARCHIVED) return
    viewModelScope.launch {
      val res = repository.updateWorkflowStatus(currentUserId, workflow.workflowId, WorkflowStatus.ARCHIVED)
      _snackbarMessage.value =
        if (res.isSuccess) "Archived '${workflow.name}'"
        else res.exceptionOrNull()?.localizedMessage ?: "Archive failed"
    }
  }

  fun restoreWorkflow(workflow: WorkflowDocument) {
    viewModelScope.launch {
      val res = repository.updateWorkflowStatus(currentUserId, workflow.workflowId, WorkflowStatus.DRAFT)
      _snackbarMessage.value =
        if (res.isSuccess) "Restored '${workflow.name}' to Draft"
        else res.exceptionOrNull()?.localizedMessage ?: "Restore failed"
    }
  }

  fun duplicateWorkflow(workflow: WorkflowDocument) {
    viewModelScope.launch {
      val res =
        repository.saveWorkflow(
          userId = currentUserId,
          workspaceId = workflow.workspaceId,
          existingWorkflowId = null,
          name = "${workflow.name} (Copy)",
          description = workflow.description.orEmpty(),
          status = WorkflowStatus.DRAFT,
          nodes = workflow.parsedNodes(),
          connections = workflow.parsedConnections(),
        )
      _snackbarMessage.value =
        if (res.isSuccess) "Duplicated '${workflow.name}'"
        else res.exceptionOrNull()?.localizedMessage ?: "Duplicate failed"
    }
  }

  fun deleteWorkflow(workflowId: String) {
    viewModelScope.launch {
      val res = repository.deleteWorkflow(currentUserId, workflowId)
      _snackbarMessage.value =
        if (res.isSuccess) "Workflow deleted" else res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
    }
  }

  // ---- Integrations & Vault ----

  fun connectIntegration(
    workspaceId: String,
    integrationId: String,
    integrationName: String,
    authType: String,
    accountLabel: String,
    scopes: List<String>,
    rawSecret: String,
    onDone: () -> Unit,
  ) {
    if (_isConnectingIntegration.value) return
    viewModelScope.launch {
      _isConnectingIntegration.value = true
      try {
        val res =
          repository.connectIntegration(
            userId = currentUserId,
            workspaceId = workspaceId,
            integrationId = integrationId,
            integrationName = integrationName,
            authType = authType,
            accountLabel = accountLabel,
            scopes = scopes,
            rawSecret = rawSecret,
          )
        res.fold(
          onSuccess = {
            _snackbarMessage.value = "$integrationName connected (secret stored in Keystore)"
            onDone()
          },
          onFailure = { err ->
            _snackbarMessage.value = err.localizedMessage ?: "Failed to connect integration"
          },
        )
      } finally {
        _isConnectingIntegration.value = false
      }
    }
  }

  fun disconnectIntegration(connectionId: String, name: String) {
    viewModelScope.launch {
      val res = repository.disconnectIntegration(currentUserId, connectionId)
      _snackbarMessage.value =
        if (res.isSuccess) "Disconnected $name and purged local secret"
        else res.exceptionOrNull()?.localizedMessage ?: "Failed to disconnect"
    }
  }

  // ---- MCP Hub ----

  fun saveAndSyncMcpServer(
    workspaceId: String,
    existingServerId: String?,
    name: String,
    endpointUrl: String,
    transport: String,
    authMode: String,
    requiresApproval: Boolean,
    rawToken: String,
    onComplete: (McpDiscoveryResult?) -> Unit = {},
  ) {
    if (_isSyncingMcp.value) return
    viewModelScope.launch {
      _isSyncingMcp.value = true
      _syncingMcpServerId.value = existingServerId
      try {
        val res =
          repository.saveAndSyncMcpServer(
            userId = currentUserId,
            workspaceId = workspaceId,
            existingServerId = existingServerId,
            name = name,
            endpointUrl = endpointUrl,
            transport = transport,
            authMode = authMode,
            requiresApproval = requiresApproval,
            rawToken = rawToken,
          )
        res.fold(
          onSuccess = { discovery ->
            _lastMcpDiscovery.value = discovery
            _snackbarMessage.value =
              if (discovery.ok) "MCP synced: ${discovery.tools.size} tool(s) discovered"
              else discovery.errorMessage ?: "MCP discovery returned error"
            onComplete(discovery)
          },
          onFailure = { err ->
            _snackbarMessage.value = err.localizedMessage ?: "MCP save failed"
            onComplete(null)
          },
        )
      } finally {
        _isSyncingMcp.value = false
        _syncingMcpServerId.value = null
      }
    }
  }

  fun deleteMcpServer(serverId: String) {
    viewModelScope.launch {
      val res = repository.deleteMcpServer(currentUserId, serverId)
      _snackbarMessage.value = if (res.isSuccess) "MCP server removed" else "Failed to remove MCP server"
    }
  }

  // ---- Custom Integrations & Live HTTP Test ----

  fun executeChromeHttpTest(
    url: String,
    method: String,
    headersRaw: String,
    bodyPayload: String,
    authType: String,
    secretValue: String,
  ) {
    if (_chromeHttpTestState.value.isRunning) return
    viewModelScope.launch {
      _chromeHttpTestState.value = HttpTestUiState(isRunning = true, preview = _chromeHttpTestState.value.preview)
      val preview =
        repository.testCustomHttpRequest(
          url = url,
          method = method,
          headersRaw = headersRaw,
          bodyPayload = bodyPayload,
          authType = authType,
          secretValue = secretValue,
        )
      _chromeHttpTestState.value = HttpTestUiState(isRunning = false, preview = preview)
      _snackbarMessage.value =
        if (preview.succeeded) "HTTP ${preview.statusCode} in ${preview.durationMs}ms"
        else preview.errorMessage ?: "HTTP request failed"
    }
  }

  fun executeCustomHttpTest(
    url: String,
    method: String,
    headersRaw: String,
    bodyPayload: String,
    authType: String,
    secretValue: String,
  ) {
    if (_customHttpTestState.value.isRunning) return
    viewModelScope.launch {
      _customHttpTestState.value = HttpTestUiState(isRunning = true, preview = _customHttpTestState.value.preview)
      val preview =
        repository.testCustomHttpRequest(
          url = url,
          method = method,
          headersRaw = headersRaw,
          bodyPayload = bodyPayload,
          authType = authType,
          secretValue = secretValue,
        )
      _customHttpTestState.value = HttpTestUiState(isRunning = false, preview = preview)
      _snackbarMessage.value =
        if (preview.succeeded) "HTTP ${preview.statusCode} in ${preview.durationMs}ms"
        else preview.errorMessage ?: "HTTP request failed"
    }
  }

  fun saveCustomIntegration(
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
    onSaved: () -> Unit,
  ) {
    if (_isSavingCustomConnector.value) return
    viewModelScope.launch {
      _isSavingCustomConnector.value = true
      try {
        val res =
          repository.saveCustomIntegration(
            userId = currentUserId,
            workspaceId = workspaceId,
            name = name,
            description = description,
            connectorType = connectorType,
            baseUrl = baseUrl,
            httpMethod = httpMethod,
            authType = authType,
            headersSummary = headersSummary,
            samplePayload = samplePayload,
            published = published,
            secretToken = secretToken,
          )
        res.fold(
          onSuccess = {
            _snackbarMessage.value = "Custom connector '$name' saved"
            onSaved()
          },
          onFailure = { err ->
            _snackbarMessage.value = err.localizedMessage ?: "Failed to save custom connector"
          },
        )
      } finally {
        _isSavingCustomConnector.value = false
      }
    }
  }

  fun deleteCustomIntegration(customId: String) {
    viewModelScope.launch {
      val res = repository.deleteCustomIntegration(currentUserId, customId)
      _snackbarMessage.value = if (res.isSuccess) "Custom connector removed" else "Delete failed"
    }
  }

  // ---- AI Agents & Gemini Execution ----

  fun saveAiAgent(
    workspaceId: String,
    name: String,
    provider: AiProviderType,
    modelId: String,
    systemPrompt: String,
    allowedTools: List<String>,
    requireApproval: Boolean,
    temperature: Double,
    onSaved: () -> Unit,
  ) {
    if (_isSavingAiAgent.value) return
    viewModelScope.launch {
      _isSavingAiAgent.value = true
      try {
        val res =
          repository.saveAiAgent(
            userId = currentUserId,
            workspaceId = workspaceId,
            name = name,
            provider = provider,
            modelId = modelId,
            systemPrompt = systemPrompt,
            allowedTools = allowedTools,
            requireApproval = requireApproval,
            temperature = temperature,
          )
        res.fold(
          onSuccess = {
            _snackbarMessage.value = "AI Agent '$name' saved"
            onSaved()
          },
          onFailure = { err ->
            _snackbarMessage.value = err.localizedMessage ?: "Failed to save AI Agent"
          },
        )
      } finally {
        _isSavingAiAgent.value = false
      }
    }
  }

  fun deleteAiAgent(agentId: String) {
    viewModelScope.launch {
      val res = repository.deleteAiAgent(currentUserId, agentId)
      if (res.isSuccess) {
        if (_aiTestState.value.agentId == agentId) {
          _aiTestState.value = AiTestUiState()
        }
        _snackbarMessage.value = "AI Agent removed"
      } else {
        _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to remove AI Agent"
      }
    }
  }

  fun runAiAgentTest(workspaceId: String, agent: AiAgentConfig, promptInput: String) {
    if (_aiTestState.value.isRunning) return
    viewModelScope.launch {
      _aiTestState.value = AiTestUiState(isRunning = true, agentId = agent.agentId)
      val res = repository.runAiAgentAndLog(currentUserId, workspaceId, agent, promptInput)
      res.fold(
        onSuccess = { text ->
          _aiTestState.value =
            AiTestUiState(
              isRunning = false,
              agentId = agent.agentId,
              outputText = text,
            )
          _snackbarMessage.value = "Agent execution logged"
        },
        onFailure = { err ->
          _aiTestState.value =
            AiTestUiState(
              isRunning = false,
              agentId = agent.agentId,
              errorText = err.localizedMessage ?: "Agent execution failed",
            )
          _snackbarMessage.value = err.localizedMessage ?: "Agent execution failed"
        },
      )
    }
  }

  fun deleteAllWorkspaceData(onComplete: (Boolean) -> Unit) {
    viewModelScope.launch {
      val res = repository.deleteAllWorkspaceCloudData(currentUserId)
      if (res.isSuccess) {
        _selectedOfflineWorkspaceId.value = "ws_default"
        _editorState.value = WorkflowEditorState()
        _aiTestState.value = AiTestUiState()
        _chromeHttpTestState.value = HttpTestUiState()
        _customHttpTestState.value = HttpTestUiState()
        _lastMcpDiscovery.value = null
        _snackbarMessage.value = "All workspace cloud data and local secrets deleted"
        onComplete(true)
      } else {
        _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Delete failed"
        onComplete(false)
      }
    }
  }

  fun enhancePrompt(input: String, modelChoice: String = "gemini-3.8-flash") {
    val clean = input.trim()
    if (clean.isBlank()) {
      _snackbarMessage.value = "Enter a prompt draft before enhancing"
      return
    }
    if (_isEnhancingPrompt.value) return
    _isEnhancingPrompt.value = true
    viewModelScope.launch {
      try {
        val enhanced = AiWorkflowGenerator.enhancePromptWithAi(appContext, clean, modelChoice)
        _enhancedPrompt.value = enhanced
        _snackbarMessage.value = enhanced.sourceNote
      } finally {
        _isEnhancingPrompt.value = false
      }
    }
  }

  fun clearEnhancedPrompt() {
    _enhancedPrompt.value = null
  }

  fun submitNaturalLanguagePrompt(
    prompt: String,
    model: String,
    attachments: List<String> = emptyList(),
    onProposed: (GeneratedWorkflowProposal) -> Unit = {},
  ) {
    val clean = prompt.trim()
    if (clean.isBlank() || _isGeneratingWorkflow.value) return
    val userMsg = AiConversationMessage(isUser = true, text = clean, attachments = attachments)
    _aiConversation.update { it + userMsg }
    _isGeneratingWorkflow.value = true

    viewModelScope.launch {
      try {
        val snapshot = (dashboardState.value as? UiState.Success)?.data
        val connections = snapshot?.connections.orEmpty()
        val proposal =
          AiWorkflowGenerator.generateWorkflowProposalWithAi(
            context = appContext,
            prompt = clean,
            modelChoice = model,
            connectedAccounts = connections,
            attachments = attachments,
          )
        val summaryText =
          buildString {
            append("Generated '${proposal.title}' (${proposal.nodes.size} steps • ${proposal.sourceNote}).")
            if (!proposal.clarificationQuestion.isNullOrBlank()) {
              append("\nClarification needed: ${proposal.clarificationQuestion}")
            }
          }
        val aiMsg =
          AiConversationMessage(
            isUser = false,
            text = summaryText,
            proposal = proposal,
          )
        _aiConversation.update { it + aiMsg }
        _snackbarMessage.value = "Draft proposal ready: '${proposal.title}'"
        onProposed(proposal)
      } finally {
        _isGeneratingWorkflow.value = false
      }
    }
  }

  fun saveProposalAsWorkflow(
    proposal: GeneratedWorkflowProposal,
    workspaceId: String,
    activate: Boolean,
    onSaved: (WorkflowDocument) -> Unit = {},
  ) {
    viewModelScope.launch {
      val statusToSave = if (activate) WorkflowStatus.ACTIVE else WorkflowStatus.DRAFT
      val result =
        repository.saveWorkflow(
          userId = currentUserId,
          workspaceId = workspaceId,
          existingWorkflowId = null,
          name = proposal.title,
          description = proposal.description,
          status = statusToSave,
          nodes = proposal.nodes,
          connections = proposal.connections,
          currentVersion = 1,
        )
      result.fold(
        onSuccess = { wfId ->
          val doc =
            WorkflowDocument(
              workflowId = wfId,
              workspaceId = workspaceId,
              name = proposal.title,
              description = proposal.description,
              status = statusToSave.wireValue,
              version = 1,
              nodes = proposal.nodes.map { it.toFirestoreMap() },
              connections = proposal.connections.map { it.toFirestoreMap() },
            )
          _snackbarMessage.value = "Saved '${proposal.title}' as ${statusToSave.label}"
          onSaved(doc)
        },
        onFailure = { err ->
          _snackbarMessage.value = err.localizedMessage ?: "Failed to save workflow proposal"
        },
      )
    }
  }

  fun diagnoseExecutionWithAi(executionId: String) {
    if (_isDiagnosingError.value) return
    val snapshot = (dashboardState.value as? UiState.Success)?.data ?: return
    val exec = snapshot.executions.firstOrNull { it.executionId == executionId } ?: return
    val wf = snapshot.workflows.firstOrNull { it.workflowId == exec.workflowId }

    _isDiagnosingError.value = true
    viewModelScope.launch {
      try {
        val diagnosis = AiWorkflowGenerator.diagnoseExecutionWithAi(appContext, exec, wf)
        _aiErrorDiagnosis.value = diagnosis
      } finally {
        _isDiagnosingError.value = false
      }
    }
  }

  fun clearErrorDiagnosis() {
    _aiErrorDiagnosis.value = null
  }

  fun applyAiFixDraft(diagnosis: AiErrorDiagnosis) {
    val snapshot = (dashboardState.value as? UiState.Success)?.data ?: return
    val wf = snapshot.workflows.firstOrNull { it.workflowId == diagnosis.workflowId }
    if (wf == null) {
      _aiErrorDiagnosis.value = null
      _snackbarMessage.value = diagnosis.recommendedFix
      return
    }
    viewModelScope.launch {
      val existingNodes = wf.parsedNodes().toMutableList()
      val existingEdges = wf.parsedConnections().toMutableList()
      val hasErrorHandler = existingNodes.any { it.type == WorkflowNodeType.ERROR_HANDLER }
      if (!hasErrorHandler && existingNodes.isNotEmpty()) {
        val handlerId = "node_err_${UUID.randomUUID().toString().replace("-", "").take(6)}"
        val lastNode = existingNodes.last()
        val handlerNode =
          WorkflowNode(
            id = handlerId,
            type = WorkflowNodeType.ERROR_HANDLER,
            label = "AI Guarded Error Handler",
            configSummary = diagnosis.proposedNodePatchSummary.take(160),
            posX = lastNode.posX + 200f,
            posY = lastNode.posY,
          )
        existingNodes += handlerNode
        existingEdges +=
          WorkflowConnection(
            id = "edge_err_${UUID.randomUUID().toString().replace("-", "").take(6)}",
            sourceId = lastNode.id,
            targetId = handlerId,
            branchLabel = "error",
          )
      }
      val saveRes =
        repository.saveWorkflow(
          userId = currentUserId,
          workspaceId = wf.workspaceId,
          existingWorkflowId = wf.workflowId,
          name = wf.name,
          description = wf.description.orEmpty(),
          status = WorkflowStatus.DRAFT,
          nodes = existingNodes,
          connections = existingEdges,
          currentVersion = wf.version,
        )
      _aiErrorDiagnosis.value = null
      _snackbarMessage.value =
        if (saveRes.isSuccess) "Saved updated draft v${wf.version + 1} with Error Handler guard"
        else saveRes.exceptionOrNull()?.localizedMessage ?: "Failed applying fix draft"
    }
  }

  fun exportWorkflowJson(workflow: WorkflowDocument): String {
    val root = JSONObject()
    root.put("name", workflow.name)
    root.put("description", workflow.description.orEmpty())
    val nodesArr = JSONArray()
    workflow.parsedNodes().forEach { node ->
      nodesArr.put(
        JSONObject()
          .put("id", node.id)
          .put("type", node.type.wireValue)
          .put("label", node.label)
          .put("integrationId", node.integrationId)
          .put("configSummary", node.configSummary)
          .put("endpointOrExpression", node.endpointOrExpression)
          .put("payloadTemplate", node.payloadTemplate)
          .put("posX", node.posX.toDouble())
          .put("posY", node.posY.toDouble())
      )
    }
    val edgesArr = JSONArray()
    workflow.parsedConnections().forEach { edge ->
      edgesArr.put(
        JSONObject()
          .put("id", edge.id)
          .put("sourceId", edge.sourceId)
          .put("targetId", edge.targetId)
          .put("branchLabel", edge.branchLabel)
      )
    }
    root.put("nodes", nodesArr)
    root.put("connections", edgesArr)
    return root.toString(2)
  }

  fun importWorkflowFromJson(workspaceId: String, rawJson: String, onImported: (WorkflowDocument) -> Unit = {}) {
    viewModelScope.launch {
      try {
        val obj = JSONObject(rawJson.trim())
        val name = obj.optString("name").trim().ifBlank { "Imported Workflow" }
        val desc = obj.optString("description").trim()
        val nodesArr = obj.optJSONArray("nodes") ?: JSONArray()
        val edgesArr = obj.optJSONArray("connections") ?: JSONArray()
        val nodes =
          buildList {
            for (i in 0 until nodesArr.length()) {
              val n = nodesArr.optJSONObject(i) ?: continue
              add(
                WorkflowNode(
                  id = n.optString("id").ifBlank { "node_${i + 1}" },
                  type = WorkflowNodeType.fromWire(n.optString("type")),
                  label = n.optString("label").ifBlank { "Step ${i + 1}" },
                  integrationId = n.optString("integrationId"),
                  configSummary = n.optString("configSummary"),
                  endpointOrExpression = n.optString("endpointOrExpression"),
                  payloadTemplate = n.optString("payloadTemplate").ifBlank { "{}" },
                  posX = n.optDouble("posX", 80.0).toFloat(),
                  posY = n.optDouble("posY", 80.0 + i * 140.0).toFloat(),
                )
              )
            }
          }
        val edges =
          buildList {
            for (i in 0 until edgesArr.length()) {
              val e = edgesArr.optJSONObject(i) ?: continue
              add(
                WorkflowConnection(
                  id = e.optString("id").ifBlank { "edge_${i + 1}" },
                  sourceId = e.optString("sourceId"),
                  targetId = e.optString("targetId"),
                  branchLabel = e.optString("branchLabel").ifBlank { "main" },
                )
              )
            }
          }
        val res =
          repository.saveWorkflow(
            userId = currentUserId,
            workspaceId = workspaceId,
            existingWorkflowId = null,
            name = name,
            description = desc,
            status = WorkflowStatus.DRAFT,
            nodes = nodes,
            connections = edges,
          )
        res.fold(
          onSuccess = { wfId ->
            _snackbarMessage.value = "Imported '$name' as Draft"
            onImported(
              WorkflowDocument(
                workflowId = wfId,
                workspaceId = workspaceId,
                name = name,
                description = desc,
                status = WorkflowStatus.DRAFT.wireValue,
                nodes = nodes.map { it.toFirestoreMap() },
                connections = edges.map { it.toFirestoreMap() },
              )
            )
          },
          onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Import failed" },
        )
      } catch (e: Exception) {
        _snackbarMessage.value = "Invalid workflow JSON: ${e.localizedMessage ?: "parse error"}"
      }
    }
  }
}

