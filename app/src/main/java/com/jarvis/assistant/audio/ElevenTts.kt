package com.jarvis.assistant.audio

import com.google.gson.JsonObject
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Speaks Jarvis's replies with an ElevenLabs voice, one sentence at a time, as 24 kHz PCM. */
class ElevenTts(
    private val apiKey: String,
    private val voiceId: String,
    private val model: String,
    private val onPcm: (ByteArray) -> Unit,
    private val onError: (String) -> Unit
) {
    private val http = OkHttpClient.Builder().readTimeout(30, TimeUnit.SECONDS).build()
    private val worker = Executors.newSingleThreadExecutor()
    private val generation = AtomicInteger(0)
    private val pending = AtomicInteger(0)
    private val buffer = StringBuilder()
    @Volatile private var call: Call? = null
    @Volatile var failed = false
        private set

    fun isBusy() = pending.get() > 0

    @Synchronized
    fun add(text: String) {
        buffer.append(text)
        val end = buffer.indexOfLast { it in ".?!।\n" }
        // Wait for a reasonably long piece so the voice does not sound choppy.
        if (end >= 40) {
            speak(buffer.substring(0, end + 1))
            buffer.delete(0, end + 1)
        }
    }

    @Synchronized
    fun flush() {
        speak(buffer.toString())
        buffer.setLength(0)
    }

    @Synchronized
    fun interrupt() {
        generation.incrementAndGet()
        buffer.setLength(0)
        call?.cancel()
    }

    fun close() {
        interrupt()
        worker.shutdown()
    }

    private fun speak(text: String) {
        if (text.isBlank() || worker.isShutdown) return
        val mine = generation.get()
        pending.incrementAndGet()
        worker.execute {
            try {
                if (mine == generation.get()) stream(text.trim(), mine)
            } catch (e: Exception) {
                if (mine == generation.get()) fail("elevenlabs network error")
            } finally {
                pending.decrementAndGet()
            }
        }
    }

    private fun stream(text: String, mine: Int) {
        val body = JsonObject().apply {
            addProperty("text", text)
            addProperty("model_id", model)
        }.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("https://api.elevenlabs.io/v1/text-to-speech/$voiceId/stream?output_format=pcm_24000")
            .header("xi-api-key", apiKey)
            .post(body)
            .build()
        val current = http.newCall(request).also { call = it }
        current.execute().use { response ->
            if (!response.isSuccessful) {
                fail("elevenlabs error ${response.code}")
                return
            }
            val input = response.body?.byteStream() ?: return
            val chunk = ByteArray(4800)
            var filled = 0
            while (mine == generation.get()) {
                val n = input.read(chunk, filled, chunk.size - filled)
                if (n < 0) break
                filled += n
                if (filled == chunk.size) {
                    onPcm(chunk.copyOf())
                    filled = 0
                }
            }
            // 16-bit samples: never hand over half a sample.
            if (mine == generation.get() && filled > 1) onPcm(chunk.copyOf(filled - filled % 2))
        }
    }

    private fun fail(message: String) {
        failed = true
        onError(message)
    }
}
