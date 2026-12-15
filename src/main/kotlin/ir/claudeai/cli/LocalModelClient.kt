package ir.claudeai.cli

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import ir.claudeai.PluginLog
import ir.claudeai.settings.LocalProvider
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.CancellationException
import java.util.concurrent.ExecutionException

class LocalModelException(message: String, val toolsUnsupported: Boolean = false) : Exception(message)

/** Minimal OpenAI-compatible client (Ollama, LM Studio, ...). All calls block: never call on the EDT. */
class LocalModelClient(baseUrl: String, private val apiKey: String?, private val timeoutSec: Int) {

    val endpoint: String = normalize(baseUrl)

    private val http: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .apply { if (isLocalHost(runCatching { URI(endpoint).host }.getOrNull())) proxy(HttpClient.Builder.NO_PROXY) }
        .build()

    fun listModels(): List<String> {
        val body = send(request("/models").GET().build(), false)
        val data = JsonParser.parseString(body).asJsonObject.getAsJsonArray("data") ?: return emptyList()
        return data.mapNotNull { it.asJsonObject.get("id")?.takeIf { v -> v.isJsonPrimitive }?.asString }
    }

    fun chat(model: String, messages: JsonArray, tools: JsonArray?): JsonObject {
        val payload = JsonObject().apply {
            addProperty("model", model)
            add("messages", messages)
            if (tools != null && tools.size() > 0) add("tools", tools)
            addProperty("stream", false)
            addProperty("max_tokens", 8192)
        }
        PluginLog.debug("local-agent", "chat model=$model messages=${messages.size()} tools=${tools?.size() ?: 0}")
        val req = request("/chat/completions")
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
            .build()
        val body = send(req, tools != null && tools.size() > 0)
        val msg = runCatching {
            JsonParser.parseString(body).asJsonObject.getAsJsonArray("choices")[0].asJsonObject.getAsJsonObject("message")
        }.getOrNull() ?: throw LocalModelException("Unexpected response from the model server")
        return msg
    }

    private fun request(path: String): HttpRequest.Builder {
        val b = HttpRequest.newBuilder(URI.create(endpoint + path)).timeout(Duration.ofSeconds(timeoutSec.toLong().coerceAtLeast(1)))
        if (!apiKey.isNullOrBlank()) b.header("Authorization", "Bearer $apiKey")
        return b
    }

    private fun send(req: HttpRequest, toolsSent: Boolean): String = sendBlocking(http, req, timeoutSec, toolsSent)

    companion object {
        /** Anthropic Messages base for Claude Code (it appends /v1/messages itself). */
        fun anthropicBase(p: LocalProvider): String {
            p.anthropicUrl.trim().takeIf { it.isNotEmpty() }?.let { return it.trimEnd('/') }
            val u = p.baseUrl.trim().trimEnd('/')
            return when {
                u.endsWith("/inference/v1") -> u.removeSuffix("/inference/v1") + "/inference/anthropic"
                u.endsWith("/v1") -> u.removeSuffix("/v1")
                else -> u
            }
        }

        /** Blocking test of an Anthropic Messages endpoint. Returns the model's short reply. Never call on the EDT. */
        fun testAnthropic(base: String, apiKey: String?, model: String, timeoutSec: Int): String {
            val b = base.trim().trimEnd('/')
            val client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .apply { if (isLocalHost(runCatching { URI(b).host }.getOrNull())) proxy(HttpClient.Builder.NO_PROXY) }
                .build()
            val key = apiKey?.takeIf { it.isNotBlank() } ?: "local"
            val payload = JsonObject().apply {
                addProperty("model", model)
                addProperty("max_tokens", 16)
                add("messages", JsonArray().apply {
                    add(JsonObject().apply { addProperty("role", "user"); addProperty("content", "Reply with OK") })
                })
            }
            val req = HttpRequest.newBuilder(URI.create("$b/v1/messages"))
                .timeout(Duration.ofSeconds(timeoutSec.toLong().coerceAtLeast(1)))
                .header("anthropic-version", "2023-06-01")
                .header("content-type", "application/json")
                .header("x-api-key", key)
                .header("Authorization", "Bearer $key")
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                .build()
            val body = sendBlocking(client, req, timeoutSec, false)
            return runCatching {
                val arr = JsonParser.parseString(body).asJsonObject.getAsJsonArray("content")
                arr.firstOrNull { it.isJsonObject && it.asJsonObject.get("text")?.isJsonPrimitive == true }
                    ?.asJsonObject?.get("text")?.asString
            }.getOrNull()?.trim()?.take(80)?.ifEmpty { null } ?: "(empty)"
        }

        private fun sendBlocking(http: HttpClient, req: HttpRequest, timeoutSec: Int, toolsSent: Boolean): String {
            val future = http.sendAsync(req, HttpResponse.BodyHandlers.ofString())
            val resp = try {
                future.get()
            } catch (e: InterruptedException) {
                future.cancel(true)
                throw e
            } catch (e: CancellationException) {
                throw InterruptedException("cancelled")
            } catch (e: ExecutionException) {
                val c = e.cause ?: e
                val uri = req.uri()
                val hp = "${uri.host}:${if (uri.port > 0) uri.port else if (uri.scheme == "https") 443 else 80}"
                throw LocalModelException(
                    if (c is java.net.http.HttpTimeoutException) "Request to $hp timed out after ${timeoutSec}s"
                    else if (c is IOException) "Cannot reach $hp (${c.javaClass.simpleName}: ${c.message ?: "connection failed"})"
                    else "Request to $hp failed: ${c.message ?: c.javaClass.simpleName}",
                )
            }
            val code = resp.statusCode()
            val body = resp.body().orEmpty()
            if (code !in 200..299) {
                throw LocalModelException(
                    "HTTP $code: ${body.take(300)}",
                    toolsUnsupported = code in 400..499 && toolsSent && body.contains("tool", ignoreCase = true),
                )
            }
            return body
        }

        fun isValidUrl(url: String): Boolean {
            val u = url.trim()
            if (!(u.startsWith("http://", true) || u.startsWith("https://", true))) return false
            return runCatching { !URI(u).host.isNullOrBlank() }.getOrDefault(false)
        }

        private fun normalize(raw: String): String {
            var u = raw.trim().trimEnd('/')
            val path = runCatching { URI(u).rawPath }.getOrNull().orEmpty()
            if (path.isEmpty()) u += "/v1"
            return u
        }

        private fun isLocalHost(host: String?): Boolean {
            if (host.isNullOrBlank()) return false
            val h = host.lowercase()
            if (h == "localhost" || h.endsWith(".local")) return true
            if (!(h.contains(':') || h.all { it.isDigit() || it == '.' })) return false // plain name: avoid DNS lookups
            return runCatching {
                val a = InetAddress.getByName(h)
                a.isLoopbackAddress || a.isLinkLocalAddress || (a is Inet4Address && a.isSiteLocalAddress) || a.isSiteLocalAddress
            }.getOrDefault(false)
        }
    }
}
