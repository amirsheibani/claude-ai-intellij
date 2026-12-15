package ir.claudeai.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.util.xmlb.XmlSerializerUtil
import com.intellij.util.xmlb.annotations.Attribute
import com.intellij.util.xmlb.annotations.Tag
import com.intellij.util.xmlb.annotations.XCollection

@State(name = "ClaudeAiSettings", storages = [Storage("claude-ai.xml")])
class ClaudeAiSettings : PersistentStateComponent<ClaudeAiSettings.State> {

    class State {
        /** Path to the `claude` executable. Empty = auto-detect. */
        var cliPath: String = ""
        /** Empty = Claude Code default model. e.g. "sonnet", "opus". */
        var model: String = ""
        /** Empty = CLI default. low | medium | high | xhigh | max */
        var effort: String = ""
        /** default | acceptEdits | bypassPermissions (plan is a chat mode, see [chatMode]) */
        var permissionMode: String = "default"
        /** Chat mode: "plan" (Claude plans first, user approves) or "agent" (uses [permissionMode]). */
        var chatMode: String = "agent"
        /** Open proposed edits in the IDE diff viewer automatically. */
        var autoOpenDiff: Boolean = true
        /** Share the current file / selection with Claude on every message. */
        var shareSelection: Boolean = true
        /** Guard: safety rules for tool calls. */
        var guardEnabled: Boolean = true
        var guardDisabledRules: List<String> = emptyList()
        /** Exact commands / paths the user whitelisted from Guard. */
        var guardWhitelist: List<String> = emptyList()
        /** Keep the chat scrolled to the bottom while Claude writes. */
        var autoFollow: Boolean = true

        /** UI language: "en" (default) or "fa". */
        var language: String = "en"
        /** Ask Claude to answer in the language the user writes in (Persian or English). */
        var matchReplyLanguage: Boolean = true
        /** Replace Arabic ي/ك with Persian ی/ک before sending. */
        var normalizeArabicChars: Boolean = true
        /** Optional HTTPS proxy passed to the CLI, e.g. http://127.0.0.1:10809 */
        var httpsProxy: String = ""
        /** Route the CLI through an Anthropic-compatible gateway (API key lives in PasswordSafe, see GatewaySecret). */
        var gatewayEnabled: Boolean = false
        /** Gateway base URL, e.g. https://api.example.com */
        var gatewayBaseUrl: String = ""
        /** Optional ANTHROPIC_MODEL for the gateway. */
        var gatewayModel: String = ""
        /** Optional ANTHROPIC_SMALL_FAST_MODEL for the gateway. */
        var gatewaySmallModel: String = ""
        /** Extra CLI arguments, e.g. --add-dir ../shared */
        var extraArgs: String = ""
        /** Let Claude delegate subtasks to local OpenAI-compatible models (tool `local_agent`). */
        var localAgentsEnabled: Boolean = false
        @get:XCollection(style = XCollection.Style.v2)
        var localProviders: MutableList<LocalProvider> = mutableListOf()
        /** Name of a local provider used as the main model instead of Claude; empty = Claude. */
        var mainProvider: String = ""
        var localAgentMaxSteps: Int = 20
        var localAgentTimeoutSec: Int = 120
        var fontSize: Int = 14
        var sendOnEnter: Boolean = true
    }

    private var myState = State()

    override fun getState(): State = myState

    override fun loadState(state: State) {
        XmlSerializerUtil.copyBean(state, myState)
        // Migration: "plan" used to be a permission mode; it is now a chat mode.
        if (myState.permissionMode == "plan") {
            myState.chatMode = "plan"
            myState.permissionMode = "default"
        }
    }

    companion object {
        fun get(): State =
            ApplicationManager.getApplication().getService(ClaudeAiSettings::class.java).state
    }
}

@Tag("localProvider")
class LocalProvider {
    @get:Attribute var name: String = ""
    /** e.g. http://localhost:11434/v1 or http://192.168.1.10:1234/v1 */
    @get:Attribute var baseUrl: String = ""
    @get:Attribute var defaultModel: String = ""
    @get:Attribute var allowEdits: Boolean = true
    /** Optional Anthropic Messages base URL; empty = derived from baseUrl. */
    @get:Attribute var anthropicUrl: String = ""
    fun copy() = LocalProvider().also { it.name = name; it.baseUrl = baseUrl; it.defaultModel = defaultModel; it.allowEdits = allowEdits; it.anthropicUrl = anthropicUrl }
    override fun equals(other: Any?) = other is LocalProvider && other.name == name && other.baseUrl == baseUrl && other.defaultModel == defaultModel && other.allowEdits == allowEdits && other.anthropicUrl == anthropicUrl
    override fun hashCode() = listOf(name, baseUrl, defaultModel, allowEdits, anthropicUrl).hashCode()
}
