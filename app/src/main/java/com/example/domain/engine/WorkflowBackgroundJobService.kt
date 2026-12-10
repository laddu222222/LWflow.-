package com.example.domain.engine

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.PersistableBundle
import com.example.data.local.LwflowDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.AutomationRepository
import com.example.domain.model.ApprovalPolicyConfig
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.SecretSanitizer
import com.example.domain.model.WorkflowDocument
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.absoluteValue

class WorkflowBackgroundJobService : JobService() {
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val runningJobs = mutableMapOf<Int, Job>()

  override fun onStartJob(params: JobParameters?): Boolean {
    if (params == null) return false
    val workflowId = params.extras.getString(EXTRA_WORKFLOW_ID).orEmpty()
    val userId = params.extras.getString(EXTRA_USER_ID).orEmpty().ifBlank { "guest" }
    val rawSnapshotJson = params.extras.getString(EXTRA_WORKFLOW_JSON).orEmpty()
    if (workflowId.isBlank() && rawSnapshotJson.isBlank()) {
      return false
    }

    val job =
      serviceScope.launch {
        try {
          val dao = LwflowDatabase.getInstance(applicationContext).localDao()
          val prefs = UserPreferencesDataStore(applicationContext)
          val repository = AutomationRepository(applicationContext, dao)

          val snapshotDoc =
            runCatching {
              val latestVersion = repository.getWorkflowVersions("wf_versions_$workflowId").maxByOrNull { it.version }
              val candidateJson = latestVersion?.workflowJson ?: rawSnapshotJson
              if (candidateJson.isNotBlank()) WorkflowDocument.fromJson(JSONObject(candidateJson)) else null
            }.getOrNull()

          if (snapshotDoc == null) {
            WorkflowNotificationHelper.notifyExecutionFinished(
              context = applicationContext,
              workflowName = workflowId,
              executionId = "bg_$workflowId",
              succeeded = false,
              summary = "Saved workflow snapshot not found for background run.",
            )
            jobFinished(params, false)
            return@launch
          }

          val (nodes, edges) =
            WorkflowGraphValidator.migrateLegacyWorkflow(
              workflowId = snapshotDoc.workflowId,
              nodes = snapshotDoc.parsedNodes(),
              connections = snapshotDoc.parsedConnections(),
            )
          val approvalPolicy =
            runCatching { ApprovalPolicyConfig.fromJsonString(prefs.approvalRulesRaw.first()) }
              .getOrDefault(ApprovalPolicyConfig())
          val selectedTools = runCatching { prefs.selectedMcpToolIds.first() }.getOrDefault(emptySet())

          val outcomeResult =
            repository.runWorkflowTestPreviewWithApproval(
              userId = userId,
              workflow = snapshotDoc,
              nodes = nodes,
              connections = edges,
              policy = approvalPolicy,
              selectedMcpToolIds = selectedTools,
            )

          val notificationsEnabled = runCatching { prefs.notificationsEnabled.first() }.getOrDefault(true)
          val failureAlertsEnabled = runCatching { prefs.failureAlertsEnabled.first() }.getOrDefault(true)

          outcomeResult.fold(
            onSuccess = { outcome ->
              val exec = outcome.execution
              val ok = exec.parsedStatus() == ExecutionStatus.SUCCEEDED
              if ((ok && notificationsEnabled) || (!ok && failureAlertsEnabled)) {
                val summary =
                  if (ok) "Executed ${exec.parsedNodeResults().size} node(s) in ${exec.durationMs}ms."
                  else SecretSanitizer.sanitizeText(exec.errorSummary ?: "Background execution paused or failed.")
                WorkflowNotificationHelper.notifyExecutionFinished(
                  context = applicationContext,
                  workflowName = snapshotDoc.name,
                  executionId = exec.executionId,
                  succeeded = ok,
                  summary = summary,
                )
              }
            },
            onFailure = { err ->
              if (failureAlertsEnabled) {
                WorkflowNotificationHelper.notifyExecutionFinished(
                  context = applicationContext,
                  workflowName = snapshotDoc.name,
                  executionId = "bg_${snapshotDoc.workflowId}",
                  succeeded = false,
                  summary = SecretSanitizer.sanitizeText(err.localizedMessage ?: "Background run error"),
                )
              }
            },
          )
        } finally {
          runningJobs.remove(params.jobId)
          jobFinished(params, false)
        }
      }

    runningJobs[params.jobId] = job
    return true
  }

  override fun onStopJob(params: JobParameters?): Boolean {
    params?.let {
      runningJobs.remove(it.jobId)?.cancel()
    }
    return true
  }

  override fun onDestroy() {
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    private const val EXTRA_WORKFLOW_ID = "extra_workflow_id"
    private const val EXTRA_USER_ID = "extra_user_id"
    private const val EXTRA_WORKFLOW_JSON = "extra_workflow_json"

    private fun jobIdFor(workflowId: String, periodic: Boolean): Int {
      val base = (workflowId.hashCode().absoluteValue % 400_000) + 10_000
      return if (periodic) base + 500_000 else base
    }

    fun enqueueBackgroundRun(
      context: Context,
      userId: String,
      workflow: WorkflowDocument,
      periodicMinutes: Long? = null,
    ): Boolean {
      val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return false
      val isPeriodic = periodicMinutes != null && periodicMinutes >= 15L
      val serialized = runCatching { workflow.toJson().toString() }.getOrDefault("")
      val extras =
        PersistableBundle().apply {
          putString(EXTRA_WORKFLOW_ID, workflow.workflowId)
          putString(EXTRA_USER_ID, userId)
          // Guard PersistableBundle size (~24KB max) while Room keeps full snapshot in wf_versions_*
          if (serialized.length <= 20_000) {
            putString(EXTRA_WORKFLOW_JSON, serialized)
          }
        }
      val component = ComponentName(context, WorkflowBackgroundJobService::class.java)
      val builder =
        JobInfo.Builder(jobIdFor(workflow.workflowId, isPeriodic), component)
          .setExtras(extras)
          .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
      if (isPeriodic) {
        builder.setPeriodic((periodicMinutes!! * 60_000L).coerceAtLeast(15 * 60_000L))
      } else {
        builder.setMinimumLatency(100L)
        builder.setOverrideDeadline(5_000L)
      }
      return scheduler.schedule(builder.build()) == JobScheduler.RESULT_SUCCESS
    }

    fun cancelScheduledRuns(context: Context, workflowId: String) {
      val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
      scheduler.cancel(jobIdFor(workflowId, periodic = false))
      scheduler.cancel(jobIdFor(workflowId, periodic = true))
    }
  }
}
