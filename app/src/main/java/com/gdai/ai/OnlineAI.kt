package com.gdai.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object OnlineAI {
    // ប្តូរ URL នេះទៅកាន់ Backend endpoint ជាក់ស្តែងរបស់ bro
    var apiUrl: String = "https://khmer.gdstoretopup.online/api/chat"

    suspend fun sendMessage(prompt: String): String = withContext(Dispatchers.IO) {
        try {
            val url = URL(apiUrl)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connectTimeout = 12000
                readTimeout = 20000
                doOutput = true
            }

            val body = JSONObject().apply {
                put("message", prompt)
            }.toString()

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            conn.disconnect()

            if (code in 200..299) {
                val json = JSONObject(responseText)
                json.optString("reply", json.optString("text", responseText))
            } else {
                "Server error ($code): សូមពិនិត្យ Backend API"
            }
        } catch (e: Exception) {
            "Offline Mode: មិនអាចភ្ជាប់ Online AI បានទេ (${e.localizedMessage ?: "no network"})"
        }
    }
}
