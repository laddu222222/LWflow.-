package com.example.domain.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Android-side loader for the same canonical 30-skill registry used by the backend.
 * Only task-relevant skills plus the master and mode skill are injected per model turn.
 */
object LwflowSkillRuntime {
  data class SkillSelection(
    val skillIds: List<String>,
    val instructions: String,
    val registryLoaded: Boolean,
  )

  private val modeSkills =
    mapOf(
      "ai_chat" to "ai-chat",
      "workflow_ai" to "workflow-ai",
      "workflow_builder" to "workflow-builder",
      "agent" to "ai-agent",
      "engineering" to "lwflow-master",
    )

  private val keywords =
    mapOf(
      "plugin-management" to listOf("plugin", "integration", "connect app", "oauth", "install app"),
      "plugin-actions" to listOf("plugin action", "send email", "create record", "update record", "delete record", "upload", "download"),
      "ai-model-management" to listOf("model", "api key", "provider", "llm", "model connection"),
      "mcp" to listOf("mcp", "mcp server", "tool server"),
      "chrome-automation" to listOf("chrome", "browser", "web page", "website automation"),
      "terminal" to listOf("terminal", "shell", "command line", "cli"),
      "memory-knowledge" to listOf("memory", "knowledge base", "vector", "embedding", "document retrieval"),
      "security-approval" to listOf("approve", "approval", "permission", "sensitive", "publish", "send", "delete", "payment"),
      "api-development" to listOf("api", "endpoint", "http request", "webhook"),
      "database-management" to listOf("database", "sql", "postgres", "redis", "schema"),
      "error-recovery" to listOf("error", "failure", "retry", "recover", "bug"),
      "testing-qa" to listOf("test", "testing", "qa", "unit test", "integration test"),
      "performance" to listOf("performance", "latency", "optimize", "slow", "throughput"),
      "deployment-devops" to listOf("deploy", "deployment", "ci", "cd", "build", "release"),
      "documentation" to listOf("documentation", "readme", "docs"),
      "project-audit" to listOf("audit", "review code", "inspect repository", "project review"),
      "trigger-management" to listOf("trigger", "webhook", "polling", "app event"),
      "data-transformation" to listOf("transform", "mapping", "filter", "normalize", "convert data"),
      "workflow-scheduling" to listOf("schedule", "cron", "recurring", "timezone", "delay"),
      "queue-background-jobs" to listOf("queue", "background job", "async job", "parallel job"),
      "human-in-the-loop" to listOf("human approval", "review step", "manual approval", "human input"),
      "notification-management" to listOf("notification", "notify", "alert"),
      "file-processing" to listOf("file", "pdf", "csv", "xlsx", "document parsing", "file upload"),
      "observability-logs" to listOf("logs", "logging", "trace", "metrics", "monitoring", "observability"),
      "billing-usage" to listOf("billing", "usage", "quota", "cost", "token usage", "subscription"),
    )

  fun loadAndSelect(context: Context, task: String, mode: String, maxSkills: Int = 7): SkillSelection {
    return runCatching {
      val json = context.assets.open("skills.registry.json").bufferedReader().use { it.readText() }
      selectFromJson(json, task, mode, maxSkills)
    }.getOrElse {
      SkillSelection(
        skillIds = emptyList(),
        instructions = "Use LWflow's safe $mode behavior. Do not cross AI Chat and Workflow AI responsibilities. Never claim unsupported plugin actions succeeded.",
        registryLoaded = false,
      )
    }
  }

  internal fun selectFromJson(json: String, task: String, mode: String, maxSkills: Int = 7): SkillSelection {
    val root = JSONObject(json)
    val skills = root.optJSONArray("skills") ?: JSONArray()
    val byId = linkedMapOf<String, JSONObject>()
    for (index in 0 until skills.length()) {
      val skill = skills.optJSONObject(index) ?: continue
      val id = skill.optString("id")
      require(id.isNotBlank() && !byId.containsKey(id)) { "Missing or duplicate LWflow skill id: $id" }
      require(skill.optString("instructions").isNotBlank()) { "Skill $id has no instructions" }
      byId[id] = skill
    }
    val expected = root.optJSONObject("counts")?.optInt("total", -1) ?: -1
    require(expected == byId.size && expected == 30) { "Expected 30 LWflow skills, loaded ${byId.size}" }

    val selected = linkedSetOf("lwflow-master", modeSkills[mode] ?: "ai-chat")
    val ranked = keywords.mapNotNull { (id, terms) ->
      if (!byId.containsKey(id)) return@mapNotNull null
      val score = terms.sumOf { term ->
        if (task.contains(term, ignoreCase = true)) term.split(' ').size.coerceAtLeast(1) else 0
      }
      if (score > 0) id to score else null
    }.sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })

    ranked.forEach { (id, _) ->
      if (selected.size < maxOf(2, maxSkills)) selected.add(id)
    }

    val active = selected.mapNotNull(byId::get)
    val skillInstructions = active.joinToString("\n\n") { skill ->
      "## ${skill.optString("name")} [${skill.optString("id")}]\nActivation: ${skill.optString("activation")}\nInstructions: ${skill.optString("instructions")}"
    }
    val guardrails = linkedSetOf<String>()
    active.forEach { skill ->
      val rules = skill.optJSONArray("guardrails") ?: JSONArray()
      for (i in 0 until rules.length()) rules.optString(i).takeIf { it.isNotBlank() }?.let(guardrails::add)
    }
    val mandatory = guardrails.joinToString("\n") { "- $it" }
    return SkillSelection(
      skillIds = active.map { it.optString("id") },
      instructions = "# Active LWflow Skills\n$skillInstructions\n\n# Mandatory Skill Guardrails\n$mandatory",
      registryLoaded = true,
    )
  }
}
