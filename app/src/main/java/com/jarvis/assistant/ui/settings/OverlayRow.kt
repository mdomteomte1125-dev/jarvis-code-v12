package com.jarvis.assistant.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.ui.theme.JarvisTypography
import com.jarvis.assistant.ui.theme.LocalJarvisPalette

@Composable
fun OverlayRow() {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    Row(
        Modifier.fillMaxWidth().clickable {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + context.packageName))
            )
        }.padding(vertical = 22.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("popup over apps", style = JarvisTypography.bodyLight, color = palette.primary)
        Text(if (Settings.canDrawOverlays(context)) "on" else "allow", style = JarvisTypography.statusMono, color = palette.secondary)
    }
}
