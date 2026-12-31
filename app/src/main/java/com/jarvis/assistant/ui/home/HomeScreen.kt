package com.jarvis.assistant.ui.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.delay
import com.jarvis.assistant.R
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import com.jarvis.assistant.data.Chat
import kotlin.math.*
import com.jarvis.assistant.ui.orb.JarvisOrb
import com.jarvis.assistant.ui.orb.OrbState
import com.jarvis.assistant.service.JarvisController

private val Bg = Color(0xFF040C16)
private val Cyan = Color(0xFF39D5FF)
private val Gold = Color(0xFFD4A94A)
private val Violet = Color(0xFF8B6CFF)
private val Panel = Color(0xFF08121E)
private val Line = Color(0xFF1E3446)
private val Grad = Brush.horizontalGradient(listOf(Color(0xFF1E7BFF), Color(0xFFC026D3)))

@Composable
fun HomeScreen(
    orbState: OrbState,
    audioLevel: Float,
    hasApiKey: Boolean,
    transientError: String?,
    onOrbTap: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var splash by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(1500); splash = false }
    if (splash) {
        Column(Modifier.fillMaxSize().background(Bg), Arrangement.Center, Alignment.CenterHorizontally) {
            Canvas(Modifier.size(100.dp)) {
                drawCircle(Grad, size.width / 2)
                drawCircle(Bg, size.width / 3)
                drawCircle(Cyan, size.width / 7)
            }
            Spacer(Modifier.height(20.dp))
            Text("JARVIS AI", color = Cyan, fontSize = 24.sp, letterSpacing = 5.sp)
        }
        return
    }
    var showMemory by remember { mutableStateOf(false) }
    if (showMemory) {
        MemoryScreen { showMemory = false }
        return
    }
    var showAgents by remember { mutableStateOf(false) }
    if (showAgents) {
        AgentsScreen { showAgents = false }
        return
    }
    val context = LocalContext.current
    LaunchedEffect(Chat.lines.size) {
        if (Chat.lines.lastOrNull()?.first == "Jarvis") {
            val said = Chat.lines.lastOrNull { it.first == "You" }?.second.orEmpty()
            val isAgent = listOf("agent", "এজেন্ট").any { said.contains(it, ignoreCase = true) }
            val isRun = listOf("run", "start", "চালু", "চালাও").any { said.contains(it, ignoreCase = true) }
            if (isAgent && isRun && said != Chat.handled) {
                Chat.handled = said
                runAgentsSaved(context, said)
            }
        }
    }
    var panel by remember { mutableStateOf("HOME") }
    val store = LocalContext.current.getSharedPreferences("jarvis_memory", Context.MODE_PRIVATE)
    var character by remember { mutableStateOf(store.getString("character", "Female")!!) }
    var femaleName by remember { mutableStateOf(store.getString("name_female", "Jarvis")!!) }
    var maleName by remember { mutableStateOf(store.getString("name_male", "Jarvis")!!) }
    val controller = JarvisController.getInstance(LocalContext.current)
    Column(
        Modifier.fillMaxSize().background(Bg).safeDrawingPadding().padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("JARVIS", color = Cyan, fontSize = 22.sp, letterSpacing = 4.sp)
            OutlinedButton(onClick = onOpenSettings) { Text("Settings", color = Color.White) }
        }
        Box(Modifier.fillMaxWidth().height(220.dp)) {
            val cards = listOf("MEMORY" to Cyan, "SKILLS" to Gold, "SOUL" to Violet, "SYSTEM" to Gold)
            Canvas(Modifier.fillMaxSize()) {
                cards.forEachIndexed { i, card ->
                    val from = Offset(90.dp.toPx(), (47 + i * 42).dp.toPx())
                    val bend = Offset(106.dp.toPx(), from.y)
                    val join = Offset(122.dp.toPx(), (101 + i * 6).dp.toPx())
                    val end = Offset(size.width - 195.dp.toPx(), join.y)
                    listOf(from to bend, bend to join, join to end).forEach { (x, y) ->
                        drawLine(card.second.copy(alpha = 0.25f), x, y, 8f)
                        drawLine(card.second, x, y, 3f)
                    }
                    drawCircle(card.second, 6f, bend)
                }
            }
            Column(Modifier.padding(top = 30.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                cards.forEach { (label, color) ->
                    val shape = RoundedCornerShape(9.dp)
                    Box(
                        Modifier.size(90.dp, 34.dp).background(color.copy(alpha = 0.14f), shape)
                            .border(1.dp, color, shape).clickable {
                                when (label) {
                                    "MEMORY" -> showMemory = true
                                    "SYSTEM" -> onOpenSettings()
                                    "SKILLS" -> showAgents = true
                                    else -> panel = label
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) { Text(label, color = Color.White, fontSize = 11.sp) }
                }
            }
            Box(Modifier.align(Alignment.CenterEnd)) {
                Avatar(character == "Female", orbState, audioLevel, onOrbTap)
            }
        }
        Text(
            transientError ?: if (!hasApiKey) "Add your API key in Settings" else "● ${orbState.name}",
            color = Cyan, fontSize = 12.sp,
            modifier = Modifier.border(1.dp, Line, RoundedCornerShape(12.dp)).padding(12.dp, 5.dp)
        )
        val shape = RoundedCornerShape(16.dp)
        Column(
            Modifier.fillMaxWidth().weight(1f).padding(vertical = 12.dp)
                .graphicsLayer { rotationX = 4f; cameraDistance = 14f * density; shadowElevation = 16.dp.toPx(); this.shape = shape }
                .background(Panel, shape)
                .border(1.dp, Line, shape).padding(14.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                panel == "SOUL" -> {
                    TextButton(onClick = { panel = "HOME" }) { Text("Character  ✕", color = Color.White) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("Female", "Male").forEach {
                            FilterChip(character == it, {
                                character = it
                                store.edit().putString("character", it).apply()
                                controller.prefs.refreshVoice()
                                controller.restartWakeWord()
                            }, { Text(it, color = Color.White) })
                        }
                    }
                    OutlinedTextField(femaleName, { femaleName = it }, label = { Text("Female name (English)") },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                    OutlinedTextField(maleName, { maleName = it }, label = { Text("Male name (English)") },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                    TextButton(onClick = {
                        store.edit().putString("name_female", femaleName.trim()).putString("name_male", maleName.trim()).apply()
                        controller.restartWakeWord()
                        panel = "HOME"
                    }) { Text("Save names", color = Cyan) }
                }
                panel != "HOME" -> {
                    TextButton(onClick = { panel = "HOME" }) { Text("$panel  ✕", color = Cyan) }
                    val hint = when (panel) {
                        "Today's tasks" -> "Say: what are my tasks today?"
                        "Notifications" -> "Say: read my notifications"
                        "Shopping list" -> "Say: what is on my shopping list?"
                        else -> "Open an app, read notifications, check tasks"
                    }
                    Text(hint, color = Color.White)
                }
                orbState != OrbState.STANDBY || Chat.lines.isNotEmpty() -> {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("CONVERSATION", color = Color.Gray, fontSize = 11.sp)
                        TextButton(onClick = { Chat.lines.clear() }) { Text("Clear", color = Cyan) }
                    }
                    Chat.lines.takeLast(20).forEach { (who, text) ->
                        Box(Modifier.fillMaxWidth(), contentAlignment = if (who == "You") Alignment.CenterEnd else Alignment.CenterStart) {
                            Column(Modifier.padding(bottom = 8.dp).background(Line, RoundedCornerShape(12.dp)).padding(10.dp)) {
                                Text(who, color = Cyan, fontSize = 10.sp)
                                Text(text, color = Color.White)
                            }
                        }
                    }
                }
                else -> {
                    Text("Neural memory", color = Color.White, fontSize = 17.sp)
                    Text("See what your assistant remembers, as a 3D brain.", color = Color.Gray, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { showMemory = true }) { Text("Open 3D brain") }
                }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            listOf("Today's tasks", "Notifications", "Shopping list").forEach {
                AssistChip({ panel = it }, { Text(it, color = Color.White) })
            }
        }
        Spacer(Modifier.height(8.dp))
        GradientButton(if (orbState == OrbState.STANDBY) "Start talking" else "Stop", onOrbTap)
    }
}

@Composable
private fun GradientButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(54.dp).background(Grad, RoundedCornerShape(27.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(label, color = Color.White, fontSize = 17.sp) }
}

@Composable
private fun MemoryScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val store = remember { context.getSharedPreferences("jarvis_memory", Context.MODE_PRIVATE) }
    var items by remember { mutableStateOf(store.getStringSet("items", emptySet())!!.sorted()) }
    var input by remember { mutableStateOf("") }
    val kinds = listOf("Projects", "Preferences", "People", "Pinned", "Routines")
    var kind by remember { mutableStateOf("Pinned") }
    var turn by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var menu by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<String?>(null) }
    val dots = remember { mutableListOf<Pair<Offset, String>>() }
    fun save(list: List<String>) {
        items = list
        store.edit().putStringSet("items", list.toSet()).apply()
    }
    Column(Modifier.fillMaxSize().background(Bg).safeDrawingPadding().imePadding().padding(20.dp)) {
        TextButton(onClick = onBack) { Text("← NEURAL MEMORY · ${items.size} saved", color = Cyan) }
        Canvas(Modifier.fillMaxWidth().height(220.dp).pointerInput(Unit) {
            detectTapGestures { tap ->
                selected = dots.minByOrNull { (it.first - tap).getDistance() }
                    ?.takeIf { (it.first - tap).getDistance() < 60f }?.second
            }
        }.pointerInput(Unit) {
            detectTransformGestures { _, pan, z, _ ->
                turn += pan.x / 150f
                zoom = (zoom * z).coerceIn(0.7f, 2f)
            }
        }) {
            var previous: Offset? = null
            dots.clear()
            for (i in 0 until 1400 + items.size) {
                val saved = i >= 1400
                val n = if (saved) ((i - 1399) * 311) % 1400 else i
                val y = 1f - 2f * (n + .5f) / 1400f
                val a = n * 2.39996f + turn
                val r = sqrt(1f - y * y) * (1f + .08f * sin(7f * a + 9f * y))
                val p = Offset(center.x + cos(a) * r * size.width * .4f * zoom, center.y + y * size.height * .38f * zoom)
                drawCircle(if (saved) Gold else Cyan.copy(alpha = (.55f + .4f * sin(a) * r).coerceIn(.1f, 1f)), if (saved) 11f else 2.5f, p)
                if (saved) {
                    dots.add(p to items[i - 1400])
                    previous?.let { drawLine(Violet, it, p, 2f) }
                    previous = p
                }
            }
        }
        Text(kinds.joinToString("   ") { k -> "$k ${items.count { it.startsWith("$k:") }}" }, color = Violet, fontSize = 11.sp)
        Box {
            OutlinedButton(onClick = { menu = true }) { Text("● $kind ▾", color = Color.White) }
            DropdownMenu(menu, { menu = false }) {
                kinds.forEach { DropdownMenuItem({ Text(it) }, { kind = it; menu = false }) }
            }
        }
        selected?.let { item ->
            AlertDialog(
                onDismissRequest = { selected = null },
                text = { Text(item) },
                confirmButton = { TextButton(onClick = { selected = null }) { Text("Close") } },
                dismissButton = { TextButton(onClick = { save(items - item); selected = null }) { Text("Delete") } }
            )
        }
        LazyColumn(Modifier.weight(1f)) {
            items(items) { item ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(item, color = Color.White, modifier = Modifier.weight(1f))
                    TextButton(onClick = { save(items - item) }) { Text("Delete", color = Gold) }
                }
            }
        }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            placeholder = { Text("Type something to remember") },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        GradientButton("+ Add") {
            if (input.isNotBlank()) save((items + "$kind: ${input.trim()}").distinct())
            input = ""
        }
    }
}

