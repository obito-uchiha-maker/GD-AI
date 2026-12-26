package com.gdai.ai

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object OfflineAI {
    fun process(context: Context, rawInput: String): String {
        val text = rawInput.trim()
        val lower = text.lowercase(Locale.getDefault())

        // 1. Greetings
        if (lower.contains("hello") || lower.contains("hi") || lower.contains("hey") ||
            text.contains("សួស្តី") || text.contains("ជំរាបសួរ") || text.contains("សួស្ដី")
        ) {
            return "សួស្តី bro! ខ្ញុំជា GD AI (Offline Mode)។ តើឱ្យខ្ញុំជួយអ្វីដែរ?"
        }

        // 2. Identity
        if (lower.contains("who are you") || lower.contains("your name") ||
            text.contains("អ្នកជានរណា") || text.contains("ឈ្មោះអី")
        ) {
            return "ខ្ញុំឈ្មោះ GD AI ជាជំនួយការផ្ទាល់ខ្លួនរបស់អ្នក ដែលដំណើរការ Offline លើទូរស័ព្ទ!"
        }

        // 3. Time & Date
        if (lower.contains("time") || text.contains("ម៉ោងប៉ុន្មាន") || text.contains("ម៉ោង")) {
            val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            return "ឥឡូវម៉ោង $time ហើយ។"
        }
        if (lower.contains("date") || lower.contains("today") || text.contains("ថ្ងៃទី") || text.contains("ថ្ងៃនេះ")) {
            val date = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault()).format(Date())
            return "ថ្ងៃនេះគឺ $date។"
        }

        // 4. Open Apps
        if (lower.contains("open ") || text.contains("បើក")) {
            return when {
                lower.contains("youtube") -> launchPackage(context, "com.google.android.youtube", "YouTube")
                lower.contains("tiktok") -> launchPackage(context, "com.zhiliaoapp.musically", "TikTok")
                lower.contains("facebook") -> launchPackage(context, "com.facebook.katana", "Facebook")
                lower.contains("telegram") -> launchPackage(context, "org.telegram.messenger", "Telegram")
                lower.contains("chrome") -> launchPackage(context, "com.android.chrome", "Chrome")
                lower.contains("settings") || text.contains("ការកំណត់") -> {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    "កំពុងបើក Settings..."
                }
                else -> "ខ្ញុំមិនទាន់ស្គាល់ App នោះទេ។ សាកល្បងនិយាយ: បើក YouTube, TikTok, Telegram, ឬ Settings។"
            }
        }

        // 5. Timer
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

        // 6. Simple Math (e.g. 10 + 5, 20 * 3)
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
        return "GD AI (Offline) បានទទួលសារ: \"$text\"។\nសាកល្បងប្រើពាក្យ: ម៉ោងប៉ុន្មាន, បើក YouTube, timer 5, ឬ 10 + 25"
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
