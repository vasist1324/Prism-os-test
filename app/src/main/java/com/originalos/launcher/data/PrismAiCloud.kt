package com.originalos.launcher.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** A single provider-neutral chat turn sent to the configured Groq OpenAI-compatible endpoint. */
data class PrismAiChatMessage(val role: String, val content: String)

data class PrismAiPlan(val reply: String, val commands: List<String>)

data class PrismAiCloudResult(
    val plan: PrismAiPlan,
    val model: String,
    val rawAssistantMessage: String
)

class PrismAiCloudException(message: String, cause: Throwable? = null) : IOException(message, cause)

object PrismAiCloudClient {
    const val DEFAULT_MODEL = "openai/gpt-oss-20b"
    const val ENDPOINT = "https://api.groq.com/openai/v1/chat/completions"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 45_000
    private const val MAX_RESPONSE_BYTES = 192 * 1024

    suspend fun complete(
        apiKey: String,
        model: String,
        messages: List<PrismAiChatMessage>
    ): PrismAiCloudResult = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Add your Groq API key in Prism AI settings." }
        require(model.matches(Regex("[A-Za-z0-9._/-]{2,120}"))) { "The model ID contains unsupported characters." }
        require(messages.size in 1..14) { "The conversation context is too large." }

        val body = JSONObject().apply {
            put("model", model)
            put("temperature", 0.2)
            put("max_completion_tokens", 900)
            put("response_format", JSONObject().put("type", "json_object"))
            put("messages", JSONArray().apply {
                messages.forEach { message ->
                    require(message.role in setOf("system", "user", "assistant"))
                    put(JSONObject().put("role", message.role).put("content", message.content.take(8_000)))
                }
            })
        }.toString().toByteArray(Charsets.UTF_8)

        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            instanceFollowRedirects = false
            useCaches = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setFixedLengthStreamingMode(body.size)
        }

        try {
            connection.outputStream.use { it.write(body) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(4_096)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_RESPONSE_BYTES) throw PrismAiCloudException("The AI provider response was too large.")
                    output.write(buffer, 0, count)
                }
                output.toString(Charsets.UTF_8.name())
            }.orEmpty()

            if (status !in 200..299) {
                val detail = runCatching { JSONObject(responseText).optJSONObject("error")?.optString("message") }.getOrNull()
                val safeDetail = detail?.takeIf { it.isNotBlank() }?.take(240)
                throw PrismAiCloudException(
                    when (status) {
                        401, 403 -> "Groq rejected the API key. Check it in Prism AI settings."
                        429 -> "Groq rate limit reached. Wait a little or check your account limits."
                        in 500..599 -> "Groq is temporarily unavailable (HTTP $status)."
                        else -> "Groq request failed (HTTP $status)${safeDetail?.let { ": $it" } ?: "."}"
                    }
                )
            }

            val root = JSONObject(responseText)
            val choice = root.optJSONArray("choices")?.optJSONObject(0)
                ?: throw PrismAiCloudException("Groq returned no response choice.")
            val content = choice.optJSONObject("message")?.optString("content")
                ?.takeIf { !it.isNullOrBlank() }
                ?: throw PrismAiCloudException("Groq returned an empty message.")
            val plan = parsePlan(content)
            PrismAiCloudResult(plan, root.optString("model", model), content)
        } catch (error: PrismAiCloudException) {
            throw error
        } catch (error: JSONException) {
            throw PrismAiCloudException("Groq returned a response Prism could not read.", error)
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            throw PrismAiCloudException("Could not reach Groq. Check the connection and try again.", error)
        } finally {
            connection.disconnect()
        }
    }

    private fun parsePlan(content: String): PrismAiPlan {
        val cleaned = content.trim()
            .removePrefix("```json").removePrefix("```")
            .removeSuffix("```").trim()
        val json = try {
            JSONObject(cleaned)
        } catch (error: JSONException) {
            throw PrismAiCloudException("The AI reply was not valid JSON. Try again or use local mode.", error)
        }
        val reply = json.optString("reply", "").trim().take(1_200)
        val rawCommands = json.optJSONArray("commands") ?: JSONArray()
        if (rawCommands.length() > 4) throw PrismAiCloudException("Prism blocked a plan containing more than four actions.")
        val commands = buildList {
            for (index in 0 until rawCommands.length()) {
                val command = rawCommands.optString(index, "").trim()
                if (command.isBlank() || command.length > 160) {
                    throw PrismAiCloudException("Prism blocked an invalid action in the AI plan.")
                }
                add(command)
            }
        }
        if (reply.isBlank() && commands.isEmpty()) {
            throw PrismAiCloudException("The AI reply did not include an answer or a supported action.")
        }
        return PrismAiPlan(reply, commands)
    }
}

