package com.gdai.ai

import com.gdai.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object OnlineAI {
    private val GEMINI_KEY = BuildConfig.GEMINI_API_KEY
    private val GROQ_KEY = BuildConfig.GROQ_API_KEY

    private const val SYSTEM_PROMPT =
        "You are GD AI, a friendly, witty Siri-like personal voice assistant. Reply naturally in Khmer or English matching the user's language, keeping answers short and clear for voice readout."

    private val GROQ_MODELS = listOf(
        "openai/gpt-oss-120b",
        "llama-3.3-70b-versatile",
        "llama-3.1-8b-instant"
    )

    private val GEMINI_MODELS = listOf(
        "gemini-2.5-flash",
        "gemini-2.0-flash",
        "gemini-1.5-flash"
    )

    private val history = mutableListOf<Pair<String, String>>() // role ("user"/"assistant") to text

    suspend fun sendMessage(prompt: String): String = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim()
        var lastGroqErr = "Skipped"
        for (model in GROQ_MODELS) {
            val (reply, err) = callGroq(cleanPrompt, model)
            if (reply != null) {
                remember("user", cleanPrompt)
                remember("assistant", reply)
                return@withContext reply
            }
            lastGroqErr = "[$model] $err"
        }

        var lastGeminiErr = "Skipped"
        for (model in GEMINI_MODELS) {
            val (reply, err) = callGemini(cleanPrompt, model)
            if (reply != null) {
                remember("user", cleanPrompt)
                remember("assistant", reply)
                return@withContext reply
            }
            lastGeminiErr = "[$model] $err"
        }

        "Error Debug:\n• Groq: $lastGroqErr\n• Gemini: $lastGeminiErr"
    }

    private fun remember(role: String, content: String) {
        history.add(role to content)
        while (history.size > 8) {
            history.removeAt(0)
        }
    }

    private fun callGroq(prompt: String, model: String): Pair<String?, String> {
        if (GROQ_KEY.isBlank()) return null to "Key is empty"
        return try {
            val url = URL("https://api.groq.com/openai/v1/chat/completions")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $GROQ_KEY")
                connectTimeout = 10000
                readTimeout = 20000
                doOutput = true
            }

            val messages = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
                for ((role, text) in history) {
                    put(JSONObject().put("role", role).put("content", text))
                }
                put(JSONObject().put("role", "user").put("content", prompt))
            }
            val body = JSONObject().apply {
                put("model", model)
                put("messages", messages)
                put("temperature", 0.7)
            }.toString()

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            conn.disconnect()

            if (code in 200..299) {
                val json = JSONObject(text)
                val reply = json.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    ?.trim()
                if (!reply.isNullOrBlank()) reply to "OK" else null to "Empty reply"
            } else {
                null to "HTTP $code: ${text.take(60)}"
            }
        } catch (e: Exception) {
            null to (e.localizedMessage ?: "Exception")
        }
    }

    private fun callGemini(prompt: String, model: String): Pair<String?, String> {
        if (GEMINI_KEY.isBlank()) return null to "Key is empty"
        return try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$GEMINI_KEY")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connectTimeout = 10000
                readTimeout = 20000
                doOutput = true
            }

            val contents = JSONArray().apply {
                for ((role, text) in history) {
                    val geminiRole = if (role == "assistant") "model" else "user"
                    put(JSONObject().put("role", geminiRole).put("parts", JSONArray().put(JSONObject().put("text", text))))
                }
                put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", prompt))))
            }

            val body = JSONObject().apply {
                put("system_instruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", SYSTEM_PROMPT)))
                })
                put("contents", contents)
            }.toString()

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            conn.disconnect()

            if (code in 200..299) {
                val json = JSONObject(text)
                val reply = json.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?.trim()
                if (!reply.isNullOrBlank()) reply to "OK" else null to "Empty reply"
            } else {
                null to "HTTP $code: ${text.take(60)}"
            }
        } catch (e: Exception) {
            null to (e.localizedMessage ?: "Exception")
        }
    }
}
