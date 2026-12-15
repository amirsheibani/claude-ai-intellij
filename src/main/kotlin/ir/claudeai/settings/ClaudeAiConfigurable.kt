package ir.claudeai.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.options.BoundConfigurable
import com.intellij.openapi.ui.DialogPanel
import com.intellij.ui.SimpleListCellRenderer
import com.intellij.ui.ToolbarDecorator
import com.intellij.ui.dsl.builder.Align
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.bindIntText
import com.intellij.ui.dsl.builder.bindItem
import com.intellij.ui.dsl.builder.bindSelected
import com.intellij.ui.dsl.builder.bindText
import com.intellij.ui.dsl.builder.panel
import com.intellij.ui.table.JBTable
import com.intellij.util.ui.ColumnInfo
import com.intellij.util.ui.ListTableModel
import ir.claudeai.I18n.tr
import ir.claudeai.cli.LocalModelClient
import java.awt.Dimension
import javax.swing.DefaultComboBoxModel
import javax.swing.JLabel
import javax.swing.JPasswordField

class ClaudeAiConfigurable : BoundConfigurable("ClaudeAi") {

    private val s get() = ClaudeAiSettings.get()
    private var apiKeyField: JPasswordField? = null
    private var localKeyField: JPasswordField? = null
    private var providerTable: JBTable? = null
    private val providerModel = ListTableModel<LocalProvider>(
        stringCol(tr("Name", "نام"), { it.name }) { p, v -> p.name = v },
        stringCol(tr("Base URL", "آدرس پایه"), { it.baseUrl }) { p, v -> p.baseUrl = v },
        stringCol(tr("Anthropic URL", "آدرس Anthropic"), { it.anthropicUrl }) { p, v -> p.anthropicUrl = v },
        stringCol(tr("Default model", "مدل پیش‌فرض"), { it.defaultModel }) { p, v -> p.defaultModel = v },
        object : ColumnInfo<LocalProvider, Boolean>(tr("Allow edits", "اجازهٔ ویرایش")) {
            override fun valueOf(item: LocalProvider) = item.allowEdits
            override fun isCellEditable(item: LocalProvider) = true
            override fun getColumnClass(): Class<*> = java.lang.Boolean::class.java
            override fun setValue(item: LocalProvider, value: Boolean) { item.allowEdits = value }
        },
    )

    private val mainModel = DefaultComboBoxModel<String>()

    private fun refreshMainModel() {
        val keep = mainModel.selectedItem as? String ?: s.mainProvider
        val names = providerModel.items.map { it.name.trim() }.filter { it.isNotEmpty() }.distinct()
        mainModel.removeAllElements()
        mainModel.addElement("")
        names.forEach { mainModel.addElement(it) }
        mainModel.selectedItem = if (keep in names) keep else ""
    }

    override fun isModified(): Boolean = super.isModified() ||
        apiKeyField?.password?.isNotEmpty() == true ||
        localKeyField?.password?.isNotEmpty() == true ||
        providerModel.items != s.localProviders

    override fun reset() {
        super.reset()
        providerModel.items = s.localProviders.map { it.copy() }.toMutableList()
        mainModel.selectedItem = s.mainProvider
        refreshMainModel()
    }

    override fun apply() {
        super.apply()
        applyLocalProviders()
        if (s.localProviders.none { it.name == s.mainProvider }) s.mainProvider = ""
        val field = apiKeyField ?: return
        val key = String(field.password).trim()
        if (key.isEmpty()) return
        field.text = ""
        // PasswordSafe may block; keep it off the EDT.
        ApplicationManager.getApplication().executeOnPooledThread { GatewaySecret.set(key) }
    }

