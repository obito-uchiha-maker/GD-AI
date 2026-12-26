package com.gdai.ai

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object OfflineAI {
    private const val PREFS = "gd_ai_memory"
    private const val NOTES_KEY = "saved_notes"

    fun isLocalCommand(rawInput: String): Boolean {
        val text = rawInput.trim()
        val lower = text.lowercase(Locale.getDefault())
        return lower.startsWith("open ") || text.startsWith("បើក") ||
            lower.contains("timer") || lower.contains("alarm") || text.contains("ម៉ោងរោទ៍") ||
            lower.startsWith("note ") || lower.startsWith("remember ") || text.startsWith("ចាំ") ||
            lower.contains("my notes") || text.contains("កំណត់ចំណាំ") ||
            lower.contains("time") || text.contains("ម៉ោងប៉ុន្មាន") ||
            lower.contains("date") || text.contains("ថ្ងៃទី") ||
            Regex("""^\s*\d+(?:\.\d+)?\s*[+\-*/xX]\s*\d+(?:\.\d+)?\s*$""").matches(text)
    }

    fun process(context: Context, rawInput: String): String {
        val text = rawInput.trim()
        val lower = text.lowercase(Locale.getDefault())

        // 1. Save Note / Memory
        if (lower.startsWith("note ") || lower.startsWith("remember ") || text.startsWith("ចាំ")) {
            val content = text.replaceFirst(Regex("^(note|remember|ចាំ)\\s*:?\\s*", RegexOption.IGNORE_CASE), "").trim()
            if (content.isNotEmpty()) {
                val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val oldNotes = prefs.getString(NOTES_KEY, "") ?: ""
                val updated = if (oldNotes.isBlank()) "• $content" else "$oldNotes\n• $content"
                prefs.edit().putString(NOTES_KEY, updated).apply()
                return "បានកត់ចំណាំទុកហើយ៖ \"$content\""
            }
        }

        // 2. Show Notes
        if (lower.contains("my notes") || lower.contains("show notes") || text.contains("កំណត់ចំណាំ")) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val notes = prefs.getString(NOTES_KEY, "") ?: ""
            return if (notes.isBlank()) "មិនទាន់មានកំណត់ចំណាំទេ bro។" else "កំណត់ចំណាំរបស់ bro៖\n$notes"
        }

        // 3. Greetings & Identity
        if (lower.contains("hello") || lower.contains("hi") || lower.contains("hey") ||
            lower.contains("yoo") || text.contains("សួស្តី") || text.contains("ជំរាបសួរ") || text.contains("សួស្ដី")
        ) {
            return "សួស្តី bro! ខ្ញុំជា GD AI (Online + Offline)។ តើឱ្យខ្ញុំជួយអ្វីដែរ?"
        }
        if (lower.contains("who are you") || lower.contains("your name") ||
            text.contains("អ្នកជានរណា") || text.contains("ឈ្មោះអី")
        ) {
            return "ខ្ញុំឈ្មោះ GD AI ជាជំនួយការផ្ទាល់ខ្លួនរបស់អ្នក!"
        }

        // 4. Time & Date
        if (lower.contains("time") || text.contains("ម៉ោងប៉ុន្មាន")) {
            val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            return "ឥឡូវម៉ោង $time ហើយ។"
        }
        if (lower.contains("date") || lower.contains("today") || text.contains("ថ្ងៃទី") || text.contains("ថ្ងៃនេះ")) {
            val date = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault()).format(Date())
            return "ថ្ងៃនេះគឺ $date។"
        }

        // 5. Alarm (e.g. alarm 7:30 or ម៉ោងរោទ៍ 6:00)
        if (lower.contains("alarm") || text.contains("ម៉ោងរោទ៍")) {
            val match = Regex("""(\d{1,2}):(\d{2})""").find(text)
            if (match != null) {
                val hour = match.groupValues[1].toIntOrNull() ?: 7
                val minute = match.groupValues[2].toIntOrNull() ?: 0
                val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
                    putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                    putExtra(AlarmClock.EXTRA_MESSAGE, "GD AI Alarm")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                return try {
                    context.startActivity(intent)
                    String.format(Locale.US, "បានកំណត់ Alarm ម៉ោង %02d:%02d!", hour, minute)
                } catch (e: Exception) {
                    "មិនអាចបើក Alarm បានទេ។"
                }
            }
            return "សូមបញ្ជាក់ម៉ោង ឧទាហរណ៍: alarm 7:30"
        }

        // 6. Timer
        if (lower.contains("timer")) {
            val minutes = Regex("\\d+").find(lower)?.value?.toIntOrNull() ?: 5
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, minutes * 60)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return try {
                context.startActivity(intent)
                "បានកំណត់ Timer រយៈពេល $minutes នាទី!"
            } catch (e: Exception) {
                "មិនអាចបើក Timer បានទេ។"
            }
        }

        // 7. Open Apps
        if (lower.contains("open ") || text.contains("បើក")) {
            return when {
                lower.contains("youtube") -> launchPackage(context, "com.google.android.youtube", "YouTube")
                lower.contains("tiktok") -> launchPackage(context, "com.zhiliaoapp.musically", "TikTok")
                lower.contains("facebook") -> launchPackage(context, "com.facebook.katana", "Facebook")
                lower.contains("telegram") -> launchPackage(context, "org.telegram.messenger", "Telegram")
                lower.contains("chrome") -> launchPackage(context, "com.android.chrome", "Chrome")
                lower.contains("termux") -> launchPackage(context, "com.termux", "Termux")
                lower.contains("settings") || text.contains("ការកំណត់") -> {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    "កំពុងបើក Settings..."
                }
                else -> "មិនទាន់ស្គាល់ App នោះទេ។ សាកល្បង: បើក YouTube, TikTok, Telegram, Chrome, Termux ឬ Settings។"
            }
        }

        // 8. Simple Math
        val mathMatch = Regex("""(\d+(?:\.\d+)?)\s*([+\-*/xX])\s*(\d+(?:\.\d+)?)""").find(text)
        if (mathMatch != null) {
            val a = mathMatch.groupValues[1].toDoubleOrNull()
            val op = mathMatch.groupValues[2]
            val b = mathMatch.groupValues[3].toDoubleOrNull()
            if (a != null && b != null) {
                val res = when (op) {
                    "+" -> a + b
                    "-" -> a - b
                    "*", "x", "X" -> a * b
                    "/" -> if (b != 0.0) a / b else null
                    else -> null
                }
                if (res != null) {
                    val formatted = if (res % 1.0 == 0.0) res.toInt().toString() else String.format(Locale.US, "%.2f", res)
                    return "ចម្លើយគឺ $formatted"
                }
            }
        }

        // Default Offline reply
        return "GD AI (Offline)៖ \"$text\"\nសាកល្បង: ម៉ោងប៉ុន្មាន, បើក YouTube, alarm 7:30, timer 5, note ..., ឬ 10 + 25"
    }

    private fun launchPackage(context: Context, packageName: String, label: String): String {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        return if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            "កំពុងបើក $label..."
        } else {
            "រកមិនឃើញ $label នៅលើទូរស័ព្ទនេះទេ។"
        }
    }
}
