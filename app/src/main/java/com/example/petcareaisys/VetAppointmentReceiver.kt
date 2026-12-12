
package com.example.petcareaisys

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class VetAppointmentReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val petName = intent.getStringExtra("petName") ?: "Your pet"
        val clinicName = intent.getStringExtra("clinicName") ?: "the clinic"
        val appointmentId = intent.getStringExtra("appointmentId") ?: "0"

        val channelId = "vet_appointment_reminders"
        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Vet Appointment Reminders",
                NotificationManager.IMPORTANCE_HIGH
            )
            channel.description = "Reminders for upcoming veterinary appointments"
            manager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(context, DashboardActivity::class.java)

        val pendingIntent = PendingIntent.getActivity(
            context,
            appointmentId.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Vet Appointment Reminder")
            .setContentText("$petName has an appointment at $clinicName.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$petName has an upcoming appointment at $clinicName. Please be ready for the visit.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(appointmentId.hashCode(), notification)
    }
}
