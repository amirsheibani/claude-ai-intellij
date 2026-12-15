package ir.claudeai.cli

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VfsUtil
import ir.claudeai.I18n
import ir.claudeai.PluginLog
import ir.claudeai.ide.Guard
import ir.claudeai.ide.IdeTools
import ir.claudeai.ide.PermissionBroker
import ir.claudeai.settings.ClaudeAiSettings
import ir.claudeai.settings.LocalProvider
import ir.claudeai.settings.LocalProviderSecret
import java.io.File
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes
import java.util.UUID

/**
 * Runs a function-calling agent loop against a local OpenAI-compatible model on behalf of Claude
 * (MCP tool `local_agent`). All work is blocking: call off the EDT.
 */
class LocalAgentRunner(private val project: Project, private val chatId: String, private val events: Events) {

    /** kind: start | tool | text | done | error */
    fun interface Events { fun emit(kind: String, name: String, detail: String) }

    private class ToolError(message: String) : Exception(message)

    private val changed = LinkedHashSet<String>()
    private val root: File by lazy { File(project.basePath ?: ".").canonicalFile }

    /** Blocking; call off the EDT. Throws InterruptedException when cancelled. Returns the text handed back to Claude. */
    fun run(task: String, providerName: String?, model: String?, files: List<String>): String {
        val s = ClaudeAiSettings.get()
        if (!s.localAgentsEnabled || s.localProviders.isEmpty()) {
            return "ERROR: local agents are disabled or no provider is configured."
        }
        val provider: LocalProvider = providerName?.takeIf { it.isNotBlank() }
            ?.let { n -> s.localProviders.firstOrNull { it.name.equals(n.trim(), ignoreCase = true) } }
            ?: s.localProviders.first()
        val modelId = model?.takeIf { it.isNotBlank() } ?: provider.defaultModel
        if (modelId.isBlank()) return "ERROR: no model given and provider '${provider.name}' has no default model."
        if (!LocalModelClient.isValidUrl(provider.baseUrl)) {
            return "ERROR: provider '${provider.name}' has an invalid base URL (must start with http:// or https://)."
        }
        val maxSteps = s.localAgentMaxSteps.coerceIn(1, 100)
        val client = LocalModelClient(provider.baseUrl, LocalProviderSecret.get(provider.name), s.localAgentTimeoutSec.coerceAtLeast(5))

        events.emit("start", "${provider.name}/$modelId", task)
        PluginLog.info("local-agent", "start provider=${provider.name} model=$modelId maxSteps=$maxSteps")
        changed.clear()
        var steps = 0
        try {
            val messages = JsonArray()
            messages.add(msg("system", systemPrompt(provider)))
            messages.add(msg("user", buildUserMessage(task, files)))
            val tools = toolSchemas(provider.allowEdits)

            var useTools = true
            var note = ""
            var answerRaw: String? = null
            while (answerRaw == null) {
                if (Thread.currentThread().isInterrupted) throw InterruptedException("cancelled")
                if (steps >= maxSteps) {
                    messages.add(msg("user", "Step limit reached. Without calling any more tools, give your final answer now: the result and a summary of any changes."))
                    steps++
                    answerRaw = contentOf(client.chat(modelId, messages, null))
                    break
                }
                steps++
                val reply = try {
                    client.chat(modelId, messages, if (useTools) tools else null)
                } catch (e: LocalModelException) {
                    if (e.toolsUnsupported && useTools && steps == 1) {
                        useTools = false
                        note = "(Note: the model does not support tool calling; it answered without reading the project.)\n"
                        events.emit("text", "", I18n.tr("model has no tool support; text-only mode", "مدل از ابزار پشتیبانی نمی‌کند؛ حالت متنی"))
                        steps = 0
                        continue
                    }
                    throw e
                }
                messages.add(reply.deepCopy())
                val calls = reply.get("tool_calls")?.takeIf { it.isJsonArray }?.asJsonArray
                if (!useTools || calls == null || calls.size() == 0) {
                    answerRaw = contentOf(reply)
                    break
                }
                val text = contentOf(reply)
                if (text.isNotBlank()) events.emit("text", "", text)
                for (c in calls) {
                    if (Thread.currentThread().isInterrupted) throw InterruptedException("cancelled")
                    val call = c.asJsonObject
                    val fn = call.getAsJsonObject("function") ?: JsonObject()
                    val fnName = fn.get("name")?.asString.orEmpty()
                    val id = call.get("id")?.takeIf { it.isJsonPrimitive }?.asString ?: ("call_" + UUID.randomUUID())
                    val (args, parseErr) = parseArgs(fn.get("arguments"))
                    events.emit("tool", fnName, summarize(args))
                    val result = if (parseErr != null) "ERROR: $parseErr" else execute(fnName, args, provider)
                    messages.add(JsonObject().apply {
                        addProperty("role", "tool")
                        addProperty("tool_call_id", id)
                        addProperty("content", truncate(result, MAX_RESULT))
                    })
                }
            }

            val answer = stripThink(answerRaw ?: "").ifBlank { "(the local model returned an empty answer)" }
            events.emit("done", "", answer.take(300))
            PluginLog.info("local-agent", "done provider=${provider.name} model=$modelId steps=$steps changed=${changed.size}")
            return buildString {
                append("[local agent ${provider.name}/$modelId · $steps steps]\n")
                append(note).append(answer)
                if (changed.isNotEmpty()) {
                    append("\n\nFiles changed by the local agent: ").append(changed.joinToString(", "))
                    append("\n(Please review these changes before relying on them.)")
                }
            }
        } catch (e: InterruptedException) {
            throw e
        } catch (e: Exception) {
            val m = e.message ?: e.javaClass.simpleName
            PluginLog.warn("local-agent", "failed provider=${provider.name} model=$modelId steps=$steps: $m")
            events.emit("error", "", m)
            return "ERROR: local agent failed: $m"
        }
    }

