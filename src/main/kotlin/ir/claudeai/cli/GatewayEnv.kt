package ir.claudeai.cli

import ir.claudeai.PluginLog
import ir.claudeai.settings.ClaudeAiSettings
import ir.claudeai.settings.GatewaySecret
import ir.claudeai.settings.LocalProvider
import ir.claudeai.settings.LocalProviderSecret
import java.net.URI

/**
 * Environment for the `claude` CLI when the gateway toggle is on. When it is off, the gateway
 * variables are removed so Claude Code falls back to its own login. Reads PasswordSafe: call off the EDT.
 */
object GatewayEnv {
    val KEYS = listOf(
        "ANTHROPIC_BASE_URL", "ANTHROPIC_API_KEY", "ANTHROPIC_AUTH_TOKEN",
        "ANTHROPIC_MODEL", "ANTHROPIC_SMALL_FAST_MODEL",
        "ANTHROPIC_DEFAULT_OPUS_MODEL", "ANTHROPIC_DEFAULT_SONNET_MODEL", "ANTHROPIC_DEFAULT_HAIKU_MODEL",
        "CLAUDE_CODE_SUBAGENT_MODEL",
    )

    fun isValidUrl(url: String): Boolean {
        val u = url.trim()
        return u.startsWith("https://") || u.startsWith("http://")
    }

    fun host(url: String): String = runCatching { URI(url.trim()).host }.getOrNull().orEmpty()

    /** The local provider used as the main model instead of Claude, or null (Claude / gateway). */
    fun mainLocal(): LocalProvider? {
        val s = ClaudeAiSettings.get()
        val name = s.mainProvider.trim()
        if (name.isEmpty()) return null
        val p = s.localProviders.firstOrNull { it.name.trim().equals(name, ignoreCase = true) }
        if (p == null || !LocalModelClient.isValidUrl(p.baseUrl) || p.defaultModel.isBlank()) {
            PluginLog.warn("gateway", "main provider \"$name\" is missing or invalid (needs a valid URL and a default model); using Claude")
            return null
        }
        return p
    }

    /** Variables to set: local main model first, else the gateway; empty when both are off or misconfigured. */
    fun overrides(): Map<String, String> {
        val s = ClaudeAiSettings.get()
        mainLocal()?.let { p ->
            val model = p.defaultModel.trim()
            return buildMap {
                put("ANTHROPIC_BASE_URL", LocalModelClient.anthropicBase(p))
                put("ANTHROPIC_AUTH_TOKEN", LocalProviderSecret.get(p.name) ?: "local")
                put("ANTHROPIC_API_KEY", "")
                put("ANTHROPIC_MODEL", model)
                put("ANTHROPIC_SMALL_FAST_MODEL", model)
                put("ANTHROPIC_DEFAULT_OPUS_MODEL", model)
                put("ANTHROPIC_DEFAULT_SONNET_MODEL", model)
                put("ANTHROPIC_DEFAULT_HAIKU_MODEL", model)
                put("CLAUDE_CODE_SUBAGENT_MODEL", model)
            }
        }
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

    fun describe(overrides: Map<String, String>): String {
        val base = overrides["ANTHROPIC_BASE_URL"] ?: return "gateway=off"
        // Local mode is the only one that sets the Opus default-model variable.
        if (overrides.containsKey("CLAUDE_CODE_SUBAGENT_MODEL")) {
            val name = ClaudeAiSettings.get().mainProvider.trim()
            return "main=local($name@${host(base)})"
        }
        return "gateway=on(${host(base)})"
    }
}
