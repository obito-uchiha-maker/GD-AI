package com.gdai

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import com.gdai.ui.HomeScreen
import com.gdai.updater.AppUpdater
import com.gdai.updater.UpdateInfo
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val autoListenTrigger = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Allow GD AI to pop up over Lock Screen
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        if (intent?.action == Intent.ACTION_ASSIST) {
            autoListenTrigger.value += 1
        }

        setContent {
            var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
            var isDownloading by remember { mutableStateOf(false) }
            var errorMsg by remember { mutableStateOf<String?>(null) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                updateInfo = AppUpdater.checkForUpdate()
            }

            HomeScreen(autoListenTrigger = autoListenTrigger.value)

            val info = updateInfo
            if (info != null) {
                AlertDialog(
                    onDismissRequest = { if (!isDownloading) updateInfo = null },
                    title = { Text("មាន GD AI Version ថ្មី! (v${info.versionName})") },
                    text = {
                        Text(
                            errorMsg ?: if (isDownloading) {
                                "កំពុងទាញយក Update... សូមរង់ចាំបន្តិច។"
                            } else {
                                "តើ bro ចង់ទាញយក និងដំឡើង v${info.versionName} ឥឡូវនេះទេ?"
                            }
                        )
                    },
                    confirmButton = {
                        TextButton(
                            enabled = !isDownloading,
                            onClick = {
                                isDownloading = true
                                errorMsg = null
                                scope.launch {
                                    AppUpdater.downloadAndInstall(
                                        context = this@MainActivity,
                                        downloadUrl = info.downloadUrl,
                                        onError = { msg ->
                                            isDownloading = false
                                            errorMsg = msg
                                        }
                                    )
                                }
                            }
                        ) {
                            Text(if (isDownloading) "Downloading..." else "Update Now")
                        }
                    },
                    dismissButton = {
                        if (!isDownloading) {
                            TextButton(onClick = { updateInfo = null }) {
                                Text("Later")
                            }
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_ASSIST) {
            autoListenTrigger.value += 1
        }
    }
}