    // ------------------------------------------------------------------ prompt

    private fun systemPrompt(p: LocalProvider) = buildString {
        append("You are a concise coding sub-agent working inside the project at: ${project.basePath}\n")
        append("Use the provided tools to read and search the code. Paths are relative to the project root.\n")
        if (p.allowEdits) {
            append("You may edit files with edit_file / write_file, but every edit needs the user's approval and may be denied; if denied, do not retry the same edit.\n")
        } else {
            append("Editing is NOT allowed for this provider: only read and report.\n")
        }
        append("When done, reply with a concise final answer containing the requested result and a summary of any changes you made.")
    }

    private fun buildUserMessage(task: String, files: List<String>): String = buildString {
        append(task)
        for (f in files) {
            append("\n\n--- file: ").append(f).append(" ---\n")
            try {
                val file = resolve(f)
                guardRead(file)
                append(truncate(currentText(file), 50 * 1024))
            } catch (e: ToolError) {
                append("(could not attach: ").append(e.message).append(")")
            } catch (e: IOException) {
                append("(could not attach: ").append(e.message).append(")")
            }
        }
    }

    // ------------------------------------------------------------------ tool schemas

    private fun toolSchemas(allowEdits: Boolean): JsonArray {
        val arr = JsonArray()
        arr.add(schema("read_file", "Read a text file with line numbers.",
            mapOf("path" to ("string" to "File path relative to the project root"),
                "start_line" to ("integer" to "First line (1-based, optional)"),
                "end_line" to ("integer" to "Last line (optional)")), listOf("path")))
        arr.add(schema("list_dir", "List a directory (directories end with '/').",
            mapOf("path" to ("string" to "Directory relative to the project root (default: root)")), emptyList()))
        arr.add(schema("search_text", "Search text in project files; returns path:line: text.",
            mapOf("query" to ("string" to "Text or regex to find"),
                "path" to ("string" to "Subdirectory or file to search (optional)"),
                "regex" to ("boolean" to "Treat query as a regular expression")), listOf("query")))
        arr.add(schema("get_diagnostics", "IDE errors/warnings for a file (or all open files).",
            mapOf("path" to ("string" to "File path relative to the project root (optional)")), emptyList()))
        if (allowEdits) {
            arr.add(schema("edit_file", "Replace one exact occurrence of old_string with new_string (needs user approval).",
                mapOf("path" to ("string" to "File path"),
                    "old_string" to ("string" to "Exact text to replace; must occur exactly once"),
                    "new_string" to ("string" to "Replacement text")), listOf("path", "old_string", "new_string")))
            arr.add(schema("write_file", "Create or overwrite a file (needs user approval).",
                mapOf("path" to ("string" to "File path"), "content" to ("string" to "Full file content")), listOf("path", "content")))
        }
        return arr
    }

