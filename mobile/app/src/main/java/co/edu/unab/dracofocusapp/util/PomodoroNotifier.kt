package co.edu.unab.dracofocusapp.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import co.edu.unab.dracofocusapp.MainActivity
import co.edu.unab.dracofocusapp.R
import co.edu.unab.dracofocusapp.data.local.datastore.SettingsDataStore
import kotlinx.coroutines.flow.first

object PomodoroNotifier {
    private const val CHANNEL_ID_SOUND = "pomodoro_channel_sound"
    private const val CHANNEL_ID_SILENT = "pomodoro_channel_silent"
    private const val CHANNEL_ID_ONGOING = "pomodoro_channel_ongoing"
    private const val NOTIFICATION_ID = 1001
    private const val ONGOING_NOTIFICATION_ID = 1002

    private fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (manager.getNotificationChannel(CHANNEL_ID_SOUND) == null) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(CHANNEL_ID_SOUND, "Dracomodoro", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Avisos de cambio de fase del Dracomodoro, con sonido"
                setSound(soundUri, audioAttributes)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }

        if (manager.getNotificationChannel(CHANNEL_ID_SILENT) == null) {
            val channel = NotificationChannel(CHANNEL_ID_SILENT, "Dracomodoro (silencioso)", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Avisos de cambio de fase del Dracomodoro, sin sonido"
                setSound(null, null)
                enableVibration(false)
            }
            manager.createNotificationChannel(channel)
        }

        if (manager.getNotificationChannel(CHANNEL_ID_ONGOING) == null) {
            val channel = NotificationChannel(CHANNEL_ID_ONGOING, "Temporizador activo", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Muestra el tiempo restante mientras el Dracomodoro está en curso"
                setSound(null, null)
                enableVibration(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun showOngoingTimer(context: Context, timeDisplay: String, isWorkMode: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val modeTitle = if (isWorkMode) "Enfoque activo" else "Descanso activo"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_ONGOING)
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle("DracoFocus · $modeTitle")
            .setContentText("$timeDisplay restantes")
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(ONGOING_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
        }
    }

    fun clearOngoingTimer(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancel(ONGOING_NOTIFICATION_ID)
        } catch (_: Exception) {
        }
    }

    /**
     * Siempre muestra la notificación de cambio de fase. La preferencia del
     * usuario solo decide si suena/vibra o no (canal con sonido vs. silencioso).
     */
    suspend fun notifyPhaseFinished(context: Context, title: String, message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val soundEnabled = SettingsDataStore(context).notificationSoundEnabled.first()
        ensureChannels(context)
        val channelId = if (soundEnabled) CHANNEL_ID_SOUND else CHANNEL_ID_SILENT

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(if (soundEnabled) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // Permiso revocado justo antes de notificar; ignoramos silenciosamente.
        }
    }
}
