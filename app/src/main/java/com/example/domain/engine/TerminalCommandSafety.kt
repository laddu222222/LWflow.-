package com.example.domain.engine

import java.util.Locale

enum class TerminalSafetyVerdict {
  SAFE,
  REQUIRES_CONFIRMATION,
  BLOCKED,
}

data class TerminalSafetyCheck(
  val verdict: TerminalSafetyVerdict,
  val reason: String = "",
  val normalizedCommand: String = "",
)

/**
 * Client-side terminal guardrail and local-mode diagnostic helper.
 * Prevents catastrophic shell injections/wipes on the client before dispatch,
 * requires explicit confirmation for destructive/privileged operations,
 * and handles safe diagnostic commands when no remote NestJS sandbox is connected.
 */
object TerminalCommandSafety {

  private val blockedPatterns =
    listOf(
      Regex(":\\(\\)\\s*\\{\\s*:\\|:\\s*&\\s*\\};:") to "Fork bomb pattern is blocked for safety.",
      Regex("(?i)\\brm\\s+(-[a-zA-Z]*[rf][a-zA-Z]*\\s+)+(/|~|\\${'$'}HOME|/etc|/usr|/var|/bin)(/?\\s|$|\\*)") to
        "Recursive deletion targeting system or home root is blocked.",
      Regex("(?i)\\b(mkfs|fdisk|parted|wipefs)\\b") to "Disk formatting/partitioning commands are blocked.",
      Regex("(?i)\\bdd\\s+.*of=/dev/") to "Raw block-device writes are blocked.",
      Regex("(?i)>\\s*/dev/(sd|nvme|mmcblk|vd)") to "Direct device overwrite is blocked.",
      Regex("(?i)\\b(shutdown|reboot|poweroff|halt|init\\s+[06])\\b") to "System power/reboot commands are blocked.",
      Regex("(?i)\\b(curl|wget)\\b[^|]*\\|\\s*(ba)?sh\\b") to
        "Piping remote scripts directly into a shell is blocked.",
      Regex("(?i)\\bchmod\\s+-R\\s+777\\s+/(\\s|$)") to "Global root permission mutation is blocked.",
    )

  private val confirmationPrefixes =
    listOf(
      "rm ",
      "sudo ",
      "kill ",
      "killall ",
      "pkill ",
      "chmod ",
      "chown ",
      "mv ",
      "git reset --hard",
      "git push --force",
      "git push -f",
      "git clean -f",
      "npm uninstall",
      "pip uninstall",
      "apt ",
      "apt-get ",
    )

  fun evaluateCommand(rawCommand: String): TerminalSafetyCheck {
    val clean = rawCommand.trim()
    if (clean.isEmpty()) {
      return TerminalSafetyCheck(TerminalSafetyVerdict.SAFE, normalizedCommand = "")
    }
    for ((pattern, reason) in blockedPatterns) {
      if (pattern.containsMatchIn(clean)) {
        return TerminalSafetyCheck(
          verdict = TerminalSafetyVerdict.BLOCKED,
          reason = reason,
          normalizedCommand = clean,
        )
      }
    }
    val lower = clean.lowercase(Locale.US)
    val needsConfirm =
      confirmationPrefixes.any { prefix -> lower == prefix.trim() || lower.startsWith(prefix) } ||
        lower.contains(" && rm ") ||
        lower.contains("; rm ")
    if (needsConfirm) {
      return TerminalSafetyCheck(
        verdict = TerminalSafetyVerdict.REQUIRES_CONFIRMATION,
        reason = "This command modifies, deletes, or elevates privileges in the sandbox. Confirm to proceed.",
        normalizedCommand = clean,
      )
    }
    return TerminalSafetyCheck(TerminalSafetyVerdict.SAFE, normalizedCommand = clean)
  }

  data class LocalCommandOutput(
    val handledLocally: Boolean,
    val exitCode: Int = 0,
    val stdout: String = "",
    val stderr: String = "",
    val clearRequested: Boolean = false,
  )

  fun tryRunLocalDiagnostic(
    rawCommand: String,
    cwd: String,
    isServerConnected: Boolean,
    allowedBinaries: List<String>,
  ): LocalCommandOutput {
    val clean = rawCommand.trim()
    val lower = clean.lowercase(Locale.US)
    return when {
      lower == "clear" || lower == "cls" ->
        LocalCommandOutput(handledLocally = true, clearRequested = true)
      !isServerConnected && (lower == "help" || lower == "?") ->
        LocalCommandOutput(
          handledLocally = true,
          stdout =
            buildString {
              appendLine("LWflow Local Diagnostic Shell (No remote Linux sandbox connected)")
              appendLine("Local commands: help, status, pwd, whoami, date, echo <text>, clear")
              appendLine("To run full Linux, Node, Python, and Git commands, connect an LWflow Server in Settings.")
            }.trimEnd(),
        )
      !isServerConnected && lower == "status" ->
        LocalCommandOutput(
          handledLocally = true,
          stdout =
            "Mode: Local / Offline\n" +
              "Remote Server: Not authenticated\n" +
              "Allowed server binaries: ${if (allowedBinaries.isEmpty()) "(connect server to inspect)" else allowedBinaries.joinToString(", ")}",
        )
      !isServerConnected && lower == "pwd" ->
        LocalCommandOutput(handledLocally = true, stdout = "/${cwd.ifBlank { "workspace-local" }}")
      !isServerConnected && lower == "whoami" ->
        LocalCommandOutput(handledLocally = true, stdout = "lwflow-local-operator")
      !isServerConnected && lower == "date" ->
        LocalCommandOutput(handledLocally = true, stdout = java.util.Date().toString())
      !isServerConnected && lower.startsWith("echo ") ->
        LocalCommandOutput(handledLocally = true, stdout = clean.removePrefix("echo ").removePrefix("ECHO ").trim())
      else -> LocalCommandOutput(handledLocally = false)
    }
  }
}
