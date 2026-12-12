
package com.example.petcareaisys

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import java.util.Calendar

class FeedingReminderReceiver : BroadcastReceiver() {

    companion object {
        private const val CHANNEL_ID = "feeding_reminders"

        fun scheduleReminder(
            context: Context,
            id: String,
            petName: String,
            mealName: String,
            foodName: String,
            quantity: String,
            hour: Int,
            minute: Int
        ) {
            val intent = Intent(context, FeedingReminderReceiver::class.java).apply {
                action = "FEEDING_REMINDER_$id"
                putExtra("id", id)
                putExtra("petName", petName)
                putExtra("mealName", mealName)
                putExtra("foodName", foodName)
                putExtra("quantity", quantity)
                putExtra("hour", hour)
                putExtra("minute", minute)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                id.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)

                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            val alarmManager =
                context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }

        fun cancelReminder(context: Context, id: String) {
            val intent = Intent(context, FeedingReminderReceiver::class.java).apply {
                action = "FEEDING_REMINDER_$id"
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                id.hashCode(),
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )

            if (pendingIntent != null) {
                val alarmManager =
                    context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        val petName = intent.getStringExtra("petName") ?: "Your pet"
        val mealName = intent.getStringExtra("mealName") ?: "Meal"
        val foodName = intent.getStringExtra("foodName") ?: ""
        val quantity = intent.getStringExtra("quantity") ?: ""
        val hour = intent.getIntExtra("hour", 0)
        val minute = intent.getIntExtra("minute", 0)

        createNotificationChannel(context)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("🐾 Feeding Time!")
            .setContentText("$petName: $mealName is ready.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$petName's $mealName time.\nFood: $foodName\nQuantity: $quantity")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        manager.notify(id.hashCode(), notification)

        // Schedule the same meal for the next day.
        scheduleReminder(
            context,
            id,
            petName,
            mealName,
            foodName,
            quantity,
            hour,
            minute
        )
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pet Feeding Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily reminders for your pet's meals"
            }

            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            manager.createNotificationChannel(channel)
        }
    }
}
