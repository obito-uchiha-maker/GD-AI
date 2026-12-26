package com.gdai.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.gdai.ai.OfflineAI
import com.gdai.ai.OnlineAI
import com.gdai.voice.SpeechManager
import com.gdai.voice.TTSManager
import kotlinx.coroutines.launch

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var message by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isOnlineMode by remember { mutableStateOf(true) }
    var languageTag by remember { mutableStateOf("km-KH") }
    var statusText by remember { mutableStateOf("How can I help?") }

    val ttsManager = remember { TTSManager(context) }

    fun handleUserQuery(query: String) {
        // Commands run instantly Offline
        if (!isOnlineMode || OfflineAI.isLocalCommand(query)) {
            val reply = OfflineAI.process(context, query)
            statusText = reply
            ttsManager.speak(reply, languageTag)
            return
        }
        // General chat goes to Online backend, falls back to OfflineAI if unreachable
        isLoading = true
        statusText = "Thinking..."
        scope.launch {
            val onlineReply = OnlineAI.sendMessage(query)
            val reply = if (onlineReply.startsWith("Server error") || onlineReply.startsWith("Offline")) {
                OfflineAI.process(context, query)
            } else {
                onlineReply
            }
            statusText = reply
            isLoading = false
            ttsManager.speak(reply, languageTag)
        }
    }

    val speechManager = remember {
        SpeechManager(
            context = context,
            onResult = { spoken -> handleUserQuery(spoken) },
            onError = { err -> statusText = err },
            onStateChange = { listening -> isListening = listening }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            speechManager.startListening(languageTag)
        } else {
            statusText = "សូមអនុញ្ញាត Microphone permission"
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            speechManager.stopListening()
            ttsManager.shutdown()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF21163A), Color(0xFF0E0A1F), Color(0xFF070510))
                )
            )
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header + Mode + Language toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { isOnlineMode = !isOnlineMode }
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isLoading -> Color(0xFFFFC107)
                                isOnlineMode -> Color(0xFF00E676)
                                else -> Color(0xFFB0A8C8)
                            }
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isOnlineMode) "GD AI • Online+Offline" else "GD AI • Offline",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            TextButton(onClick = {
                languageTag = if (languageTag == "km-KH") "en-US" else "km-KH"
            }) {
                Text(
                    text = if (languageTag == "km-KH") "KM" else "EN",
                    color = Color(0xFF00E5FF),
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Animated Holographic Orb
        HolographicOrb(
            isListening = isListening || isLoading,
            modifier = Modifier.clickable {
                if (isListening) {
                    speechManager.stopListening()
                } else {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPermission) {
                        speechManager.startListening(languageTag)
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = statusText,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (isListening) "Listening... Tap orb to stop" else "Tap header to switch Online/Offline • Tap orb to talk",
            color = Color(0xFFB0A8C8),
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.weight(1f))

        // Input Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                placeholder = { Text("Message...", color = Color(0xFF8E87A8)) },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF7C4DFF),
                    unfocusedBorderColor = Color(0xFF3E355A),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color(0xFF1F1A33),
                    unfocusedContainerColor = Color(0xFF1F1A33)
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    val q = message.trim()
                    if (q.isNotEmpty() && !isLoading) {
                        message = ""
                        handleUserQuery(q)
                    }
                },
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F3E7A)),
                modifier = Modifier.size(50.dp)
            ) {
                Text("↑", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
