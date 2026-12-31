package com.ayu.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Calendar

class MainActivity : AppCompatActivity() {
    private lateinit var list: LinearLayout
    private lateinit var empty: TextView
    private val alarms = mutableListOf<AlarmItem>()
    private val bg = Color.rgb(16, 17, 26)
    private val panel = Color.rgb(30, 31, 45)
    private val accent = Color.rgb(139, 124, 255)
    private val muted = Color.rgb(158, 160, 180)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestRuntimePermissions()
        alarms.addAll(AlarmStore.load(this))
        buildUi()
        rescheduleSavedAlarms()
    }

    private fun requestRuntimePermissions() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(ALARM_SERVICE) as AlarmManager
            if (!manager.canScheduleExactAlarms()) {
                try { startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)) } catch (_: Exception) { }
            }
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg); setPadding(dp(22), dp(24), dp(22), dp(18)) }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val titleBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        titleBox.addView(text("GOOD MORNING", 11, muted, true))
        titleBox.addView(text("AYU ALARM", 28, Color.WHITE, true).apply { setPadding(0, dp(4), 0, 0) })
        header.addView(titleBox)
        header.addView(TextView(this).apply { text = "◷"; textSize = 34f; setTextColor(accent) })
        content.addView(header)
        content.addView(text("Your time. Your rhythm.", 14, muted, false).apply { setPadding(0, dp(7), 0, dp(22)) })

        val hero = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(18), dp(20), dp(18)); background = rounded(panel, 22) }
        hero.addView(text("NEXT ALARM", 11, muted, true))
        hero.addView(text(nextAlarmText(), 32, Color.WHITE, true).apply { setPadding(0, dp(9), 0, dp(3)); tag = "next_time" })
        hero.addView(text(nextAlarmSubtitle(), 13, muted, false).apply { tag = "next_sub" })
        content.addView(hero)
        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(26), 0, dp(14))
            addView(text("YOUR ALARMS", 16, Color.WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
            addView(text("${alarms.size} saved", 12, muted, false).apply { tag = "count" })
        })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        empty = text("No alarms yet.\nTap + to create your first alarm.", 14, muted, false).apply { gravity = Gravity.CENTER; setPadding(dp(14), dp(38), dp(14), dp(38)); background = rounded(panel, 18) }
        content.addView(list); content.addView(empty)
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val add = Button(this).apply {
            text = "+   ADD ALARM"; textSize = 15f; isAllCaps = false; setTextColor(Color.WHITE); background = rounded(accent, 18)
            setOnClickListener { showAlarmEditor(null) }
        }
        root.addView(add, LinearLayout.LayoutParams(-1, dp(56)))
        setContentView(root)
        renderAlarms()
    }

    private fun showAlarmEditor(existing: AlarmItem?) {
        val now = Calendar.getInstance()
        val initialHour = existing?.hour ?: now.get(Calendar.HOUR_OF_DAY)
        val initialMinute = existing?.minute ?: ((now.get(Calendar.MINUTE) + 1) % 60)
        TimePickerDialog(this, { _, hour, minute ->
            val edit = EditText(this).apply { setText(existing?.label ?: "Alarm"); hint = "Alarm name"; setSingleLine(true); setPadding(dp(12), dp(10), dp(12), dp(10)) }
            val dayLabels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
            val checks = dayLabels.mapIndexed { index, label ->
                CheckBox(this).apply { text = label; setTextColor(Color.WHITE); isChecked = existing?.repeatDays?.contains(index + 1) == true }
            }
            val options = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(4), dp(4), dp(4), 0) }
            options.addView(edit)
            options.addView(TextView(this).apply { text = "Repeat on"; setTextColor(Color.WHITE); textSize = 14f; setTypeface(null, Typeface.BOLD); setPadding(0, dp(14), 0, dp(4)) })
            options.addView(LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; checks.forEach { addView(it, LinearLayout.LayoutParams(0, -2, 1f)) } })
            val vibration = CheckBox(this).apply { text = "Vibrate when ringing"; setTextColor(Color.WHITE); isChecked = existing?.vibrate ?: true }
            options.addView(vibration)
            val dialog = AlertDialog.Builder(this).setTitle(if (existing == null) "New alarm" else "Edit alarm").setView(options).setNegativeButton("Cancel", null).setPositiveButton("Save", null).create()
            dialog.setOnShowListener {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val id = existing?.id ?: (alarms.maxOfOrNull { it.id } ?: 0) + 1
                    val selectedDays = checks.mapIndexedNotNull { index, cb -> if (cb.isChecked) index + 1 else null }.toSet()
                    val item = AlarmItem(id, hour, minute, edit.text.toString().trim().ifBlank { "Alarm" }, true, selectedDays, vibration.isChecked)
                    if (existing == null) alarms.add(item) else { val index = alarms.indexOfFirst { it.id == existing.id }; if (index >= 0) alarms[index] = item }
                    persistAndSchedule(item); dialog.dismiss()
                }
            }
            dialog.show()
        }, initialHour, initialMinute, false).show()
    }

    private fun renderAlarms() {
        if (!::list.isInitialized) return
        list.removeAllViews()
        empty.visibility = if (alarms.isEmpty()) View.VISIBLE else View.GONE
        alarms.sortedWith(compareBy<AlarmItem> { it.hour }.thenBy { it.minute }).forEach { alarm ->
            val card = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(16), dp(14), dp(12), dp(14)); background = rounded(panel, 18) }
            val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
            info.addView(text(alarm.timeText(), 30, if (alarm.enabled) Color.WHITE else muted, true))
            info.addView(text("${alarm.label}  ·  ${repeatText(alarm)}", 12, muted, false).apply { setPadding(0, dp(3), 0, 0) })
            card.addView(info)
            card.addView(Switch(this).apply { isChecked = alarm.enabled; setOnCheckedChangeListener { _, checked -> alarm.enabled = checked; persistAndSchedule(alarm) } })
            card.setOnClickListener { showAlarmEditor(alarm) }
            card.setOnLongClickListener {
                AlertDialog.Builder(this).setTitle("Delete alarm?").setMessage("${alarm.label} · ${alarm.timeText()}").setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete") { _, _ -> AlarmScheduler.cancel(this, alarm.id); alarms.removeAll { it.id == alarm.id }; AlarmStore.save(this, alarms); renderAlarms(); updateHeader() }.show()
                true
            }
            val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(10); list.addView(card, lp)
        }
        updateHeader()
    }

    private fun persistAndSchedule(alarm: AlarmItem) {
        AlarmStore.save(this, alarms)
        if (alarm.enabled) AlarmScheduler.schedule(this, alarm) else AlarmScheduler.cancel(this, alarm.id)
        renderAlarms()
    }
    private fun rescheduleSavedAlarms() { alarms.filter { it.enabled }.forEach { AlarmScheduler.schedule(this, it) } }
    private fun updateHeader() {
        findTextWithTag(window.decorView, "next_time")?.text = nextAlarmText()
        findTextWithTag(window.decorView, "next_sub")?.text = nextAlarmSubtitle()
        findTextWithTag(window.decorView, "count")?.text = "${alarms.size} saved"
    }
    private fun nextAlarmText(): String {
        val next = alarms.filter { it.enabled }.minByOrNull { minutesUntil(it) } ?: return "No alarms set"
        val h = if (next.hour % 12 == 0) 12 else next.hour % 12
        return String.format("%d:%02d %s", h, next.minute, if (next.hour < 12) "AM" else "PM")
    }
    private fun nextAlarmSubtitle(): String {
        val next = alarms.filter { it.enabled }.minByOrNull { minutesUntil(it) } ?: return "Create an alarm to get started"
        val m = minutesUntil(next)
        return "${next.label}  ·  ${if (m < 60) "in $m min" else "in ${m / 60} hr ${m % 60} min"}"
    }
    private fun minutesUntil(a: AlarmItem): Int {
        val now = Calendar.getInstance(); val c = now.clone() as Calendar
        c.set(Calendar.HOUR_OF_DAY, a.hour); c.set(Calendar.MINUTE, a.minute); c.set(Calendar.SECOND, 0)
        if (a.repeatDays.isEmpty()) { if (!c.after(now)) c.add(Calendar.DAY_OF_YEAR, 1) }
        else {
            var found = false
            for (offset in 0..7) {
                val test = now.clone() as Calendar; test.add(Calendar.DAY_OF_YEAR, offset); test.set(Calendar.HOUR_OF_DAY, a.hour); test.set(Calendar.MINUTE, a.minute); test.set(Calendar.SECOND, 0)
                if (test.get(Calendar.DAY_OF_WEEK) in a.repeatDays && test.after(now)) { c.timeInMillis = test.timeInMillis; found = true; break }
            }
            if (!found) c.add(Calendar.DAY_OF_YEAR, 7)
        }
        return ((c.timeInMillis - now.timeInMillis) / 60000L).toInt().coerceAtLeast(0)
    }
    private fun repeatText(a: AlarmItem) = if (a.repeatDays.isEmpty()) "Once" else listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").filterIndexed { i, _ -> i + 1 in a.repeatDays }.joinToString(" ")
    private fun text(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply { text = value; textSize = size.toFloat(); setTextColor(color); if (bold) setTypeface(null, Typeface.BOLD) }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Int) = android.graphics.drawable.GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun findTextWithTag(v: View, tag: String): TextView? {
        if (v is TextView && v.tag == tag) return v
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) findTextWithTag(v.getChildAt(i), tag)?.let { return it }
        return null
    }
}
