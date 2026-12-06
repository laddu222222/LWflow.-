package com.example

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import com.example.domain.engine.NodeConfigurationEngine
import com.example.domain.model.AiModelRole
import com.example.domain.model.NodeCategoryCatalog
import com.example.domain.model.SubAgentConfig
import com.example.domain.model.WorkflowNodeType
import com.example.ui.screens.TopOverscrollCollapseConnection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NodeLibraryPureJvmTest {

  @Test
  fun beginnerFriendlyNodeNamesAndSubAgentDescriptionRoundTripWork() {
    val forbiddenLegacyNames = setOf("gemini ai model", "gemini ai step", "ai agent runner")
    WorkflowNodeType.entries.forEach { type ->
      assertFalse(
        "Legacy node type label '${type.label}' must not remain",
        type.label.trim().lowercase() in forbiddenLegacyNames,
      )
    }
    NodeConfigurationEngine.allSchemas().forEach { schema ->
      assertFalse(
        "Legacy schema displayName '${schema.displayName}' must not remain",
        schema.displayName.trim().lowercase() in forbiddenLegacyNames,
      )
    }
    NodeCategoryCatalog.items.forEach { item ->
      assertFalse(
        "Legacy catalog item name '${item.name}' must not remain",
        item.name.trim().lowercase() in forbiddenLegacyNames,
      )
    }

    assertEquals(52, NodeCategoryCatalog.items.size)
    assertEquals("AI Model", WorkflowNodeType.AI_MODEL.label)
    assertEquals("AI Agent", WorkflowNodeType.AI_AGENT.label)
    assertEquals("Memory", WorkflowNodeType.MEMORY.label)
    assertEquals("Custom Code", WorkflowNodeType.CUSTOM_CODE.label)
    assertEquals("Schedule Trigger", WorkflowNodeType.TRIGGER_SCHEDULE.label)
    assertEquals("Transform JSON", WorkflowNodeType.DATA_TRANSFORM.label)

    val sub =
      SubAgentConfig(
        id = "sub_billing",
        name = "Billing Specialist",
        description = "Handles refund checks and invoice verification.",
        role = "Finance",
        modelRole = AiModelRole.FAST,
      )
    assertEquals("Billing Specialist", sub.name)
    assertEquals("Handles refund checks and invoice verification.", sub.description)
    assertEquals(AiModelRole.FAST, sub.modelRole)

    val defaultSub = SubAgentConfig(id = "sub_default", name = "Default Agent")
    assertEquals("", defaultSub.description)
    assertTrue(NodeCategoryCatalog.items.any { it.name == "AI Model" })
    assertTrue(NodeCategoryCatalog.items.any { it.name == "AI Agent" })
  }

  @Test
  fun topOverscrollCollapseConnectionRespects3StepScrollAndIgnoresFling() {
    val scrollState = ScrollState(initial = 100)
    var collapseCalls = 0
    val conn =
      TopOverscrollCollapseConnection(
        scrollState = scrollState,
        thresholdPx = 100f,
        isExpanded = { true },
        onCollapse = { collapseCalls++ },
      )

    // Step 1: Scrolling up (moving toward bottom items, available.y < 0) keeps section open
    conn.onPreScroll(Offset(0f, -80f), NestedScrollSource.UserInput)
    conn.onPostScroll(consumed = Offset(0f, -80f), available = Offset.Zero, source = NestedScrollSource.UserInput)
    assertEquals(0, collapseCalls)

    // Step 2: Scrolling back down while scrollState.value > 0 keeps section open
    conn.onPostScroll(consumed = Offset(0f, 120f), available = Offset.Zero, source = NestedScrollSource.UserInput)
    assertEquals(0, collapseCalls)

    // Frame hitting value == 0 (consumed.y > 0) must NEVER immediately close the section
    val atZeroState = ScrollState(initial = 0)
    val zeroConn =
      TopOverscrollCollapseConnection(
        scrollState = atZeroState,
        thresholdPx = 100f,
        isExpanded = { true },
        onCollapse = { collapseCalls++ },
      )
    zeroConn.onPostScroll(consumed = Offset(0f, 40f), available = Offset(0f, 200f), source = NestedScrollSource.UserInput)
    assertEquals(0, collapseCalls)

    // Momentum fling (SideEffect) at value == 0 must NEVER close the section
    zeroConn.onPostScroll(consumed = Offset.Zero, available = Offset(0f, 250f), source = NestedScrollSource.SideEffect)
    assertEquals(0, collapseCalls)

    // Small downward drag below threshold (< 100px) must NOT close
    zeroConn.onPostScroll(consumed = Offset.Zero, available = Offset(0f, 60f), source = NestedScrollSource.UserInput)
    assertEquals(0, collapseCalls)

    // Step 3: Continued UserInput downward drag past threshold at top boundary closes once
    zeroConn.onPostScroll(consumed = Offset.Zero, available = Offset(0f, 50f), source = NestedScrollSource.UserInput)
    assertEquals(1, collapseCalls)
  }
}