    private fun applyLocalProviders() {
        providerTable?.let { if (it.isEditing) it.cellEditor?.stopCellEditing() }
        val selectedName = providerTable?.selectedRow?.takeIf { it >= 0 }
            ?.let { providerModel.items.getOrNull(it)?.name?.trim() }
        val cleaned = providerModel.items
            .filter { it.name.isNotBlank() && it.baseUrl.isNotBlank() }
            .map { p -> p.copy().also { it.name = p.name.trim(); it.baseUrl = p.baseUrl.trim(); it.anthropicUrl = p.anthropicUrl.trim(); it.defaultModel = p.defaultModel.trim() } }
            .toMutableList()
        s.localProviders = cleaned
        providerModel.items = cleaned.map { it.copy() }.toMutableList()

        val field = localKeyField ?: return
        val key = String(field.password).trim()
        if (key.isEmpty()) return
        field.text = ""
        val name = cleaned.firstOrNull { it.name == selectedName }?.name ?: cleaned.firstOrNull()?.name ?: return
        // PasswordSafe may block; keep it off the EDT.
        ApplicationManager.getApplication().executeOnPooledThread { LocalProviderSecret.set(name, key) }
    }

    private fun testConnection(result: JLabel) {
        providerTable?.let { if (it.isEditing) it.cellEditor?.stopCellEditing() }
        val row = providerTable?.selectedRow?.takeIf { it >= 0 } ?: 0
        val p = providerModel.items.getOrNull(row)
        if (p == null) {
            result.text = tr("Add a provider first.", "ابتدا یک provider اضافه کنید.")
            return
        }
        val url = p.baseUrl.trim()
        val name = p.name.trim()
        if (!LocalModelClient.isValidUrl(url)) {
            result.text = tr("Invalid URL: it must start with http:// or https://", "آدرس نامعتبر است؛ باید با http:// یا https:// شروع شود.")
            return
        }
        result.text = tr("Testing $name…", "در حال آزمایش $name…")
        ApplicationManager.getApplication().executeOnPooledThread {
            val text = try {
                val models = LocalModelClient(url, LocalProviderSecret.get(name), 15).listModels()
                tr("OK: ${models.size} models: ", "موفق: ${models.size} مدل: ") +
                    models.take(5).joinToString(", ") + if (models.size > 5) "…" else ""
            } catch (e: Exception) {
                tr("Failed: ", "ناموفق: ") + (e.message ?: e.javaClass.simpleName)
            }
            ApplicationManager.getApplication().invokeLater({ result.text = text }, ModalityState.any())
        }
    }

    private fun testAnthropic(result: JLabel) {
        providerTable?.let { if (it.isEditing) it.cellEditor?.stopCellEditing() }
        val row = providerTable?.selectedRow?.takeIf { it >= 0 } ?: 0
        val p = providerModel.items.getOrNull(row)
        if (p == null) {
            result.text = tr("Add a provider first.", "ابتدا یک provider اضافه کنید.")
            return
        }
        val model = p.defaultModel.trim()
        if (model.isBlank()) {
            result.text = tr("Set a default model for this provider first.", "ابتدا برای این provider یک مدل پیش‌فرض تعیین کنید.")
            return
        }
        val name = p.name.trim()
        val snapshot = p.copy()
        result.text = tr("Testing Anthropic API for $name…", "در حال آزمایش API ‏Anthropic برای $name…")
        ApplicationManager.getApplication().executeOnPooledThread {
            val text = try {
                val base = LocalModelClient.anthropicBase(snapshot)
                val reply = LocalModelClient.testAnthropic(base, LocalProviderSecret.get(name), model, 30)
                tr("Anthropic API OK ($base): $reply", "API ‏Anthropic موفق ($base): $reply")
            } catch (e: Exception) {
                tr("Anthropic API failed: ", "API ‏Anthropic ناموفق: ") + (e.message ?: e.javaClass.simpleName)
            }
            ApplicationManager.getApplication().invokeLater({ result.text = text }, ModalityState.any())
        }
    }

    private fun newProviderName(): String {
        val names = providerModel.items.map { it.name }.toSet()
        var n = "ollama"
        var i = 2
        while (n in names) n = "ollama-${i++}"
        return n
    }

