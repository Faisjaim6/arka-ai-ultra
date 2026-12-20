package com.arkaai.ultra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ArkaApp() }
    }
}

private data class ChatMessage(val role: String, val content: String)

private val bg = Color(0xFF0B1020)
private val panel = Color(0xFF151D31)
private val accent = Color(0xFF8175FF)
private val muted = Color(0xFF9AA6BD)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArkaApp() {
    var apiKey by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("openrouter/auto") }
    var showSettings by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf("Chat") }
    val messages = remember { mutableStateListOf<ChatMessage>() }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent,
            background = bg,
            surface = panel,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Scaffold(containerColor = bg) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).background(bg)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(42.dp).background(accent, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) { Text("A", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text("ARKA AI ULTRA", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("Personal AI Assistant", color = muted, fontSize = 11.sp)
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Pengaturan", tint = muted)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Chat", "Film Studio").forEach { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(tab) },
                            leadingIcon = null
                        )
                    }
                }
                if (selectedTab == "Film Studio") {
                    FilmStudioScreen()
                } else {
                    if (messages.isEmpty()) {
                        Column(
                            Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Apa yang ingin kamu buat?", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text("Tanyakan sesuatu, buat ide, atau mulai menulis.", color = muted)
                            Spacer(Modifier.height(22.dp))
                            Suggestion("Buatkan ide cerita film", Modifier.fillMaxWidth()) { prompt = "Buatkan ide cerita film yang menarik." }
                            Suggestion("Jelaskan sesuatu dengan sederhana", Modifier.fillMaxWidth()) { prompt = "Jelaskan cara kerja kecerdasan buatan dengan sederhana." }
                            Suggestion("Bantu saya membuat program", Modifier.fillMaxWidth()) { prompt = "Bantu saya membuat program sederhana." }
                        }
                    } else {
                        LazyColumn(
                            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(messages) { msg -> MessageBubble(msg) }
                            if (busy) item { Text("ARKA sedang berpikir…", color = muted, modifier = Modifier.padding(8.dp)) }
                        }
                    }
                    if (error.isNotBlank()) Text(error, color = Color(0xFFFF8A8A), modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp).background(panel, RoundedCornerShape(22.dp)).padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 12.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 15.sp),
                            decorationBox = { inner ->
                                Box {
                                    if (prompt.isEmpty()) Text("Kirim pesan ke ARKA…", color = muted)
                                    inner()
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                        )
                        IconButton(
                            enabled = !busy && prompt.isNotBlank(),
                            onClick = {
                                val question = prompt.trim()
                                prompt = ""
                                messages.add(ChatMessage("user", question))
                                error = ""
                                if (apiKey.isBlank()) {
                                    error = "Masukkan API key di Pengaturan terlebih dahulu."
                                } else {
                                    busy = true
                                    // The network request is launched by the composable coroutine scope below.
                                }
                            }
                        ) { Icon(Icons.Default.Send, contentDescription = "Kirim", tint = accent) }
                    }
                    // Send handling is attached to the state below to keep network work off the UI thread.
                    LaunchedEffect(messages.size, busy) {
                        if (busy && messages.lastOrNull()?.role == "user") {
                            val snapshot = messages.toList()
                            try {
                                val answer = OpenRouterClient.chat(apiKey, model, snapshot)
                                messages.add(ChatMessage("assistant", answer))
                            } catch (e: Exception) {
                                error = e.message ?: "Terjadi kesalahan saat menghubungi AI."
                            } finally {
                                busy = false
                            }
                        }
                    }
                }
            }
        }

        if (showSettings) {
            AlertDialog(
                onDismissRequest = { showSettings = false },
                title = { Text("Pengaturan ARKA AI") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("OpenRouter API key", fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = { Text("Tempel API key") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true
                        )
                        Text("Model", fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it },
                            label = { Text("ID model OpenRouter") },
                            singleLine = true
                        )
                        Text("API key hanya disimpan sementara di memori aplikasi dan akan hilang saat aplikasi ditutup.", color = muted, fontSize = 12.sp)
                    }
                },
                confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Simpan") } },
                dismissButton = { TextButton(onClick = { showSettings = false }) { Text("Tutup") } }
            )
        }
    }
}

@Composable
private fun Suggestion(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier.padding(vertical = 4.dp), shape = RoundedCornerShape(14.dp)) {
        Text(text, color = Color.White)
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val user = message.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (user) Arrangement.End else Arrangement.Start) {
        Surface(
            color = if (user) Color(0xFF34305E) else panel,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(if (user) 0.88f else 0.96f)
        ) {
            Text(message.content, Modifier.padding(14.dp), color = Color.White, fontSize = 15.sp)
        }
    }
}

@Composable
private fun FilmStudioScreen() {
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("ARKA Film Studio", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Ruang kerja untuk merancang film AI.", color = muted)
        listOf(
            "1. Ide dan naskah film",
            "2. Pembagian adegan / storyboard",
            "3. Prompt gambar karakter",
            "4. Prompt video per adegan",
            "5. Penggabungan dan penyuntingan"
        ).forEach {
            Surface(color = panel, shape = RoundedCornerShape(14.dp)) {
                Text(it, Modifier.fillMaxWidth().padding(16.dp), color = Color.White)
            }
        }
        Text("Generator video belum dihubungkan. Tahap berikutnya kita tambahkan setelah chat AI berhasil.", color = muted, fontSize = 13.sp)
    }
}

private object OpenRouterClient {
    private val client = OkHttpClient.Builder()
        .callTimeout(90, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun chat(apiKey: String, model: String, history: List<ChatMessage>): String =
        withContext(Dispatchers.IO) {
            val messageArray = JSONArray()
            messageArray.put(
                JSONObject()
                    .put("role", "system")
                    .put("content", "Kamu adalah ARKA AI, asisten pribadi yang cerdas, kritis, jujur, dan menggunakan bahasa Indonesia. Jangan mengarang fakta.")
            )
            history.forEach { messageArray.put(JSONObject().put("role", it.role).put("content", it.content)) }
            val body = JSONObject()
                .put("model", model)
                .put("messages", messageArray)
                .put("temperature", 0.7)
                .toString()
                .toRequestBody(jsonType)

            val request = Request.Builder()
                .url("https://openrouter.ai/api/v1/chat/completions")
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                val responseText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = try { JSONObject(responseText).optJSONObject("error")?.optString("message") } catch (_: Exception) { null }
                    throw IOException("OpenRouter ${response.code}: ${detail ?: response.message}")
                }
                val root = JSONObject(responseText)
                root.getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").optString("content", "AI tidak mengirim jawaban.")
            }
        }
}
