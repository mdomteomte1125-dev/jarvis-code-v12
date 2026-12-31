package com.jarvis.assistant.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.jarvis.assistant.ui.overlay.THEME_NAMES
import com.jarvis.assistant.ui.overlay.ThemeView
import com.jarvis.assistant.ui.theme.JarvisTypography
import com.jarvis.assistant.ui.theme.LocalJarvisPalette

@Composable
fun ThemeSection() {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    val store = remember { context.getSharedPreferences("jarvis_theme", Context.MODE_PRIVATE) }
    var theme by remember { mutableIntStateOf(store.getInt("theme", 0)) }
    var on by remember { mutableStateOf(store.getBoolean("on", true)) }

    Column(Modifier.fillMaxWidth().padding(vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("screen theme", style = JarvisTypography.bodyLight, color = palette.primary)
            Switch(on, { on = it; store.edit().putBoolean("on", it).apply() })
        }
        Text("allow display over other apps", style = JarvisTypography.statusMono, color = palette.primary,
            modifier = Modifier.clickable {
                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            })
        AndroidView(
            factory = { ThemeView(it).apply { level = { 0.6f } } },
            update = { it.theme = theme },
            modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(20.dp)).background(Color.Black)
        )
        THEME_NAMES.forEachIndexed { i, name ->
            Text((if (i == theme) "● " else "○ ") + name, style = JarvisTypography.statusMono, color = palette.primary,
                modifier = Modifier.fillMaxWidth().clickable { theme = i; store.edit().putInt("theme", i).apply() }.padding(vertical = 6.dp))
        }
    }
}
