package com.jarvis.assistant.ui.home

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.jarvis.assistant.R
import java.util.concurrent.TimeUnit

fun notifyDone(context: Context, ok: Boolean) {
    val manager = context.getSystemService(NotificationManager::class.java)
    if (android.os.Build.VERSION.SDK_INT >= 26) {
        manager.createNotificationChannel(NotificationChannel("agents", "YouTube agents", NotificationManager.IMPORTANCE_DEFAULT))
    }
    manager.notify(
        71,
        NotificationCompat.Builder(context, "agents").setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Jarvis")
            .setContentText(if (ok) "Plan ready. Open SKILLS to approve." else "Agents failed. Open SKILLS to see why.")
            .build()
    )
}

class DailyAgentsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        runAgentsSaved(applicationContext, "Daily check: analyze the channel and suggest the next video")
        awaitAgents()
        return Result.success()
    }
}

fun setDaily(context: Context, on: Boolean) {
    val work = WorkManager.getInstance(context)
    if (on) {
        val request = PeriodicWorkRequestBuilder<DailyAgentsWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        work.enqueueUniquePeriodicWork("daily_agents", ExistingPeriodicWorkPolicy.KEEP, request)
    } else work.cancelUniqueWork("daily_agents")
}

fun saveThumbnail(context: Context, uri: Uri, title: String): Boolean = try {
    val source = context.contentResolver.openInputStream(uri)!!.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 })!!
    }
    val out = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val scale = maxOf(1280f / source.width, 720f / source.height)
    val w = source.width * scale
    val h = source.height * scale
    canvas.drawBitmap(source, null, RectF((1280 - w) / 2, (720 - h) / 2, (1280 + w) / 2, (720 + h) / 2), Paint(Paint.FILTER_BITMAP_FLAG))
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 100f
        typeface = Typeface.DEFAULT_BOLD
    }
    val lines = mutableListOf("")
    title.split(" ").forEach {
        val next = (lines.last() + " " + it).trim()
        if (paint.measureText(next) > 1180 && lines.last().isNotEmpty()) lines.add(it) else lines[lines.lastIndex] = next
    }
    lines.take(3).forEachIndexed { i, line ->
        val y = 670f - (minOf(lines.size, 3) - 1 - i) * 115
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 14f
        paint.color = Color.BLACK
        canvas.drawText(line, 50f, y, paint)
        paint.style = Paint.Style.FILL
        paint.color = Color.YELLOW
        canvas.drawText(line, 50f, y, paint)
    }
    MediaStore.Images.Media.insertImage(context.contentResolver, out, "jarvis_thumbnail", null) != null
} catch (e: Exception) {
    false
}