/**
 * Trust boundary between model output and Android operations. Only commands already
 * understood by the local Prism parser are eligible for execution.
 */
object PrismAiActionPolicy {
    /**
     * Parses one canonical action per list item. Natural-language parsing is deliberately
     * not used here: model output is untrusted input and must not gain parser shortcuts.
     */
    fun validate(commands: List<String>, apps: List<AppEntry>): List<PrismAiCore.Command>? {
        if (commands.size > 4) return null
        if (commands.isEmpty()) return emptyList()

        val parsed = commands.map { parseCanonicalAction(it, apps) ?: return null }
        if (parsed.size > 1 && !PrismAiCore.isValidRoutine(parsed)) return null
        return parsed
    }

    private fun parseCanonicalAction(raw: String, apps: List<AppEntry>): PrismAiCore.Command? {
        if (raw.isBlank() || raw.length > 160) return null
        val text = PrismAiCore.normalize(raw)
        if (text.isBlank()) return null

        val direct = when (text) {
            "open wallpaper studio" -> PrismAiCore.Command.OpenWallpaper
            "open widgets" -> PrismAiCore.Command.OpenWidgets
            "open customize home" -> PrismAiCore.Command.OpenHomeEdit
            "open home layout" -> PrismAiCore.Command.OpenLayout
            "open app drawer" -> PrismAiCore.Command.OpenAppDrawer
            "open prism modes" -> PrismAiCore.Command.OpenPrismModes
            "open control centre" -> PrismAiCore.Command.OpenControlCentre
            "open android settings" -> PrismAiCore.Command.OpenSystemSettings
            "open internet settings" -> PrismAiCore.Command.OpenInternetSettings
            "open sound settings" -> PrismAiCore.Command.OpenSoundSettings
            "open display settings" -> PrismAiCore.Command.OpenDisplaySettings
            "open battery settings" -> PrismAiCore.Command.OpenBatterySettings
            "open location settings" -> PrismAiCore.Command.OpenLocationSettings
            "next theme" -> PrismAiCore.Command.NextTheme
            "battery status" -> PrismAiCore.Command.BatteryStatus
            "current time" -> PrismAiCore.Command.CurrentTime
            "current date" -> PrismAiCore.Command.CurrentDate
            "current mode" -> PrismAiCore.Command.CurrentMode
            "current theme" -> PrismAiCore.Command.CurrentTheme
            "device status" -> PrismAiCore.Command.DeviceSummary
            "list apps" -> PrismAiCore.Command.ListApps
            else -> null
        }
        if (direct != null) return direct

        Regex("^activate (casual|gaming|work) mode$").matchEntire(text)?.let { match ->
            val mode = when (match.groupValues[1]) {
                "casual" -> PrismMode.CASUAL
                "gaming" -> PrismMode.GAMING
                "work" -> PrismMode.WORK
                else -> return null
            }
            return PrismAiCore.Command.SetMode(mode)
        }

        Regex("^set theme (obsidian|ice|violet|emerald|sunset)$").matchEntire(text)?.let { match ->
            val id = match.groupValues[1]
            return PrismAiCore.Command.SetTheme(id, id.replaceFirstChar { it.uppercase() })
        }

        if (text.startsWith("open ")) {
            val requested = text.removePrefix("open ").trim()
            if (requested.isBlank()) return null
            val matches = apps.filter { PrismAiCore.normalize(it.label) == requested }
            if (matches.size != 1) return null
            return PrismAiCore.Command.LaunchApp(matches.single())
        }

        return null
    }
}
