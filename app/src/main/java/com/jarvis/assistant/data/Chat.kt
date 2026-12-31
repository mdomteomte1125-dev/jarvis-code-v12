package com.jarvis.assistant.data

import androidx.compose.runtime.mutableStateListOf
import android.os.Handler
import android.os.Looper

object Chat {
    val lines = mutableStateListOf<Pair<String, String>>()
    var handled = ""
    private val main = Handler(Looper.getMainLooper())
    fun add(who: String, text: String) {
        main.post {
            val last = lines.lastOrNull()
            if (last?.first == who) lines[lines.lastIndex] = who to last.second + text
            else lines.add(who to text)
        }
    }
}
