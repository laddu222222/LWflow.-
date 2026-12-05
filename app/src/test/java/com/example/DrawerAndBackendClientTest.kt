package com.example

import com.example.data.remote.LwflowBackendClient
import com.example.ui.LwflowRoutes
import com.example.ui.components.findAncestorIdsForRoute
import com.example.ui.components.getExactDrawerMenuTree
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DrawerAndBackendClientTest {

  @Test
  fun `exact 24 drawer entries match spec and exclude the 6 bottom tabs`() {
    val tree = getExactDrawerMenuTree()
    assertEquals(24, tree.size)

    val expectedTitles =
      listOf(
        "Workspace Switcher",
        "Workspace Management",
        "Team Members",
        "Roles & Permissions",
        "Credentials & Secrets Vault",
        "Variables & Environments",
        "Folders & Projects",
        "MCP Server Manager",
        "Webhooks",
        "Custom Node Builder",
        "API Developer Console",
        "Data Sources",
        "Execution Logs",
        "Analytics & Reports",
        "Notifications Center",
        "Schedules & History",
        "Settings",
        "Appearance & Themes",
        "Documentation & Help",
        "Support Center",
        "About LWflow",
        "User Profile",
        "Subscription & Billing",
        "Logout",
      )
    assertEquals(expectedTitles, tree.map { it.title })

    // Ensure none of the 6 primary bottom navigation destinations are duplicated at top-level drawer root
    val forbiddenTopTitles = setOf("Home", "Workflows", "AI", "Apps", "App Integration Hub", "Chrome", "Terminal")
    assertTrue(tree.none { it.title in forbiddenTopTitles })

    fun collectAllRoutes(items: List<com.example.ui.components.DrawerMenuItem>): List<String> =
      items.flatMap { listOfNotNull(it.route) + collectAllRoutes(it.children) }

    val drawerRoutes = collectAllRoutes(tree)
    assertFalse("Terminal primary tab must not be duplicated in the drawer", LwflowRoutes.TERMINAL in drawerRoutes)
  }

  @Test
  fun `nested hierarchies reach 3-4 levels and ancestor resolution expands parent chain`() {
    val tree = getExactDrawerMenuTree()
    val executionsItem = tree.first { it.id == "executions" }
    val errorDiag = executionsItem.children.first { it.id == "exec_errors" }
    val recoveryModes = errorDiag.children.first { it.id == "exec_recovery_modes" }
    val aiFix = recoveryModes.children.first { it.id == "exec_ai_fix" }
    assertEquals(LwflowRoutes.EXECUTIONS, aiFix.route)

    val ancestors = findAncestorIdsForRoute(tree, LwflowRoutes.EXECUTIONS)
    assertTrue("executions" in ancestors)
    assertTrue("exec_errors" in ancestors)
    assertTrue("exec_recovery_modes" in ancestors)
    assertTrue("analytics" in ancestors)
    assertTrue("schedules" in ancestors)
  }

  @Test
  fun `LwflowBackendClient validates HTTPS and local emulator URLs only`() {
    val client = LwflowBackendClient()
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