@Composable
private fun Avatar(female: Boolean, state: OrbState, level: Float, onClick: () -> Unit) {
    val t = rememberInfiniteTransition(label = "avatar")
    val sway by t.animateFloat(-1f, 1f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "sway")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "spin")
    val voice = if (state == OrbState.SPEAKING) level.coerceIn(0f, 1f) else 0f
    val form = remember { Animatable(1f) }
    LaunchedEffect(female) {
        form.snapTo(0f)
        form.animateTo(1f, tween(900))
    }
    var drag by remember { mutableStateOf<Offset?>(null) }
    val context = LocalContext.current
    val face = remember(female) {
        val full = BitmapFactory.decodeResource(context.resources, if (female) R.drawable.avatar_female else R.drawable.avatar_male)
        val side = minOf(full.width, full.height)
        val top = ((full.height - side) * if (female) 0.2f else 0.5f).toInt()
        Bitmap.createScaledBitmap(Bitmap.createBitmap(full, (full.width - side) / 2, top, side, side), 512, 512, true)
    }
    Box(
        Modifier.size(190.dp)
            .pointerInput(Unit) {
                detectDragGestures(onDragEnd = { drag = null }, onDragCancel = { drag = null }) { change, amount ->
                    change.consume()
                    val now = drag ?: Offset.Zero
                    drag = Offset((now.x + amount.x / 150f).coerceIn(-1f, 1f), (now.y + amount.y / 150f).coerceIn(-1f, 1f))
                }
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            listOf(0f, 120f, 240f).forEach {
                drawArc(Cyan, spin + it, 80f, false, style = Stroke(4f + 14f * voice))
            }
        }
        Canvas(Modifier.size(170.dp).graphicsLayer {
            alpha = form.value
            scaleX = 1f + voice * 0.06f
            scaleY = 1f + voice * 0.06f
        }.clip(CircleShape)) {
            val verts = depthMesh(female, size.width, (drag?.x ?: (sway * 0.8f)) * 0.26f, (drag?.y ?: 0f) * 0.14f)
            drawIntoCanvas { it.nativeCanvas.drawBitmapMesh(face, MESH, MESH, verts, 0, null, 0, Paint(Paint.FILTER_BITMAP_FLAG)) }
        }
        Canvas(Modifier.size(170.dp)) {
            val f = form.value
            if (f < 1f) for (i in 0 until 500) {
                val a = i * 2.39996f
                val r = sqrt(i / 500f) * size.width / 2 * (1f + (1f - f) * (i % 7) / 8f)
                drawCircle(Cyan.copy(alpha = 1f - f), 3f, Offset(center.x + cos(a) * r, center.y + sin(a) * r))
            }
        }
    }
}

