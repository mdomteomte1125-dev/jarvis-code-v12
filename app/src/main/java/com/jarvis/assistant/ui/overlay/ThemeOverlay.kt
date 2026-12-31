package com.jarvis.assistant.ui.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.WindowManager

/** Shows the chosen theme above whatever is on screen while Jarvis is in a conversation. */
class ThemeOverlay(private val context: Context, private val level: () -> Float) {
    private val windows = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: ThemeView? = null

    fun show() {
        if (view != null || !Settings.canDrawOverlays(context)) return
        val store = context.getSharedPreferences("jarvis_theme", Context.MODE_PRIVATE)
        if (!store.getBoolean("on", true)) return
        val added = ThemeView(context)
        added.theme = store.getInt("theme", 0)
        added.level = level
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        )
        // Android 12+ blocks touches through overlays that are more opaque than this.
        params.alpha = 0.8f
        runCatching { windows.addView(added, params); view = added }
    }

    fun hide() {
        view?.let { runCatching { windows.removeView(it) } }
        view = null
    }
}
