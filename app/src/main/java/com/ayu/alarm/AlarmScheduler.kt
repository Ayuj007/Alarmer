package com.ayu.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AlarmScheduler {
    fun schedule(context: Context, alarm: AlarmItem) {
        cancel(context, alarm.id); if (!alarm.enabled) return
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) return
        val next = nextTrigger(alarm); val intent = Intent(context, AlarmReceiver::class.java).putExtra("alarm_id", alarm.id)
        val pi = PendingIntent.getBroadcast(context, alarm.id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) manager.setAlarmClock(AlarmManager.AlarmClockInfo(next, pi), pi) else manager.setExact(AlarmManager.RTC_WAKEUP, next, pi)
    }
    fun cancel(context: Context, id: Int) {
        val pi = PendingIntent.getBroadcast(context, id, Intent(context, AlarmReceiver::class.java), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (pi != null) { (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi); pi.cancel() }
    }
    fun scheduleAll(context: Context) = AlarmStore.load(context).filter { it.enabled }.forEach { schedule(context, it) }
    private fun nextTrigger(alarm: AlarmItem): Long {
        val now = Calendar.getInstance(); val candidate = now.clone() as Calendar
        candidate.set(Calendar.HOUR_OF_DAY, alarm.hour); candidate.set(Calendar.MINUTE, alarm.minute); candidate.set(Calendar.SECOND, 0); candidate.set(Calendar.MILLISECOND, 0)
        if (alarm.repeatDays.isEmpty()) { if (!candidate.after(now)) candidate.add(Calendar.DAY_OF_YEAR, 1) }
        else {
            for (offset in 0..7) { val test = now.clone() as Calendar; test.add(Calendar.DAY_OF_YEAR, offset); test.set(Calendar.HOUR_OF_DAY, alarm.hour); test.set(Calendar.MINUTE, alarm.minute); test.set(Calendar.SECOND, 0); test.set(Calendar.MILLISECOND, 0); if (test.get(Calendar.DAY_OF_WEEK) in alarm.repeatDays && test.after(now)) return test.timeInMillis }
        }
        return candidate.timeInMillis
    }
}
