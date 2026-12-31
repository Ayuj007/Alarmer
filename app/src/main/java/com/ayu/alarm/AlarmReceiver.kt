package com.ayu.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra("alarm_id", -1); val alarm = AlarmStore.load(context).firstOrNull { it.id == id } ?: return
        if (!alarm.enabled) return
        if (alarm.repeatDays.isEmpty()) { alarm.enabled = false; val all = AlarmStore.load(context).toMutableList(); all.replaceAll { if (it.id == id) alarm else it }; AlarmStore.save(context, all) } else AlarmScheduler.schedule(context, alarm)
        context.startActivity(Intent(context, RingingActivity::class.java).putExtra("alarm_id", id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
    }
}
class BootReceiver : BroadcastReceiver() { override fun onReceive(context: Context, intent: Intent) { AlarmScheduler.scheduleAll(context) } }
