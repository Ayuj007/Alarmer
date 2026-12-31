package com.ayu.alarm

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class AlarmItem(val id: Int, var hour: Int, var minute: Int, var label: String, var enabled: Boolean = true, var repeatDays: Set<Int> = emptySet(), var vibrate: Boolean = true) {
    fun timeText(): String = String.format("%02d:%02d", hour, minute)
}

object AlarmStore {
    private const val PREFS = "ayu_alarm_store"
    private const val KEY = "alarms"
    fun load(context: Context): MutableList<AlarmItem> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val out = mutableListOf<AlarmItem>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i); val days = mutableSetOf<Int>(); val a = o.optJSONArray("days") ?: JSONArray()
                for (j in 0 until a.length()) days.add(a.optInt(j))
                out.add(AlarmItem(o.getInt("id"), o.getInt("hour"), o.getInt("minute"), o.optString("label", "Alarm"), o.optBoolean("enabled", true), days, o.optBoolean("vibrate", true)))
            }
        } catch (_: Exception) { }
        return out
    }
    fun save(context: Context, alarms: List<AlarmItem>) {
        val array = JSONArray()
        alarms.forEach { alarm -> val days = JSONArray(); alarm.repeatDays.sorted().forEach { days.put(it) }; array.put(JSONObject().put("id", alarm.id).put("hour", alarm.hour).put("minute", alarm.minute).put("label", alarm.label).put("enabled", alarm.enabled).put("days", days).put("vibrate", alarm.vibrate)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }
}
