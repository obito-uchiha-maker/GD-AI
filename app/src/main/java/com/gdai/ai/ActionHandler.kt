package com.gdai.ai

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

object ActionHandler {
    fun tryExecute(context: Context, rawInput: String): String? {
        val text = rawInput.trim().lowercase()

        // Search on Google
        val searchPrefixes = listOf("search ", "google ", "ស្វែងរក ", "រក ")
        for (prefix in searchPrefixes) {
            if (text.startsWith(prefix)) {
                val query = rawInput.trim().substring(prefix.length).trim()
                if (query.isNotEmpty()) {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    return "កំពុងស្វែងរក \"$query\"..."
                }
            }
        }

        // Open known apps
        val openPrefixes = listOf("open ", "បើក ")
        for (prefix in openPrefixes) {
            if (text.startsWith(prefix)) {
                val target = text.substring(prefix.length).trim()
                return openApp(context, target)
            }
        }

        return null
    }

    private fun openApp(context: Context, target: String): String {
        val packageMap = mapOf(
            "youtube" to "com.google.android.youtube",
            "tiktok" to "com.zhiliaoapp.musically",
            "facebook" to "com.facebook.katana",
            "messenger" to "com.facebook.orca",
            "telegram" to "org.telegram.messenger",
            "chrome" to "com.android.chrome",
            "whatsapp" to "com.whatsapp"
        )

        if (target.contains("setting")) {
            val intent = Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
            return "កំពុងបើក Settings..."
        }

        val pkg = packageMap.entries.firstOrNull { target.contains(it.key) }?.value
        if (pkg != null) {
            val launch = context.packageManager.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return "កំពុងបើក $target..."
            }
            return "រកអត់ឃើញ App $target នៅលើទូរស័ព្ទទេ"
        }

        return "មិនទាន់ស្គាល់ App \"$target\" ទេ"
    }
}
