package com.jarvis.assistant.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.data.JarvisPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import android.widget.Toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CoroutineScope
import android.content.SharedPreferences
import java.net.URLEncoder
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.Intent
import android.content.Context
import android.content.ClipboardManager
import android.content.ClipData

private val agents = listOf(
    "Content Assistant" to "Research the channel using the YouTube data given. Give recent videos, content gaps and recommended topics. Say clearly when data was not found; never invent numbers.",
    "Ideas & Scripting" to "Pick one video idea. Write a 30 second hook, a script outline with intro, main points and CTA, and the target audience.",
    "Title & Thumbnail" to "Give 5 title options, an SEO description, tags and 3 thumbnail concepts.",
    "Comments & Community" to "Analyze ONLY the comments in the YouTube data: sentiment, urgent issues, spam and draft replies that need approval. If none are given, say so.",
    "Master Orchestrator" to "Review all outputs. Point out mistakes or unsupported claims, choose the final title and list what needs approval. Nothing has been published or saved."
)

private fun ask(key: String, system: String, input: String, search: Boolean): String {
    fun parts(t: String) = JSONObject().put("parts", JSONArray().put(JSONObject().put("text", t)))
    val body = JSONObject()
        .put("system_instruction", parts("$system Answer in the language of the user's topic."))
        .put("contents", JSONArray().put(parts(input)))
    if (search) body.put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
    val c = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent")
        .openConnection() as HttpURLConnection
    c.requestMethod = "POST"
    c.doOutput = true
    c.connectTimeout = 30000
    c.readTimeout = 120000
    c.setRequestProperty("Content-Type", "application/json")
    c.setRequestProperty("x-goog-api-key", key)
    c.outputStream.use { it.write(body.toString().toByteArray()) }
    if (c.responseCode != 200) error("HTTP ${c.responseCode}: " + c.errorStream?.bufferedReader()?.readText()?.take(300))
    val out = JSONObject(c.inputStream.bufferedReader().readText())
        .getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
    return (0 until out.length()).joinToString("") { out.getJSONObject(it).optString("text") }
}

private fun yt(path: String, key: String): JSONArray {
    val c = URL("https://www.googleapis.com/youtube/v3/$path&key=$key").openConnection() as HttpURLConnection
    if (c.responseCode != 200) error("YouTube HTTP ${c.responseCode}: " + c.errorStream?.bufferedReader()?.readText()?.take(300))
    return JSONObject(c.inputStream.bufferedReader().readText()).optJSONArray("items") ?: JSONArray()
}

private fun channelData(handle: String, key: String): String {
    val found = yt("channels?part=snippet,statistics,contentDetails&forHandle=" + URLEncoder.encode(handle.trim(), "UTF-8"), key)
    if (found.length() == 0) error("Channel not found. Use the @handle.")
    val channel = found.getJSONObject(0)
    val uploads = channel.getJSONObject("contentDetails").getJSONObject("relatedPlaylists").getString("uploads")
    val list = yt("playlistItems?part=contentDetails&maxResults=10&playlistId=$uploads", key)
    val ids = (0 until list.length()).map { list.getJSONObject(it).getJSONObject("contentDetails").getString("videoId") }
    val out = StringBuilder("Channel: " + channel.getJSONObject("statistics"))
    if (ids.isEmpty()) return out.toString()
    val videos = yt("videos?part=snippet,statistics&id=" + ids.joinToString(","), key)
    for (i in 0 until videos.length()) {
        val v = videos.getJSONObject(i)
        out.append("\nVideo: ${v.getJSONObject("snippet").getString("title")} ${v.optJSONObject("statistics")}")
    }
    for (id in ids.take(3)) try {
        val threads = yt("commentThreads?part=snippet&maxResults=20&videoId=$id", key)
        for (i in 0 until threads.length()) {
            val top = threads.getJSONObject(i).getJSONObject("snippet").getJSONObject("topLevelComment")
            out.append("\nComment: " + top.getJSONObject("snippet").getString("textDisplay").take(200))
        }
    } catch (e: Exception) {
        out.append("\nComments unavailable for one video")
    }
    return out.toString()
}

private object Runner {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    var running by mutableStateOf("")
    var done by mutableStateOf(false)
    val results = mutableStateListOf<Pair<String, String>>()

    private suspend fun <T> retry(block: () -> T): T {
        repeat(2) { attempt ->
            try {
                return withContext(Dispatchers.IO) { block() }
            } catch (e: Exception) {
                val m = e.message.orEmpty()
                if (listOf("HTTP 429", "HTTP 500", "HTTP 503").none { it in m }) throw e
                delay(20000L * (attempt + 1))
            }
        }
        return withContext(Dispatchers.IO) { block() }
    }

    fun load(prefs: SharedPreferences) {
        if (results.isNotEmpty() || running.isNotEmpty()) return
        val saved = JSONArray(prefs.getString("results", "[]"))
        for (i in 0 until saved.length()) saved.getJSONArray(i).let { results.add(it.getString(0) to it.getString(1)) }
        done = prefs.getBoolean("done", false)
    }

    fun save(prefs: SharedPreferences) {
        val all = JSONArray()
        results.forEach { all.put(JSONArray().put(it.first).put(it.second)) }
        prefs.edit().putString("results", all.toString()).putBoolean("done", done).apply()
    }

