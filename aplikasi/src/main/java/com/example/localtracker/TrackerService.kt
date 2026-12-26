package com.example.localtracker

import android.app.*
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.*

class TrackerService : Service() {

    private lateinit var usageStats: UsageStatsManager
    private val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    private val db = FirebaseDatabase.getInstance().reference.child("logs")

    override fun onCreate() {
        super.onCreate()
        usageStats = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        startForeground(1, buildNotification())
        Thread { loop() }.start()
    }

    private fun loop() {
        var last = ""
        while (true) {
            val now = System.currentTimeMillis()
            val stats = usageStats.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY, now - 10_000, now
            )
            val top = stats.maxByOrNull { it.lastTimeUsed }
            val pkg = top?.packageName ?: ""
            if (pkg.isNotEmpty() && pkg != last) {
                last = pkg
                db.push().setValue(mapOf(
                    "package" to pkg,
                    "time" to fmt.format(Date()),
                    "device" to Build.MODEL
                ))
            }
            Thread.sleep(3000)
        }
    }

    private fun buildNotification(): Notification {
        val channelId = "tracker"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                channelId, "Tracker", NotificationManager.IMPORTANCE_MIN
            ).apply {
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(ch)
        }
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("LocalTracker aktif")
            .setContentText("Mengirim log ke Firebase")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
