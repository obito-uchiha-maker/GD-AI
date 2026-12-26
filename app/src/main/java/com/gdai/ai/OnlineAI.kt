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
        "You are GD AI, a friendly, witty personal voice assistant. Reply naturally in Khmer or English matching the user's language, keeping answers short and clear for voice readout."

    suspend fun sendMessage(prompt: String): String = withContext(Dispatchers.IO) {
        val (groqReply, groqErr) = callGroq(prompt)
        if (groqReply != null) return@withContext groqReply

        val (geminiReply, geminiErr) = callGemini(prompt)
        if (geminiReply != null) return@withContext geminiReply

        "Error Debug:\n• Groq: $groqErr\n• Gemini: $geminiErr"
    }

    private fun callGroq(prompt: String): Pair<String?, String> {
        if (GROQ_KEY.isBlank()) return null to "Key is empty"
        return try {
            val url = URL("https://api.groq.com/openai/v1/chat/completions")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $GROQ_KEY")
                connectTimeout = 12000
                readTimeout = 20000
                doOutput = true
            }

            val messages = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
                put(JSONObject().put("role", "user").put("content", prompt))
            }
            val body = JSONObject().apply {
                put("model", "llama-3.3-70b-versatile")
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
                null to "HTTP $code: ${text.take(80)}"
            }
        } catch (e: Exception) {
            null to (e.localizedMessage ?: "Exception")
        }
    }

    private fun callGemini(prompt: String): Pair<String?, String> {
        if (GEMINI_KEY.isBlank()) return null to "Key is empty"
        return try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$GEMINI_KEY")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connectTimeout = 12000
                readTimeout = 20000
                doOutput = true
            }

            val body = JSONObject().apply {
                put("system_instruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", SYSTEM_PROMPT)))
                })
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }))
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
                null to "HTTP $code: ${text.take(80)}"
            }
        } catch (e: Exception) {
            null to (e.localizedMessage ?: "Exception")
        }
    }
}
