package ir.claudeai.cli

import ir.claudeai.PluginLog
import ir.claudeai.settings.ClaudeAiSettings
import ir.claudeai.settings.GatewaySecret
import java.net.URI

/**
 * Environment for the `claude` CLI when the gateway toggle is on. When it is off, the gateway
 * variables are removed so Claude Code falls back to its own login. Reads PasswordSafe: call off the EDT.
 */
object GatewayEnv {
    val KEYS = listOf(
        "ANTHROPIC_BASE_URL", "ANTHROPIC_API_KEY", "ANTHROPIC_AUTH_TOKEN",
        "ANTHROPIC_MODEL", "ANTHROPIC_SMALL_FAST_MODEL",
    )

    fun isValidUrl(url: String): Boolean {
        val u = url.trim()
        return u.startsWith("https://") || u.startsWith("http://")
    }

    fun host(url: String): String = runCatching { URI(url.trim()).host }.getOrNull().orEmpty()

    /** Gateway variables to set; empty when the gateway is off or misconfigured. */
    fun overrides(): Map<String, String> {
        val s = ClaudeAiSettings.get()
        if (!s.gatewayEnabled) return emptyMap()
        if (!isValidUrl(s.gatewayBaseUrl)) {
            PluginLog.warn("gateway", "gateway is on but the base URL is not a valid http(s) URL; using Claude Code login")
            return emptyMap()
        }
        return buildMap {
            put("ANTHROPIC_BASE_URL", s.gatewayBaseUrl.trim())
            GatewaySecret.get()?.let {
                put("ANTHROPIC_API_KEY", it)
                put("ANTHROPIC_AUTH_TOKEN", it)
            } ?: PluginLog.warn("gateway", "no gateway API key saved")
            s.gatewayModel.trim().takeIf { it.isNotEmpty() }?.let { put("ANTHROPIC_MODEL", it) }
            s.gatewaySmallModel.trim().takeIf { it.isNotEmpty() }?.let { put("ANTHROPIC_SMALL_FAST_MODEL", it) }
        }
    }

    /** Removes all gateway keys from [env], then adds [overrides]. For full environment maps (ProcessBuilder). */
    fun apply(env: MutableMap<String, String>, overrides: Map<String, String> = overrides()) {
        KEYS.forEach { env.remove(it) }
        env.putAll(overrides)
    }

    fun describe(overrides: Map<String, String>): String =
        overrides["ANTHROPIC_BASE_URL"]?.let { "gateway=on(${host(it)})" } ?: "gateway=off"
}
