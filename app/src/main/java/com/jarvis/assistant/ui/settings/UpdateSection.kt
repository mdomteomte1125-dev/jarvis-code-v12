package com.jarvis.assistant.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.ui.theme.JarvisTypography
import com.jarvis.assistant.ui.theme.LocalJarvisPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Reads {"versionCode":3,"versionName":"1.2","apkUrl":"https://..."} and offers the APK if it is newer. */
@Composable
fun UpdateSection() {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("jarvis_update", Context.MODE_PRIVATE) }
    @Suppress("DEPRECATION")
    val info = remember { context.packageManager.getPackageInfo(context.packageName, 0) }
    @Suppress("DEPRECATION")
    val current = info.versionCode
    var link by remember { mutableStateOf(prefs.getString("url", "")!!) }
    var status by remember { mutableStateOf("") }
    var apk by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().padding(vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("app update  ·  version ${info.versionName}", style = JarvisTypography.bodyLight, color = palette.primary)
        OutlinedTextField(link, { link = it; apk = ""; status = "" }, label = { Text("update link (https)") },
            singleLine = true, textStyle = JarvisTypography.statusMono.copy(color = palette.primary), modifier = Modifier.fillMaxWidth())
        Text(if (busy) "checking..." else "check for update", style = JarvisTypography.statusMono, color = palette.primary,
            modifier = Modifier.clickable(enabled = !busy) {
                val address = link.trim()
                if (!address.startsWith("https://")) {
                    status = "enter a link that starts with https://"
                    return@clickable
                }
                prefs.edit().putString("url", address).apply()
                busy = true
                apk = ""
                scope.launch {
                    try {
                        val json = withContext(Dispatchers.IO) {
                            val c = URL(address).openConnection() as HttpURLConnection
                            c.connectTimeout = 15000
                            c.readTimeout = 15000
                            try { JSONObject(c.inputStream.bufferedReader().readText()) } finally { c.disconnect() }
                        }
                        if (json.getInt("versionCode") > current) {
                            val file = json.getString("apkUrl")
                            require(file.startsWith("https://"))
                            apk = file
                            status = "new version ${json.getString("versionName")} is available"
                        } else status = "you have the latest version"
                    } catch (e: Exception) {
                        status = "could not check. look at the link and internet"
                    }
                    busy = false
                }
            }.padding(vertical = 6.dp))
        if (status.isNotEmpty()) Text(status, style = JarvisTypography.statusMono, color = palette.secondary)
        if (apk.isNotEmpty()) Text("download update", style = JarvisTypography.statusMono, color = palette.primary,
            modifier = Modifier.clickable {
                try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(apk))) }
                catch (e: Exception) { status = "no browser found" }
            }.padding(vertical = 6.dp))
    }
}