private const val MESH = 48

/** Vertex positions for the portrait: a depth bump on the face and hands, rotated by yaw and pitch. */
private fun depthMesh(female: Boolean, width: Float, yaw: Float, pitch: Float): FloatArray {
    val out = FloatArray((MESH + 1) * (MESH + 1) * 2)
    var k = 0
    for (row in 0..MESH) for (col in 0..MESH) {
        val u = col / MESH.toFloat()
        val v = row / MESH.toFloat()
        fun bump(cx: Float, cy: Float, rx: Float, ry: Float): Float {
            val dx = (u - cx) / rx
            val dy = (v - cy) / ry
            val d = dx * dx + dy * dy
            return exp(-d * d)
        }
        var z = if (female) max(bump(.56f, .39f, .21f, .28f) * .34f, bump(.52f, .84f, .18f, .14f) * .30f)
        else maxOf(bump(.50f, .39f, .18f, .23f) * .26f, bump(.67f, .56f, .15f, .25f) * .30f, bump(.44f, .76f, .17f, .21f) * .27f)
        z += bump(.5f, 1f, .6f, .55f) * .1f - .12f
        val x = u * 2f - 1f
        val y = 1f - v * 2f
        val x2 = x * cos(yaw) + z * sin(yaw)
        val z1 = z * cos(yaw) - x * sin(yaw)
        val y2 = y * cos(pitch) + z1 * sin(pitch)
        val z2 = z1 * cos(pitch) - y * sin(pitch)
        val scale = 1.18f / (1f - z2 * .22f)
        out[k++] = (x2 * scale + 1f) * width / 2f
        out[k++] = (1f - y2 * scale) * width / 2f
    }
    return out
}
