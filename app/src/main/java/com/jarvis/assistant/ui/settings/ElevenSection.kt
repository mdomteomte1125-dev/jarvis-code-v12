package com.jarvis.assistant.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.data.JarvisPreferences
import com.jarvis.assistant.ui.theme.JarvisTypography
import com.jarvis.assistant.ui.theme.LocalJarvisPalette

@Composable
fun ElevenSection() {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    val prefs = remember { JarvisPreferences(context.applicationContext) }
    var on by remember { mutableStateOf(prefs.getEleven("on") == "1") }

    @Composable
    fun field(name: String, label: String, default: String = "", secret: Boolean = false) {
        var value by remember { mutableStateOf(prefs.getEleven(name).ifBlank { default }) }
        OutlinedTextField(value, { value = it; prefs.setEleven(name, it) }, label = { Text(label) }, singleLine = true,
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            textStyle = JarvisTypography.statusMono.copy(color = palette.primary), modifier = Modifier.fillMaxWidth())
    }

    Column(Modifier.fillMaxWidth().padding(vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("elevenlabs real voice", style = JarvisTypography.bodyLight, color = palette.primary)
            Switch(on, { on = it; prefs.setEleven("on", if (it) "1" else "0") })
        }
        field("key", "elevenlabs api key", secret = true)
        field("female", "female voice id")
        field("male", "male voice id")
        field("model", "model id", "eleven_v3")
    }
}
