package com.sanjanaai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

// TODO: replace YOUR-SUBDOMAIN with the real Cloudflare Workers subdomain.
// Example: "https://sanjana-ai-backend.shanmukha.workers.dev/api/chat"
// This URL is public and safe to commit. NEVER put the Gemini API key here.
private const val BACKEND_URL =
    "https://sanjana-ai-backend.YOUR-SUBDOMAIN.workers.dev/api/chat"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SanjanaAiApp() }
    }
}

private data class ChatMessage(val text: String, val fromUser: Boolean)

// Keeps the chat alive across rotation / activity recreation.
private val MessagesSaver = listSaver<SnapshotStateList<ChatMessage>, String>(
    save = { list -> list.map { (if (it.fromUser) "U:" else "A:") + it.text } },
    restore = { saved ->
        mutableStateListOf<ChatMessage>().apply {
            addAll(saved.map { ChatMessage(it.drop(2), it.startsWith("U:")) })
        }
    }
)

@Composable
private fun SanjanaAiApp() {
    val messages = rememberSaveable(saver = MessagesSaver) {
        mutableStateListOf(
            ChatMessage("ನಮಸ್ಕಾರ! ನಾನು SANJANA AI. ನಿಮಗೆ ಹೇಗೆ ಸಹಾಯ ಮಾಡಲಿ?", false)
        )
    }
    var input by rememberSaveable { mutableStateOf("") }
    var isSending by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(messages.size, isSending) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun send() {
        val question = input.trim()
        if (question.isEmpty() || isSending) return
        input = ""

        if (BACKEND_URL.contains("YOUR-SUBDOMAIN")) {
            messages.add(ChatMessage(question, true))
            messages.add(
                ChatMessage(
                    "Backend URL ಇನ್ನೂ set ಆಗಿಲ್ಲ. MainActivity.kt ನಲ್ಲಿ BACKEND_URL ಗೆ ನಿಮ್ಮ Cloudflare Worker URL ಹಾಕಿ. " +
                        "(Backend URL not set yet — put your Cloudflare Worker URL in BACKEND_URL.)",
                    false
                )
            )
            return
        }

        // History = everything said before this question (last 12 turns).
        val history = messages.takeLast(12)
        messages.add(ChatMessage(question, true))
        isSending = true

        scope.launch {
            val reply = try {
                askBackend(question, history)
            } catch (e: Exception) {
                "ಕ್ಷಮಿಸಿ, ಸರ್ವರ್‌ಗೆ ಸಂಪರ್ಕ ಆಗಲಿಲ್ಲ. ಇಂಟರ್ನೆಟ್ check ಮಾಡಿ ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ. " +
                    "(Could not reach the server. Check internet and try again.)"
            }
            messages.add(ChatMessage(reply, false))
            isSending = false
        }
    }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFFF6F7FB)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(16.dp)
            ) {
                Text(
                    text = "SANJANA AI",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF3949AB)
                )
                Text(
                    text = "ನಿಮ್ಮ ವೈಯಕ್ತಿಕ AI ಸಹಾಯಕ",
                    color = Color(0xFF626778),
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages) { message ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
                        ) {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (message.fromUser) Color(0xFFE1E7FF) else Color.White
                                ),
                                modifier = Modifier.fillMaxWidth(0.88f)
                            ) {
                                Text(
                                    text = message.text,
                                    modifier = Modifier.padding(14.dp),
                                    color = Color(0xFF20243A)
                                )
                            }
                        }
                    }
                    if (isSending) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp))
                                Text(
                                    text = "  SANJANA ಯೋಚಿಸುತ್ತಿದ್ದಾಳೆ...",
                                    color = Color(0xFF626778)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.padding(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("ಸಂದೇಶ ಬರೆಯಿರಿ...") },
                        maxLines = 3,
                        enabled = !isSending
                    )
                    Button(
                        onClick = { send() },
                        enabled = !isSending && input.isNotBlank(),
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text("ಕಳುಹಿಸಿ")
                    }
                }
            }
        }
    }
}

/**
 * POST { "message": "...", "history": [{ "role": "user"|"model", "text": "..." }] }
 * to the Cloudflare Worker and return its { "reply": "..." }.
 * The Gemini API key lives only in the Worker, never in this app.
 */
private suspend fun askBackend(question: String, history: List<ChatMessage>): String =
    withContext(Dispatchers.IO) {
        val historyJson = JSONArray()
        for (m in history) {
            historyJson.put(
                JSONObject()
                    .put("role", if (m.fromUser) "user" else "model")
                    .put("text", m.text)
            )
        }
        val payload = JSONObject()
            .put("message", question)
            .put("history", historyJson)
            .toString()

        val connection = (URL(BACKEND_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 45_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        try {
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            val json = try {
                JSONObject(body)
            } catch (e: Exception) {
                JSONObject()
            }
            when {
                code in 200..299 && json.optString("reply").isNotBlank() ->
                    json.optString("reply").trim()
                json.optString("error").isNotBlank() ->
                    "ಕ್ಷಮಿಸಿ, ಏನೋ ತಪ್ಪಾಯಿತು: ${json.optString("error")}"
                else ->
                    "ಕ್ಷಮಿಸಿ, ಸರ್ವರ್‌ನಿಂದ ಉತ್ತರ ಬರಲಿಲ್ಲ (HTTP $code). ಸ್ವಲ್ಪ ಹೊತ್ತಿನ ನಂತರ ಪ್ರಯತ್ನಿಸಿ."
            }
        } finally {
            connection.disconnect()
        }
    }
