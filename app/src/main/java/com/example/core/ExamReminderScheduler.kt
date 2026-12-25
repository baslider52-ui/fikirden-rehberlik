package com.example.core

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.model.ScheduledExam
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

class ExamReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Yaklaşan Deneme Hatırlatması" }
        val body = intent.getStringExtra(EXTRA_BODY).orEmpty()
        val idSeed = intent.getStringExtra(EXTRA_ID).orEmpty().ifBlank { title }
        if (body.isNotBlank()) {
            AppNotificationHelper.showNotification(
                context = context,
                idSeed = idSeed,
                title = title,
                body = body
            )
        }
    }

    companion object {
        const val EXTRA_ID = "extra_exam_reminder_id"
        const val EXTRA_TITLE = "extra_exam_reminder_title"
        const val EXTRA_BODY = "extra_exam_reminder_body"
    }
}

object ExamReminderScheduler {
    private val dateTimeFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("tr-TR"))

    fun parseExamTimeMillis(examDate: String, examTime: String): Long? {
        val normalizedTime = examTime.trim().ifBlank { "10:00" }
        return runCatching {
            dateTimeFormat.parse("${examDate.trim()} $normalizedTime")?.time
        }.getOrNull()
    }

    fun daysUntilExam(examDate: String, examTime: String = "10:00"): Long? {
        val examMillis = parseExamTimeMillis(examDate, examTime) ?: return null
        val diff = examMillis - System.currentTimeMillis()
        if (diff < -TimeUnit.HOURS.toMillis(6)) return null
        return if (diff <= 0L) 0L else (diff + TimeUnit.DAYS.toMillis(1) - 1) / TimeUnit.DAYS.toMillis(1)
    }

    /**
     * Schedules battery-friendly local reminders (1 day before & 2 hours before)
     * without requiring SCHEDULE_EXACT_ALARM permission.
     */
    fun syncReminders(context: Context, exams: List<ScheduledExam>) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        exams.forEach { exam ->
            val examMillis = parseExamTimeMillis(exam.examDate, exam.examTime) ?: return@forEach
            if (examMillis <= now) return@forEach

            val oneDayBefore = examMillis - TimeUnit.DAYS.toMillis(1)
            if (oneDayBefore > now) {
                scheduleOne(
                    context = context,
                    alarmManager = alarmManager,
                    triggerAtMillis = oneDayBefore,
                    idSeed = "${exam.id}_24h",
                    title = "Yarın Deneme Var: ${exam.examType}",
                    body = "${exam.publisher} ${exam.bookletName} denemesi yarın saat ${exam.examTime}'de."
                )
            }

            val twoHoursBefore = examMillis - TimeUnit.HOURS.toMillis(2)
            if (twoHoursBefore > now) {
                scheduleOne(
                    context = context,
                    alarmManager = alarmManager,
                    triggerAtMillis = twoHoursBefore,
                    idSeed = "${exam.id}_2h",
                    title = "Denemeye 2 Saat Kaldı",
                    body = "${exam.publisher} ${exam.bookletName} (${exam.examType}) saat ${exam.examTime}'de başlıyor."
                )
            }
        }
    }

    private fun scheduleOne(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        idSeed: String,
        title: String,
        body: String
    ) {
        val intent = Intent(context, ExamReminderReceiver::class.java).apply {
            putExtra(ExamReminderReceiver.EXTRA_ID, idSeed)
            putExtra(ExamReminderReceiver.EXTRA_TITLE, title)
            putExtra(ExamReminderReceiver.EXTRA_BODY, body)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            idSeed.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }
}
