package com.jarvis.assistant.ui.home

import android.net.Uri
import android.widget.VideoView
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.jarvis.assistant.R
import com.jarvis.assistant.data.JarvisPreferences
import com.jarvis.assistant.ui.orb.OrbState

private val Bg = Color(0xFF040B10)
private val Panel = Color(0xFF0C1720)
private val Cyan = Color(0xFF00E5FF)
private val Violet = Color(0xFFB026FF)

@Composable
fun SplashScreen() {
    Box(Modifier.fillMaxSize().background(Color.Black), Alignment.Center) {
        Image(painterResource(R.drawable.splash_logo), "Jarvis", Modifier.fillMaxWidth().padding(24.dp))
    }
}

@Composable
fun HomeScreen(
    orbState: OrbState,
    audioLevel: Float,
    hasApiKey: Boolean,
    transientError: String?,
    prefs: JarvisPreferences,
    heard: String,
    onAsk: (String) -> Unit,
    onOrbTap: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var male by remember { mutableStateOf(prefs.isMale()) }
    var name by remember { mutableStateOf(prefs.getPersona()) }
    var dialog by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(Bg).safeDrawingPadding().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("JARVIS", color = Cyan, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
            TextButton(onOpenSettings) { Text("Settings", color = Color.White) }
        }
        Row(Modifier.fillMaxWidth().height(220.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("MEMORY" to Cyan, "SKILLS" to Color(0xFFFFA726), "SOUL" to Violet, "SYSTEM" to Color(0xFFFFEB3B))
                    .forEach { (label, c) ->
                        Text(label, color = c, fontSize = 12.sp, modifier = Modifier.width(96.dp)
                            .border(1.dp, c, RoundedCornerShape(10.dp))
                            .clickable { if (label == "SYSTEM") onOpenSettings() else dialog = label }
                            .padding(12.dp))
                    }
            }
            Box(Modifier.weight(1f).fillMaxHeight().clickable(onClick = onOrbTap), Alignment.Center) {
                if (orbState == OrbState.SPEAKING) TalkOrb() else Portrait(male, audioLevel)
            }
        }
        Text("● " + (transientError ?: if (!hasApiKey) "add your api key in settings" else orbState.statusLabel()).uppercase(),
            color = Cyan, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(8.dp))
        Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel)
            .verticalScroll(rememberScrollState()).padding(14.dp)) {
            Text("CONVERSATION", color = Color.Gray, fontSize = 11.sp)
            Text(heard.ifBlank { "Start speaking..." }, color = Color.White, modifier = Modifier.padding(vertical = 8.dp))
            Text("Character", color = Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to "Female", true to "Male").forEach { (m, label) ->
                    FilterChip(male == m, {
                        male = m
                        prefs.setMale(m)
                        prefs.setVoice(if (m) "Puck" else "Kore")
                    }, { Text(label) })
                }
            }
            OutlinedTextField(name, { name = it; prefs.setPersona(it) }, label = { Text("Personality") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            listOf("Today's tasks", "Notifications", "Shopping").forEach {
                AssistChip({ onAsk("Help me with: $it") }, { Text(it, color = Color.White) })
            }
        }
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF00A8FF), Violet)))
            .clickable(onClick = onOrbTap).padding(16.dp), Alignment.Center) {
            Text(if (orbState == OrbState.STANDBY) "Start talking" else "Stop", color = Color.White, fontSize = 17.sp)
        }
    }
    dialog?.let { d ->
        var memory by remember { mutableStateOf(prefs.getMemory()) }
        AlertDialog(
            onDismissRequest = { dialog = null },
            confirmButton = {
                TextButton({ if (d == "MEMORY") prefs.setMemory(memory); dialog = null }) { Text("OK") }
            },
            title = { Text(d) },
            text = {
                when (d) {
                    "MEMORY" -> OutlinedTextField(memory, { memory = it }, minLines = 4)
                    "SKILLS" -> Text("Alarm, timer, open links, call contacts, media and volume control, flashlight, open apps, screen control")
                    else -> Text("Name: $name\nCharacter: ${if (male) "Male" else "Female"}")
                }
            }
        )
    }
}

@Composable
private fun TalkOrb() {
    val context = LocalContext.current
    val frames = remember {
        (0..49).mapNotNull { i ->
            val name = "orb/%02d.webp".format(i)
            runCatching { context.assets.open(name).use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
        }
    }
    if (frames.isEmpty()) {
        AndroidView(factory = { c -> VideoView(c).apply { setZOrderOnTop(true); setVideoURI(Uri.parse("android.resource://${c.packageName}/${R.raw.talk_orb}")); setOnPreparedListener { it.isLooping = true; start() } } }, modifier = Modifier.fillMaxWidth().aspectRatio(566f / 360f))
        return
    }
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(frames.size) { while (isActive) { delay(33L); index = (index + 1) % frames.size } }
    Image(bitmap = frames[index], contentDescription = "Jarvis Orb", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(566f / 360f))
}

/** Holographic bust drawn in code, with rotating arcs. */
@Composable
private fun Portrait(male: Boolean, level: Float) {
    val turn by rememberInfiniteTransition(label = "t").animateFloat(
        0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "a")
    Canvas(Modifier.size(180.dp)) {
        val w = size.width
        fun p(x: Float, y: Float) = Offset(x * w, y * w)
        val glow = Brush.verticalGradient(listOf(Color.White, Cyan, Color(0xFF00476B)))
        drawCircle(Brush.radialGradient(listOf(Cyan.copy(alpha = 0.25f + level * 0.4f), Color.Transparent)))
        if (!male) drawOval(glow, p(0.27f, 0.13f), Size(0.46f * w, 0.56f * w), alpha = 0.55f)
        drawOval(glow, p(0.36f, 0.18f), Size(0.28f * w, 0.36f * w))
        drawRect(glow, p(0.44f, 0.50f), Size(0.12f * w, 0.14f * w))
        drawArc(glow, 180f, 180f, true, p(0.20f, 0.62f), Size(0.60f * w, 0.40f * w))
        for (k in 0..2) drawArc(if (k == 1) Violet else Cyan, turn + k * 120f, 70f, false, style = Stroke(3f))
    }
}
