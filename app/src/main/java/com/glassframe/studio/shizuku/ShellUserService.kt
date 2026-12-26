package com.glassframe.studio.shizuku

import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.system.exitProcess

/**
 * Runs inside Shizuku's privileged process (uid 2000 shell, or uid 0 root if device is rooted).
 * Never invoked directly on the app's unprivileged UID.
 */
class ShellUserService : IShellService.Stub() {

    override fun exec(command: String): String {
        return runCatching {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            val out = BufferedReader(InputStreamReader(process.inputStream)).readText()
            val err = BufferedReader(InputStreamReader(process.errorStream)).readText()
            val code = process.waitFor()
            buildString {
                if (out.isNotBlank()) append(out.trim())
                if (err.isNotBlank()) {
                    if (isNotEmpty()) append('\n')
                    append("stderr: ").append(err.trim())
                }
                if (isEmpty()) append("exit=$code (ok)")
                else if (code != 0) append("\n[exit=$code]")
            }
        }.getOrElse { e ->
            "error: ${e.message ?: e::class.java.simpleName}"
        }
    }

    override fun destroy() {
        exitProcess(0)
    }
}
