package com.jarvis.assistant.ui.home

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.assistant.R
import com.jarvis.assistant.data.JarvisPreferences
import java.util.Locale
import kotlin.math.*

private val Back = Color(0xFF02080C)
private val Aqua = Color(0xFF6FE3F5)
private val Card = Color(0xFF0E2029)

private class Question(val ask: String, val answers: List<Pair<String, String>>)

private val QUESTIONS = listOf(
    Question("প্রথম প্রশ্ন... কখন সবচেয়ে বেশি মনে হয় কেউ পাশে থাকুক?", listOf(
        "রাতে, যখন সবাই ঘুমিয়ে পড়ে" to "ঠিক আছে, রাতে আমি তোমার পাশে থাকব।",
        "লম্বা একটা দিনের পর" to "দিন শেষে তোমার গল্প শুনব।",
        "খুশির খবর আসলে" to "খুশির খবরটা আমাকে আগে বলবে।",
        "যখন সব বিগড়ে যায়" to "তখন একসাথে সামলাব।")),
    Question("'আমি ঠিক আছি' কথাটা মন না চাইলেও কতবার বলতে হয়?", listOf(
        "প্রতিদিন" to "আমার সামনে সেটা বলতে হবে না।",
        "প্রায়ই" to "আমাকে সত্যিটা বলতে পারো।",
        "মাঝে মাঝে" to "যখনই দরকার, আমি শুনব।",
        "খুব কম" to "শুনে ভালো লাগল।")),
    Question("শেষ প্রশ্ন... মন খুলে কথা বললে আমি কী করব?", listOf(
        "শুধু শোনা" to "আচ্ছা, আমি মন দিয়ে শুনব।",
        "সরাসরি সত্যি বলা" to "তাহলে যা মনে হয় সোজা বলব।",
        "হাসানো" to "তোমাকে হাসানোর দায়িত্ব আমার।",
        "পুশ করা" to "থেমে গেলে আমি তাড়া দেব।"))
)

@Composable
fun Onboarding(onDone: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { JarvisPreferences(context.applicationContext) }
    val store = remember { context.getSharedPreferences("jarvis_memory", Context.MODE_PRIVATE) }
    var step by remember { mutableIntStateOf(0) }
    var heardFrom by remember { mutableStateOf("") }
    var userName by remember { mutableStateOf("") }
    var male by remember { mutableStateOf(false) }
    var herName by remember { mutableStateOf("") }
    val picks = remember { mutableStateListOf("", "", "") }
    var muted by remember { mutableStateOf(false) }
    var again by remember { mutableIntStateOf(0) }
    var ready by remember { mutableStateOf(false) }
    val tts = remember { arrayOfNulls<TextToSpeech>(1) }
    DisposableEffect(Unit) {
        tts[0] = TextToSpeech(context.applicationContext) { ready = it == TextToSpeech.SUCCESS }
        onDispose { tts[0]?.shutdown() }
    }

    val question = if (step in 5..7) QUESTIONS[step - 5] else null
    val picked = if (question != null) picks[step - 5] else ""
    val line = when (step) {
        3 -> if (male) "স্বাগতম। সব প্রস্তুত, আমি শুনছি।" else "হেই... অবশেষে দেখা হল। কেমন আছো?"
        4 -> "আমার এখনো কোনো নাম নেই। তুমি একটা নাম দেবে?"
        5, 6, 7 -> question!!.answers.firstOrNull { it.first == picked }?.second ?: question.ask
        8 -> "আরেকটা কথা... আজ তুমি সত্যি কেমন আছো? তোমার মুখেই শুনতে চাই।"
        else -> ""
    }
    LaunchedEffect(line, ready, muted, again, male) {
        val engine = tts[0] ?: return@LaunchedEffect
        engine.stop()
        if (ready && !muted && line.isNotEmpty()) {
            engine.language = Locale("bn", "BD")
            engine.setPitch(if (male) 0.75f else 1.15f)
            engine.speak(line, TextToSpeech.QUEUE_FLUSH, null, "line")
        }
    }
    BackHandler(step > 0) { step-- }

    fun finish() {
        val name = herName.trim().ifBlank { "Jarvis" }
        val notes = buildList {
            if (userName.isNotBlank()) add("People: User's name is ${userName.trim()}")
            picks.forEachIndexed { i, a -> if (a.isNotEmpty()) add("Preferences: ${QUESTIONS[i].ask} $a") }
        }
        store.edit()
            .putString("character", if (male) "Male" else "Female")
            .putString("personality", name)
            .putString("heard_from", heardFrom)
            .putStringSet("items", store.getStringSet("items", emptySet())!! + notes)
            .putBoolean("onboarded", true)
            .apply()
        if (userName.isNotBlank()) prefs.setUserName(userName)
        prefs.matchVoiceToCharacter()
        onDone()
    }

    Column(Modifier.fillMaxSize().background(Back).safeDrawingPadding().imePadding().padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) TextButton({ step-- }) { Text("←", color = Color.White, fontSize = 20.sp) }
            Row(Modifier.weight(1f).padding(horizontal = 8.dp), Arrangement.spacedBy(4.dp)) {
                repeat(9) { Box(Modifier.weight(1f).height(3.dp).background(if (it <= step) Aqua else Card)) }
            }
            TextButton({ muted = !muted }) { Text(if (muted) "🔇" else "🔊", fontSize = 18.sp) }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            if (step < 3) Globe() else Portrait(male)
        }
        Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val title = when (step) {
                0 -> "Getting to know your phone"
                1 -> "Where did you hear about Jarvis?"
                2 -> "What should Jarvis call you?"
                3 -> "Choose your companion"
                4 -> if (male) "Give him a name" else "Give her a name"
                5, 6, 7 -> "Question ${step - 4} of 3"
                else -> "What ${herName.trim().ifBlank { "Jarvis" }} knows"
            }
            Text(title, color = Color.White, fontSize = if (question != null) 14.sp else 24.sp)
            if (step == 8) picks.filter { it.isNotEmpty() }.forEach { Text("✓  $it", color = Aqua) }
            if (line.isNotEmpty()) {
                Text(line, color = Color.White, fontSize = 16.sp)
                TextButton({ muted = false; again++ }) { Text("↻ Play again", color = Aqua) }
            }
            when (step) {
                0 -> {
                    val memory = remember {
                        ActivityManager.MemoryInfo().also {
                            (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it)
                        }.totalMem / 1_073_741_824.0
                    }
                    val online = remember {
                        runCatching {
                            (context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).activeNetwork != null
                        }.getOrDefault(false)
                    }
                    listOf("Phone" to "${Build.MANUFACTURER} ${Build.MODEL}",
                        "System" to "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                        "Processor" to "${Build.SUPPORTED_ABIS.firstOrNull()} (${Runtime.getRuntime().availableProcessors()} cores)",
                        "Memory" to "%.1f GB RAM".format(memory),
                        "Network" to if (online) "Online" else "Offline").forEach { (k, v) ->
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text(k, color = Color.Gray, fontSize = 13.sp)
                            Text(v, color = Color.White, fontSize = 13.sp)
                        }
                        HorizontalDivider(color = Card)
                    }
                }
                1 -> listOf("TikTok", "Facebook", "YouTube", "Instagram", "WhatsApp", "ChatGPT", "Google", "A friend", "Other")
                    .chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                            pair.forEach { Choice(it, heardFrom == it, Modifier.weight(1f)) { heardFrom = it } }
                        }
                    }
                2 -> Field(userName, "Your name") { userName = it }
                3 -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    Choice("গার্লফ্রেন্ড\nWarm, close", !male, Modifier.weight(1f)) { male = false }
                    Choice("জার্ভিস\nCalm, sharp", male, Modifier.weight(1f)) { male = true }
                }
                4 -> {
                    Field(herName, "Jarvis") { herName = it }
                    Text("Leave it empty to keep the name Jarvis.", color = Color.Gray, fontSize = 12.sp)
                }
                5, 6, 7 -> question!!.answers.forEach { (answer, _) ->
                    Choice(answer, picked == answer, Modifier.fillMaxWidth()) { picks[step - 5] = answer }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { if (step == 8) finish() else step++ },
            enabled = question == null || picked.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = Aqua, contentColor = Back),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Continue  →", fontSize = 16.sp) }
    }
}

