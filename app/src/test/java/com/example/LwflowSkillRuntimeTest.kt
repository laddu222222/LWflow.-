package com.example

import android.app.Application
import com.example.domain.engine.LwflowSkillRuntime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class LwflowSkillRuntimeTest {
  private val registryJson by lazy {
    RuntimeEnvironment.getApplication<Application>().assets.open("skills.registry.json").bufferedReader().use { it.readText() }
  }

  @Test
  fun loadsAllThirtySkillsAndKeepsChatSeparateFromWorkflowAi() {
    val chat = LwflowSkillRuntime.selectFromJson(registryJson, "Read Gmail messages", "ai_chat")
    val workflow = LwflowSkillRuntime.selectFromJson(registryJson, "Create a scheduled email workflow", "workflow_ai")

    assertTrue(chat.registryLoaded)
    assertEquals(30, org.json.JSONObject(registryJson).getJSONArray("skills").length())
    assertTrue(chat.skillIds.contains("lwflow-master"))
    assertTrue(chat.skillIds.contains("ai-chat"))
    assertFalse(chat.skillIds.contains("workflow-ai"))
    assertTrue(workflow.skillIds.contains("workflow-ai"))
    assertFalse(workflow.skillIds.contains("ai-chat"))
  }

  @Test
  fun selectsRelevantSpecializedSkillsAndGuardrails() {
    val selected = LwflowSkillRuntime.selectFromJson(
      registryJson,
      "Schedule a webhook trigger and send a notification after human approval",
      "workflow_ai",
      9,
    )

    assertTrue(selected.skillIds.contains("trigger-management"))
    assertTrue(selected.skillIds.contains("workflow-scheduling"))
    assertTrue(selected.skillIds.contains("notification-management"))
    assertTrue(selected.skillIds.contains("human-in-the-loop"))
    assertTrue(selected.instructions.contains("Mandatory Skill Guardrails"))
  }

  @Test
  fun boundsSelectedSkills() {
    val selected = LwflowSkillRuntime.selectFromJson(
      registryJson,
      "Build an API, write tests, deploy, and inspect logs",
      "engineering",
      4,
    )
    assertTrue(selected.skillIds.size <= 4)
  }
}