    override fun createPanel(): DialogPanel = panel {
        group(tr("Connection to Claude Code", "اتصال به Claude Code")) {
            row(tr("claude CLI path:", "مسیر claude CLI:")) {
                textField()
                    .align(AlignX.FILL)
                    .bindText(s::cliPath)
                    .comment(
                        tr(
                            "Empty = auto-detect (PATH, ~/.local/bin, ~/.claude/local, ...)",
                            "خالی = تشخیص خودکار (PATH، ‎~/.local/bin، ‎~/.claude/local و ...)",
                        )
                    )
            }
            row(tr("Model:", "مدل:")) {
                textField()
                    .bindText(s::model)
                    .comment(tr("Empty = default model. Example: sonnet or opus", "خالی = مدل پیش‌فرض. مثال: sonnet یا opus"))
            }
            row(tr("Permission mode:", "حالت دسترسی:")) {
                comboBox(PERMISSION_MODES)
                    .bindItem({ s.permissionMode }, { s.permissionMode = it ?: "default" })
                    .comment(
                        tr(
                            "default: asks before every edit and command · acceptEdits: edits files without asking · " +
                                "bypassPermissions: everything allowed (use with care)",
                            "default: برای هر ویرایش و دستور از شما اجازه گرفته می‌شود · acceptEdits: ویرایش فایل‌ها بدون پرسش · " +
                                "bypassPermissions: همه چیز مجاز (با احتیاط)",
                        )
                    )
            }
            row(tr("Default chat mode:", "حالت پیش‌فرض گفتگو:")) {
                comboBox(CHAT_MODES)
                    .bindItem({ s.chatMode }, { s.chatMode = it ?: "agent" })
                    .comment(
                        tr(
                            "agent: Claude works directly · plan: Claude plans first and you approve before it changes anything",
                            "agent: Claude مستقیم کار می‌کند · plan: Claude ابتدا برنامه می‌دهد و پیش از هر تغییر، شما تأیید می‌کنید",
                        )
                    )
            }
            row {
                checkBox(tr("Open proposed changes in the Diff Viewer automatically", "نمایش خودکار تغییرات پیشنهادی در Diff Viewer"))
                    .bindSelected(s::autoOpenDiff)
            }
            row {
                checkBox(tr("Share the open file and selected text with Claude", "اشتراک خودکار فایل باز و متن انتخاب‌شده با Claude"))
                    .bindSelected(s::shareSelection)
            }
            row(tr("HTTPS proxy:", "پراکسی HTTPS:")) {
                textField()
                    .align(AlignX.FILL)
                    .bindText(s::httpsProxy)
                    .comment(tr("Optional, e.g. http://127.0.0.1:10809", "اختیاری، مثال: http://127.0.0.1:10809"))
            }
            row(tr("Extra arguments:", "آرگومان‌های اضافه:")) {
                textField()
                    .align(AlignX.FILL)
                    .bindText(s::extraArgs)
                    .comment(tr("Example: --add-dir ../shared", "مثال: --add-dir ../shared"))
            }
        }
        group(tr("Gateway", "Gateway")) {
            row {
                checkBox(tr("Use a gateway instead of the Claude Code login", "استفاده از gateway به‌جای ورود Claude Code"))
                    .bindSelected(s::gatewayEnabled)
                    .comment(
                        tr(
                            "Also switchable from the gateway button in the chat. Remove ANTHROPIC_* variables from " +
                                "the \"env\" block of ~/.claude/settings.json, otherwise they override this switch.",
                            "از دکمهٔ gateway در چت هم قابل تغییر است. متغیرهای ANTHROPIC_* را از بلوک \"env\" در " +
                                "‎~/.claude/settings.json حذف کنید، وگرنه این گزینه را بی‌اثر می‌کنند.",
                        )
                    )
            }
            row(tr("Base URL:", "آدرس پایه:")) {
                textField()
                    .align(AlignX.FILL)
                    .bindText(s::gatewayBaseUrl)
                    .comment(tr("e.g. https://api.example.com", "مثال: https://api.example.com"))
            }
            row(tr("API key:", "کلید API:")) {
                apiKeyField = passwordField()
                    .align(AlignX.FILL)
                    .comment(
                        tr(
                            "Stored in the IDE password safe. Leave empty to keep the saved key.",
                            "در password safe محیط IDE ذخیره می‌شود. برای نگه داشتن کلید قبلی خالی بگذارید.",
                        )
                    ).component
            }
            row(tr("Model:", "مدل:")) {
                textField()
                    .bindText(s::gatewayModel)
                    .comment(tr("Optional, ANTHROPIC_MODEL", "اختیاری، ANTHROPIC_MODEL"))
            }
            row(tr("Small/fast model:", "مدل کوچک و سریع:")) {
                textField()
                    .bindText(s::gatewaySmallModel)
                    .comment(tr("Optional, ANTHROPIC_SMALL_FAST_MODEL", "اختیاری، ANTHROPIC_SMALL_FAST_MODEL"))
            }
        }
        group(tr("Local models", "مدل‌های لوکال")) {
            row {
                checkBox(
                    tr(
                        "Let Claude delegate subtasks to local models (OpenAI-compatible: Ollama, LM Studio, ...)",
                        "Claude بتواند زیرکارها را به مدل‌های لوکال بسپارد (سازگار با OpenAI: ‏Ollama، ‏LM Studio و ...)",
                    )
                ).bindSelected(s::localAgentsEnabled)
                    .comment(
                        tr(
                            "Claude calls the local_agent tool. Reading project files is free; every edit needs your " +
                                "approval in the chat. Also switchable from the LA button in the chat.",
                            "Claude ابزار local_agent را صدا می‌زند. خواندن فایل‌های پروژه آزاد است، ولی هر ویرایش " +
                                "به تأیید شما در چت نیاز دارد. از دکمهٔ LA در چت هم قابل تغییر است.",
                        )
                    )
            }
            providerModel.items = s.localProviders.map { it.copy() }.toMutableList()
            providerModel.addTableModelListener { refreshMainModel() }
            refreshMainModel()
            val table = JBTable(providerModel).also { providerTable = it }
            val decorator = ToolbarDecorator.createDecorator(table)
                .setAddAction {
                    if (table.isEditing) table.cellEditor?.stopCellEditing()
                    providerModel.addRow(LocalProvider().also {
                        it.name = newProviderName()
                        it.baseUrl = "http://localhost:11434/v1"
                    })
                    val last = providerModel.rowCount - 1
                    table.selectionModel.setSelectionInterval(last, last)
                }
            row {
                cell(decorator.createPanel().also { it.preferredSize = Dimension(it.preferredSize.width, 150) })
                    .align(Align.FILL)
                    .comment(
                        tr(
                            "Ollama: http://localhost:11434/v1 · Magnitude: http://127.0.0.1:10100/inference/v1 " +
                                "(use the exact model id from Test connection). Anthropic URL is optional and only needed " +
                                "for the main-model mode; empty = derived (.../inference/anthropic for Magnitude, " +
                                "without /v1 for Ollama).",
                            "Ollama: http://localhost:11434/v1 ‏· Magnitude: http://127.0.0.1:10100/inference/v1 " +
                                "(شناسهٔ دقیق مدل را از «آزمایش اتصال» بردارید). آدرس Anthropic اختیاری است و فقط برای " +
                                "حالت مدل اصلی لازم می‌شود؛ خالی = خودکار (برای Magnitude ‏.../inference/anthropic، " +
                                "برای Ollama بدون /v1).",
                        )
                    )
            }.resizableRow()
            row(tr("Main model:", "مدل اصلی:")) {
                comboBox(
                    mainModel,
                    SimpleListCellRenderer.create("") { v ->
                        if (v.isNullOrEmpty()) tr("Claude (default)", "Claude (پیش‌فرض)") else v
                    },
                ).bindItem({ s.mainProvider }, { s.mainProvider = it ?: "" })
                    .comment(
                        tr(
                            "Runs Claude Code against this local model instead of Claude (e.g. when you hit a limit). " +
                                "Needs the Anthropic Messages API: Ollama ≥ 0.14 or Magnitude. Use a strong coding model " +
                                "and a large context (Ollama: OLLAMA_CONTEXT_LENGTH=32768 or more). Changing it starts a " +
                                "new session. Also switchable from the model menu in the chat.",
                            "Claude Code را به‌جای Claude روی این مدل لوکال اجرا می‌کند (مثلاً وقتی به محدودیت خوردید). " +
                                "به Anthropic Messages API نیاز دارد: ‏Ollama نسخهٔ ۰٫۱۴ به بالا یا Magnitude. از یک مدل " +
                                "کدنویسی قوی و context بزرگ استفاده کنید (Ollama: ‏OLLAMA_CONTEXT_LENGTH=32768 یا بیشتر). " +
                                "با تغییر آن، جلسهٔ جدیدی شروع می‌شود. از منوی مدل در چت هم قابل تغییر است.",
                        )
                    )
            }
            row(tr("API key:", "کلید API:")) {
                localKeyField = passwordField()
                    .align(AlignX.FILL)
                    .comment(
                        tr(
                            "For the selected provider (optional). Stored in the IDE password safe; leave empty to keep " +
                                "the saved key. Ollama needs none.",
                            "برای provider انتخاب‌شده (اختیاری). در password safe محیط IDE ذخیره می‌شود؛ برای نگه داشتن " +
                                "کلید قبلی خالی بگذارید. Ollama کلید لازم ندارد.",
                        )
                    ).component
            }
            row {
                val result = JLabel("")
                button(tr("Test connection", "آزمایش اتصال")) { testConnection(result) }
                button(tr("Test Anthropic API", "آزمایش API ‏Anthropic")) { testAnthropic(result) }
                cell(result)
            }
            row(tr("Max steps per task:", "حداکثر قدم برای هر کار:")) {
                intTextField(1..100).bindIntText(s::localAgentMaxSteps)
            }
            row(tr("Request timeout (seconds):", "مهلت هر درخواست (ثانیه):")) {
                intTextField(10..1800).bindIntText(s::localAgentTimeoutSec)
            }
        }
        group(tr("Language and Appearance", "زبان و ظاهر")) {
            row(tr("Interface language:", "زبان رابط کاربری:")) {
                comboBox(LANGUAGES, SimpleListCellRenderer.create("") { if (it == "fa") "فارسی (Persian)" else "English" })
                    .bindItem({ s.language }, { s.language = it ?: "en" })
                    .comment(tr("Also switchable from the globe button next to Send.", "از دکمهٔ کره کنار «ارسال» هم قابل تغییر است."))
            }
            row {
                checkBox(
                    tr(
                        "Reply in the language I write in (Persian or English)",
                        "پاسخ به همان زبانی باشد که می‌نویسم (فارسی یا انگلیسی)",
                    )
                ).bindSelected(s::matchReplyLanguage)
            }
            row {
                checkBox(tr("Convert Arabic \"ي\" and \"ك\" to Persian \"ی\" and \"ک\"", "تبدیل «ي» و «ك» عربی به «ی» و «ک» فارسی"))
                    .bindSelected(s::normalizeArabicChars)
            }
            row {
                checkBox(tr("Send with Enter (new line with Shift+Enter)", "ارسال با Enter (خط جدید با Shift+Enter)"))
                    .bindSelected(s::sendOnEnter)
            }
            row(tr("Font size:", "اندازه فونت:")) {
                intTextField(10..28).bindIntText(s::fontSize)
            }
        }
    }

    companion object {
        private fun stringCol(title: String, get: (LocalProvider) -> String, set: (LocalProvider, String) -> Unit) =
            object : ColumnInfo<LocalProvider, String>(title) {
                override fun valueOf(item: LocalProvider) = get(item)
                override fun isCellEditable(item: LocalProvider) = true
                override fun setValue(item: LocalProvider, value: String) = set(item, value)
            }

        val PERMISSION_MODES = listOf("default", "acceptEdits", "bypassPermissions")
        val CHAT_MODES = listOf("agent", "plan")
        val LANGUAGES = listOf("en", "fa")
    }
}