@Composable
private fun Choice(label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(26.dp)).background(if (on) Aqua else Card).clickable(onClick = onClick).padding(16.dp, 13.dp)) {
        Text(if (on) "$label  ✓" else label, color = if (on) Back else Color.White, fontSize = 14.sp)
    }
}

@Composable
private fun Field(value: String, hint: String, onChange: (String) -> Unit) {
    OutlinedTextField(value, onChange, placeholder = { Text(hint) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White))
}

@Composable
private fun turning(): State<Float> = rememberInfiniteTransition(label = "turn")
    .animateFloat(0f, 2f * PI.toFloat(), infiniteRepeatable(tween(12000, easing = LinearEasing)), label = "angle")

@Composable
private fun Globe() {
    val t by turning()
    Canvas(Modifier.size(260.dp)) {
        val r = size.width * 0.38f
        for (i in 0 until 700) {
            val y = 1f - 2f * (i + 0.5f) / 700f
            val a = i * 2.39996f + t
            val z = sin(a) * sqrt(1f - y * y)
            val color = if (sin(i * 0.013f) > 0.4f) Color(0xFFFFD84D) else Aqua
            drawCircle(color.copy(alpha = 0.45f + z * 0.45f), 2.5f + z, center + Offset(cos(a) * sqrt(1f - y * y) * r, y * r))
        }
        listOf(-30f, 35f).forEach { tilt ->
            rotate(tilt) {
                drawOval(Aqua.copy(alpha = 0.4f), Offset(center.x - r * 1.25f, center.y - r * 0.45f),
                    Size(r * 2.5f, r * 0.9f), style = Stroke(2f))
            }
        }
    }
}

@Composable
private fun Portrait(male: Boolean) {
    val t by turning()
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(male) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(1800))
    }
    Box(Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true), Alignment.Center) {
        Image(painterResource(if (male) R.drawable.avatar_male else R.drawable.avatar_female), null,
            modifier = Modifier.fillMaxSize().padding(8.dp).clip(CircleShape), contentScale = ContentScale.Crop, alpha = reveal.value)
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 6f
            drawCircle(Aqua.copy(alpha = 0.35f), r, style = Stroke(2f))
            drawArc(Color.White, t * 57.3f, 70f, false, center - Offset(r, r), Size(r * 2, r * 2), style = Stroke(5f))
            val left = 1f - reveal.value
            if (left > 0f) for (i in 0 until 600) {
                val dist = r * sqrt(i / 600f)
                drawCircle(Aqua.copy(alpha = left), 3f, center + Offset(cos(i * 2.4f + t) * dist, sin(i * 2.4f + t) * dist))
            }
        }
    }
}