    private fun schema(name: String, desc: String, props: Map<String, Pair<String, String>>, required: List<String>) =
        JsonObject().apply {
            addProperty("type", "function")
            add("function", JsonObject().apply {
                addProperty("name", name)
                addProperty("description", desc)
                add("parameters", JsonObject().apply {
                    addProperty("type", "object")
                    add("properties", JsonObject().apply {
                        props.forEach { (k, v) -> add(k, JsonObject().apply { addProperty("type", v.first); addProperty("description", v.second) }) }
                    })
                    add("required", JsonArray().also { a -> required.forEach { a.add(it) } })
                })
            })
        }

    // ------------------------------------------------------------------ tool execution

    private fun execute(name: String, a: JsonObject, provider: LocalProvider): String = try {
        when (name) {
            "read_file" -> readFile(a)
            "list_dir" -> listDir(a)
            "search_text" -> searchText(a)
            "get_diagnostics" -> diagnostics(a)
            "edit_file" -> if (provider.allowEdits) editFile(a) else "ERROR: editing is not allowed"
            "write_file" -> if (provider.allowEdits) writeFile(a) else "ERROR: editing is not allowed"
            else -> "ERROR: unknown tool '$name'"
        }
    } catch (e: ToolError) {
        "ERROR: ${e.message}"
    } catch (e: InterruptedException) {
        throw e
    } catch (e: Exception) {
        "ERROR: ${e.message ?: e.javaClass.simpleName}"
    }

    private fun str(a: JsonObject, k: String): String? = a.get(k)?.takeIf { it.isJsonPrimitive }?.asString

    private fun resolve(p: String?): File {
        val raw = p?.takeIf { it.isNotBlank() } ?: "."
        val f = File(raw).let { if (it.isAbsolute) it else File(root, raw) }.canonicalFile
        if (f.path != root.path && !f.path.startsWith(root.path + File.separator)) {
            throw ToolError("path is outside the project: $raw")
        }
        return f
    }

    private fun rel(f: File): String = if (f.path == root.path) "." else f.path.removePrefix(root.path + File.separator)

    private fun guardRead(f: File) {
        val input = JsonObject().apply { addProperty("file_path", f.path) }
        val rule = Guard.evaluate(chatId, "Read", input, project.basePath)
        if (rule != null) throw ToolError("Blocked by IDE Guard rule '${rule.id}'")
    }

    /** Document text when the file has unsaved changes in the IDE, else disk. */
    private fun currentText(f: File): String {
        val vf = LocalFileSystem.getInstance().findFileByIoFile(f)
        val doc = vf?.let { v -> ReadAction.compute<String?, RuntimeException> { FileDocumentManager.getInstance().getCachedDocument(v)?.text } }
        return (doc ?: f.readText()).replace("\r\n", "\n")
    }

    private fun readFile(a: JsonObject): String {
        val f = resolve(str(a, "path"))
        guardRead(f)
        if (!f.isFile) throw ToolError("not a file: ${rel(f)}")
        val lines = currentText(f).split('\n')
        val start = (a.get("start_line")?.asInt ?: 1).coerceAtLeast(1)
        val end = (a.get("end_line")?.asInt ?: lines.size).coerceAtMost(lines.size)
        val sb = StringBuilder()
        var n = 0
        for (i in start..end) {
            if (n >= 2000 || sb.length > 100 * 1024) { sb.append("... (truncated)"); break }
            sb.append(i).append('\t').append(lines[i - 1]).append('\n')
            n++
        }
        return sb.toString()
    }

