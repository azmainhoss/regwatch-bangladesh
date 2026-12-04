package com.amarcircular.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.amarcircular.app.AmarApp
import com.amarcircular.app.MainActivity
import com.amarcircular.app.R
import com.amarcircular.app.data.Doc
import com.amarcircular.app.ui.shortTitle
import java.util.concurrent.TimeUnit

/**
 * New-circular alerts. Bangladesh Bank publishes a few circulars a day and the server checks bb.org.bd every hour,
 * so the phone asks the server every 30 minutes (Android batches this to save battery) and posts one notification
 * per new circular. No push service or account is needed.
 */
object Alerts {
    const val CHANNEL = "new_circulars"
    private const val WORK = "new-circular-check"
    private const val GROUP = "com.amarcircular.NEW"

    fun createChannel(context: Context) {
        val ch = NotificationChannel(CHANNEL, "New circulars", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "A new Bangladesh Bank circular is published"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    fun schedule(context: Context) {
        val req = PeriodicWorkRequestBuilder<CheckWorker>(30, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, req)
    }

    fun cancel(context: Context) = WorkManager.getInstance(context).cancelUniqueWork(WORK)

    /** Runs a check now. With [test] the newest circular is shown even if it was seen before. [rewind] (debug builds
     *  only) first forgets the newest N circulars, so the ordinary "new circular" path can be tried on a phone. */
    fun checkNow(context: Context, test: Boolean = false, rewind: Int = 0) {
        val req = OneTimeWorkRequestBuilder<CheckWorker>().setInputData(workDataOf("test" to test, "rewind" to rewind)).build()
        WorkManager.getInstance(context).enqueueUniqueWork("$WORK-now", ExistingWorkPolicy.REPLACE, req)
    }

    fun allowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun show(context: Context, docs: List<Doc>) {
        if (!allowed(context) || docs.isEmpty()) return
        val nm = NotificationManagerCompat.from(context)
        docs.take(6).forEach { d ->
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("amarcircular://circular/${d.id}"), context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val pi = PendingIntent.getActivity(context, d.id.hashCode(), intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val n = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(0xFF225E48.toInt())
                .setContentTitle(d.reference_number ?: d.department_code ?: "New circular")
                .setContentText(shortTitle(d.title, d.reference_number))
                .setStyle(NotificationCompat.BigTextStyle().bigText(shortTitle(d.title, d.reference_number)))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setGroup(GROUP)
                .build()
            try { nm.notify(d.id.hashCode(), n) } catch (_: SecurityException) { }
        }
        if (docs.size > 1) {
            val summary = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(0xFF225E48.toInt())
                .setContentTitle("${docs.size} new circulars")
                .setGroup(GROUP).setGroupSummary(true).setAutoCancel(true)
                .build()
            try { nm.notify(GROUP.hashCode(), summary) } catch (_: SecurityException) { }
        }
    }
}

class CheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as AmarApp
        val s = app.prefs.current()
        app.token = s.token
        val test = inputData.getBoolean("test", false)
        if (!s.alerts && !test) return Result.success()
        return try {
            val forYou = s.alertsForYouOnly && s.token != null
            val items = app.api.feed(forYou = forYou, limit = 20).items.filter { it.created_at != null }
            val newest = items.maxOfOrNull { it.created_at!! } ?: return Result.success()
            val rewind = if (com.amarcircular.app.BuildConfig.DEBUG) inputData.getInt("rewind", 0) else 0
            if (rewind > 0) items.map { it.created_at!! }.sortedDescending().getOrNull(rewind)?.let { app.prefs.setLastSeen(it) }
            val last = app.prefs.lastSeen()
            val fresh = when {
                test -> items.sortedByDescending { it.created_at }.take(1)
                last == null -> emptyList() // first run: remember where we are, alert from now on
                else -> items.filter { it.created_at!! > last }.sortedBy { it.created_at }
            }
            if (!test && (last == null || newest > last)) app.prefs.setLastSeen(newest)
            Alerts.show(applicationContext, fresh)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
