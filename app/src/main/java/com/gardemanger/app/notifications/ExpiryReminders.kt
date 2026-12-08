package com.gardemanger.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.gardemanger.app.MainActivity
import com.gardemanger.app.R
import com.gardemanger.app.data.FridgeDatabase
import com.gardemanger.app.isExpiringSoon
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.TimeUnit

internal fun usesFrenchLocale(): Boolean = Locale.getDefault().language == "fr"

/** Pure notification copy so it stays testable. Returns title and body. */
internal fun reminderText(count: Int, french: Boolean): Pair<String, String> {
    val itemWord = if (french) {
        if (count == 1) "1 aliment" else "$count aliments"
    } else {
        if (count == 1) "1 item" else "$count items"
    }
    return if (french) {
        val verb = if (count == 1) "approche de sa" else "approchent de leur"
        "À utiliser bientôt" to "$itemWord dans votre cuisine $verb date limite. Une idée de recette vous attend."
    } else {
        val verb = if (count == 1) "is reaching its" else "are reaching their"
        "Use it soon" to "$itemWord in your kitchen $verb date. A recipe idea is waiting."
    }
}

internal object ExpiryReminders {
    const val CHANNEL_ID = "fridge_expiry"
    const val WORK_NAME = "fridge-expiry-reminder"
    private const val NOTIFICATION_ID = 4711

    fun schedule(context: Context) {
        ensureChannel(context)
        val request = PeriodicWorkRequestBuilder<ExpiryReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(2, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val french = usesFrenchLocale()
        val channel = NotificationChannel(
            CHANNEL_ID,
            if (french) "Dates limites" else "Expiry reminders",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = if (french) {
                "Rappel quand des aliments approchent leur date limite"
            } else {
                "A nudge when food is reaching its date"
            }
        }
        manager.createNotificationChannel(channel)
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    @Suppress("MissingPermission")
    internal fun post(context: Context, count: Int) {
        if (!canPostNotifications(context)) return
        val french = usesFrenchLocale()
        val (title, body) = reminderText(count, french)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_fridge)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}

internal class ExpiryReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            if (!ExpiryReminders.canPostNotifications(applicationContext)) return Result.success()
            val items = FridgeDatabase.getInstance(applicationContext).foodItemDao().getAllNow()
            val due = items.filter { isExpiringSoon(it, LocalDate.now()) }
            if (due.isNotEmpty()) ExpiryReminders.post(applicationContext, due.size)
            Result.success()
        } catch (failure: Exception) {
            Result.retry()
        }
    }
}