    private fun listDir(a: JsonObject): String {
        val d = resolve(str(a, "path"))
        guardRead(d)
        if (!d.isDirectory) throw ToolError("not a directory: ${rel(d)}")
        val all = d.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name })) ?: emptyList()
        val out = all.take(500).joinToString("\n") { it.name + if (it.isDirectory) "/" else "" }
        return if (all.size > 500) "$out\n... (${all.size - 500} more)" else out.ifEmpty { "(empty)" }
    }

    private fun searchText(a: JsonObject): String {
        val query = str(a, "query")?.takeIf { it.isNotEmpty() } ?: throw ToolError("query is required")
        val start = resolve(str(a, "path"))
        guardRead(start)
        val rx = if (a.get("regex")?.asBoolean == true) {
            try { Regex(query) } catch (e: Exception) { throw ToolError("invalid regex: ${e.message}") }
        } else null
        val matches = ArrayList<String>()
        val walker = object : SimpleFileVisitor<Path>() {
            override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                if (Thread.currentThread().isInterrupted) return FileVisitResult.TERMINATE
                return if (dir.fileName?.toString() in SKIP_DIRS && dir.toFile() != start) FileVisitResult.SKIP_SUBTREE else FileVisitResult.CONTINUE
            }

            override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                if (matches.size >= 100) return FileVisitResult.TERMINATE
                if (!attrs.isRegularFile || attrs.size() > 1024 * 1024) return FileVisitResult.CONTINUE
                val f = file.toFile()
                try {
                    val head = f.inputStream().use { it.readNBytes(8192) }
                    if (head.any { it == 0.toByte() }) return FileVisitResult.CONTINUE
                    var guarded = false
                    f.useLines { seq ->
                        seq.forEachIndexed { i, line ->
                            if (matches.size >= 100) return@forEachIndexed
                            val hit = if (rx != null) rx.containsMatchIn(line) else line.contains(query, ignoreCase = true)
                            if (hit) {
                                if (!guarded) {
                                    guarded = true
                                    val rule = Guard.evaluate(chatId, "Read", JsonObject().apply { addProperty("file_path", f.path) }, project.basePath)
                                    if (rule != null) return@useLines
                                }
                                matches.add("${rel(f.canonicalFile)}:${i + 1}: ${line.trim().take(200)}")
                            }
                        }
                    }
                } catch (_: Exception) {
                    // unreadable or non-text file: skip
                }
                return FileVisitResult.CONTINUE
            }

            override fun visitFileFailed(file: Path, exc: IOException) = FileVisitResult.CONTINUE
        }
        if (start.isFile) walker.visitFile(start.toPath(), Files.readAttributes(start.toPath(), BasicFileAttributes::class.java))
        else Files.walkFileTree(start.toPath(), walker)
        if (Thread.currentThread().isInterrupted) throw InterruptedException("cancelled")
        return if (matches.isEmpty()) "No matches." else matches.joinToString("\n")
    }

    private fun diagnostics(a: JsonObject): String {
        val args = JsonObject()
        str(a, "path")?.takeIf { it.isNotBlank() }?.let {
            val f = resolve(it)
            guardRead(f)
            args.addProperty("uri", f.path)
        }
        return IdeTools(project).call("getDiagnostics", args)
    }

    // ------------------------------------------------------------------ edits

    private fun editFile(a: JsonObject): String {
        val f = resolve(str(a, "path"))
        val input = JsonObject().apply {
            addProperty("file_path", f.path)
            addProperty("old_string", str(a, "old_string") ?: throw ToolError("old_string is required"))
            addProperty("new_string", str(a, "new_string") ?: throw ToolError("new_string is required"))
        }
        return approveAndApply("Edit", input)
    }

    private fun writeFile(a: JsonObject): String {
        val f = resolve(str(a, "path"))
        val input = JsonObject().apply {
            addProperty("file_path", f.path)
            addProperty("content", str(a, "content") ?: throw ToolError("content is required"))
        }
        return approveAndApply("Write", input)
    }

    private fun approveAndApply(tool: String, input: JsonObject): String {
        val args = JsonObject().apply {
            addProperty("tool_name", tool)
            add("input", input)
            addProperty("tool_use_id", "local-" + UUID.randomUUID())
        }
        val res = JsonParser.parseString(PermissionBroker.getInstance(project).decide(args, chatId)).asJsonObject
        if (res.get("behavior")?.asString != "allow") {
            return "The user denied this edit: ${res.get("message")?.asString.orEmpty()}"
        }
        val upd = res.getAsJsonObject("updatedInput") ?: input
        val f = resolve(str(upd, "file_path"))
        return if (upd.has("content")) {
            applyWrite(f, str(upd, "content").orEmpty())
            changed += rel(f)
            "OK: wrote ${rel(f)}"
        } else {
            val old = (str(upd, "old_string") ?: throw ToolError("old_string is required")).replace("\r\n", "\n")
            val new = (str(upd, "new_string") ?: "").replace("\r\n", "\n")
            if (!f.isFile) throw ToolError("file not found: ${rel(f)}")
            val cur = currentText(f)
            if (old.isEmpty()) throw ToolError("old_string must not be empty")
            val first = cur.indexOf(old)
            if (first < 0) throw ToolError("old_string not found in ${rel(f)}")
            if (cur.indexOf(old, first + 1) >= 0) throw ToolError("old_string occurs more than once in ${rel(f)}; add more context")
            applyWrite(f, cur.substring(0, first) + new + cur.substring(first + old.length))
            changed += rel(f)
            "OK: edited ${rel(f)}"
        }
    }

    private fun applyWrite(f: File, content: String) {
        val text = content.replace("\r\n", "\n")
        var failure: Throwable? = null
        ApplicationManager.getApplication().invokeAndWait({
            try {
                WriteCommandAction.runWriteCommandAction(project) {
                    val parent = VfsUtil.createDirectoryIfMissing(f.parentFile.path)
                        ?: throw IOException("cannot create directory ${f.parentFile.path}")
                    val vf = parent.findChild(f.name) ?: parent.createChildData(this, f.name)
                    val doc = FileDocumentManager.getInstance().getDocument(vf)
                        ?: throw IOException("not a text file: ${f.name}")
                    doc.setText(text)
                    FileDocumentManager.getInstance().saveDocument(doc)
                }
            } catch (t: Throwable) {
                failure = t
            }
        }, ModalityState.any())
        failure?.let { throw ToolError("write failed: ${it.message}") }
    }

    // ------------------------------------------------------------------ helpers

    private fun msg(role: String, content: String) = JsonObject().apply {
        addProperty("role", role)
        addProperty("content", content)
    }

    private fun contentOf(m: JsonObject): String {
        val c: JsonElement? = m.get("content")
        return if (c != null && c.isJsonPrimitive) c.asString else ""
    }

    private fun parseArgs(el: JsonElement?): Pair<JsonObject, String?> {
        if (el == null || el.isJsonNull) return JsonObject() to null
        if (el.isJsonObject) return el.asJsonObject to null
        val raw = if (el.isJsonPrimitive) el.asString else ""
        if (raw.isBlank()) return JsonObject() to null
        return try {
            val p = JsonParser.parseString(raw)
            if (p.isJsonObject) p.asJsonObject to null else JsonObject() to "tool arguments must be a JSON object"
        } catch (e: Exception) {
            JsonObject() to "invalid JSON in tool arguments"
        }
    }

    /** One-line summary of tool args: paths and queries only, never file contents. */
    private fun summarize(a: JsonObject): String {
        val parts = listOf("path", "query").mapNotNull { k -> str(a, k)?.takeIf { it.isNotBlank() } }
        return parts.joinToString(" ").replace('\n', ' ').take(120)
    }

    private fun stripThink(s: String) = s.replace(Regex("(?s)<think>.*?</think>"), "").trim()

    private fun truncate(s: String, max: Int) = if (s.length <= max) s else s.take(max) + "\n... (truncated)"

    companion object {
        private const val MAX_RESULT = 20 * 1024
        private val SKIP_DIRS = setOf(".git", "build", "out", "node_modules", ".gradle", ".idea", ".intellijPlatform", "graphify-out")
    }
}