    fun start(app: Context, prefs: SharedPreferences, key: String, ytKey: String, handle: String, command: String) {
        if (running.isNotEmpty()) return
        load(prefs)
        val previous = results.lastOrNull()?.second.orEmpty().take(2000)
        results.clear()
        done = false
        running = "Reading YouTube"
        scope.launch {
            try {
                var history = "Command: $command\nPrevious run summary: $previous\n" + retry { channelData(handle, ytKey) }
                for ((name, system) in agents) {
                    running = name
                    val reply = retry { ask(key, system, history, false) }
                    results.add(name to reply)
                    history += "\n\n[$name]\n$reply"
                }
                done = true
            } catch (e: Exception) {
                results.add("Error" to (e.message ?: "Unknown error"))
            } finally {
                running = ""
                save(prefs)
                notifyDone(app, done)
            }
        }
    }
}

fun runAgentsSaved(context: Context, command: String) {
    val app = context.applicationContext
    val prefs = app.getSharedPreferences("jarvis_youtube", Context.MODE_PRIVATE)
    val secure = JarvisPreferences(app)
    val handle = prefs.getString("handle", "").orEmpty()
    if (handle.isBlank() || secure.getYoutubeKey().isBlank()) return
    Runner.start(app, prefs, secure.getApiKey().orEmpty(), secure.getYoutubeKey(), handle, command)
}

suspend fun awaitAgents() {
    while (Runner.running.isNotEmpty()) delay(1000)
}

@Composable
fun AgentsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var topic by remember { mutableStateOf("") }
    val secure = remember { JarvisPreferences(context) }
    val prefs = remember { context.getSharedPreferences("jarvis_youtube", Context.MODE_PRIVATE) }
    var handle by remember { mutableStateOf(prefs.getString("handle", "")!!) }
    var ytKey by remember { mutableStateOf(secure.getYoutubeKey()) }
    val results = Runner.results
    LaunchedEffect(Unit) {
        prefs.edit().remove("key").apply()
        Runner.load(prefs)
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val text = results.filter { it.first == "Title & Thumbnail" || it.first == "Ideas & Scripting" }.reversed().joinToString("\n\n") { it.second }
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                .setPrimaryClip(ClipData.newPlainText("video", text))
            val send = Intent(Intent.ACTION_SEND).setType("video/*").putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            try {
                context.startActivity(Intent(send).setPackage("com.google.android.youtube"))
            } catch (e: Exception) {
                context.startActivity(Intent.createChooser(send, "Share video"))
            }
        }
    }
    val running = Runner.running
    var daily by remember { mutableStateOf(prefs.getBoolean("daily", false)) }
    var title by remember { mutableStateOf("") }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= 33) permission.launch("android.permission.POST_NOTIFICATIONS")
    }
    val image = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val ok = saveThumbnail(context, uri, title)
            Toast.makeText(context, if (ok) "Saved to gallery" else "Could not save", Toast.LENGTH_LONG).show()
        }
    }
    val colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
    Column(
        Modifier.fillMaxSize().background(Color(0xFF040C16)).safeDrawingPadding().imePadding()
            .padding(18.dp).verticalScroll(rememberScrollState())
    ) {
        TextButton(onClick = onBack) { Text("← YOUTUBE 5 AGENTS") }
        agents.forEach { (name, _) ->
            val active = running.contains(name)
            val glow = if (active) Color(0xFFFFC94A) else Color(0xFF39D5FF)
            val shape = RoundedCornerShape(14.dp)
            Text(
                name, color = Color.White,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 7.dp)
                    .graphicsLayer { rotationX = 24f; cameraDistance = 10f * density }
                    .shadow(if (active) 20.dp else 10.dp, shape, ambientColor = glow, spotColor = glow)
                    .background(Color(0xFF102638), shape).border(1.dp, glow, shape).padding(14.dp)
            )
        }
        OutlinedTextField(handle, { handle = it }, label = { Text("Channel @handle") }, colors = colors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(ytKey, { ytKey = it }, label = { Text("YouTube Data API key") }, visualTransformation = PasswordVisualTransformation(), colors = colors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(topic, { topic = it }, label = { Text("Your command") }, colors = colors, modifier = Modifier.fillMaxWidth())
        Button(enabled = running.isEmpty() && topic.isNotBlank() && handle.isNotBlank() && ytKey.isNotBlank(), onClick = {
            secure.setYoutubeKey(ytKey.trim())
            prefs.edit().putString("handle", handle).apply()
            Runner.start(context.applicationContext, prefs, secure.getApiKey().orEmpty(), ytKey.trim(), handle, topic)
        }) { Text(if (running.isEmpty()) "Run agents" else "Working: $running") }
        Row {
            Switch(daily, {
                daily = it
                prefs.edit().putBoolean("daily", it).apply()
                setDaily(context, it)
            })
            Text("  Run every day", color = Color.White)
        }
        OutlinedTextField(title, { title = it }, label = { Text("Thumbnail text") }, colors = colors, modifier = Modifier.fillMaxWidth())
        OutlinedButton(enabled = title.isNotBlank(), onClick = { image.launch("image/*") }) { Text("Make thumbnail from photo") }
        results.forEach { (name, text) ->
            Spacer(Modifier.height(16.dp))
            Text(name, color = Color(0xFF39D5FF))
            SelectionContainer { Text(text, color = Color.White) }
        }
        if (Runner.done) {
            Spacer(Modifier.height(16.dp))
            Text("Approve this plan? Nothing is uploaded yet.", color = Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { picker.launch("video/*") }) { Text("Approve & pick video") }
                OutlinedButton(onClick = { Runner.done = false; results.clear(); Runner.save(prefs) }) { Text("Reject") }
            }
        }
    }
}
