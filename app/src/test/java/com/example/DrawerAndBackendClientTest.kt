package com.example

import com.example.ui.LwflowRoutes
import com.example.ui.components.findAncestorIdsForRoute
import com.example.ui.components.getThreeLevelDrawerMenuTree
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DrawerAndBackendClientTest {

  @Test
  fun `three-level drawer tree: 6 categories, sections + leaf items preserve all routes`() {
    val tree = getThreeLevelDrawerMenuTree()

    // Six top-level categories, none of which duplicate the 5 bottom-navigation tabs.
    assertEquals(6, tree.size)
    val expectedCategories =
      listOf(
        "Workspace & Team",
        "Settings & Secrets",
        "Integrations & Automation",
        "Workflows & Executions",
        "Analytics & Monitoring",
        "Help & Account",
      )
    assertEquals(expectedCategories, tree.map { it.title })

    val forbiddenTopTitles = setOf("Home", "Workflows", "AI", "Chrome", "App Integration Hub")
    assertTrue(tree.none { it.title in forbiddenTopTitles })

    // Every category is an expandable group (has sections), every section holds leaf items.
    tree.forEach { category ->
      assertTrue("Category ${category.title} must contain sections", category.children.isNotEmpty())
      category.children.forEach { section ->
        assertTrue("Section ${section.title} must contain leaf items", section.children.isNotEmpty())
        section.children.forEach { leaf ->
          assertTrue("Leaf ${leaf.title} must not have children", leaf.children.isEmpty())
          assertTrue("Leaf ${leaf.title} must have a navigable route", leaf.route.isNotBlank())
        }
      }
    }

    // Collect every leaf menu item and verify all pre-existing routes are preserved.
    val leaves = mutableListOf<com.example.ui.components.DrawerMenuItem>()
    fun collect(item: com.example.ui.components.DrawerMenuItem) {
      if (item.children.isEmpty()) leaves += item else item.children.forEach(::collect)
    }
    tree.forEach(::collect)

    val expectedLeafRoutes =
      setOf(
        LwflowRoutes.WORKSPACE,
        LwflowRoutes.TEAM_GOVERNANCE,
        LwflowRoutes.EXECUTIONS,
        LwflowRoutes.CREDENTIALS,
        LwflowRoutes.INTEGRATIONS,
        LwflowRoutes.MCP_HUB,
        LwflowRoutes.CUSTOM_INTEGRATIONS,
        LwflowRoutes.DEVELOPER_TOOLS,
        LwflowRoutes.WORKFLOWS,
        LwflowRoutes.AI_EXECUTION_ASSISTANT,
        LwflowRoutes.APPROVALS,
        LwflowRoutes.THEME_STUDIO,
        LwflowRoutes.SUPPORT_INFO,
      )
    val leafRoutes = leaves.map { it.route }.toSet()
    assertTrue("Missing routes: ${expectedLeafRoutes - leafRoutes}", expectedLeafRoutes.all { it in leafRoutes })

    // No duplicate leaf ids.
    val leafIds = leaves.map { it.id }
    assertEquals(leafIds.size, leafIds.toSet().size)
  }

  @Test
  fun `ancestor resolution expands the parent chain for deep links`() {
    val tree = getThreeLevelDrawerMenuTree()

    // ai_execution_assistant is 3 levels deep: cat -> sec_errors -> leaf
    val ancestors = findAncestorIdsForRoute(tree, LwflowRoutes.AI_EXECUTION_ASSISTANT)
    assertTrue("cat_workflows_executions" in ancestors)
    assertTrue("sec_errors" in ancestors)

    // A top-level category leaf (Active Workspace) resolves to its category.
    val wsAncestors = findAncestorIdsForRoute(tree, LwflowRoutes.WORKSPACE)
    assertTrue("cat_workspace_team" in wsAncestors)
  }

  @Test
  fun `LwflowBackendClient validates HTTPS and local emulator URLs only`() {
    val client = com.example.data.remote.LwflowBackendClient()
    assertTrue(client.isValidBackendUrl("https://api.lwflow.dev"))
    assertTrue(client.isValidBackendUrl("https://staging.lwflow.dev/"))
    assertTrue(client.isValidBackendUrl("http://10.0.2.2:3000"))
    assertTrue(client.isValidBackendUrl("http://localhost:3000"))
    assertTrue(client.isValidBackendUrl("http://127.0.0.1:3000"))

    assertFalse(client.isValidBackendUrl(""))
    assertFalse(client.isValidBackendUrl("ftp://api.lwflow.dev"))
    assertFalse(client.isValidBackendUrl("http://api.lwflow.dev"))
    assertFalse(client.isValidBackendUrl("not-a-url"))
  }
}
