package com.ayu.alarm

import android.app.Activity
import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.graphics.Color
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class RingingActivity : Activity() {
    private var ringtone: Ringtone? = null; private var vibrator: Vibrator? = null; private var alarmId = -1
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        alarmId = intent.getIntExtra("alarm_id", -1); val alarm = AlarmStore.load(this).firstOrNull { it.id == alarmId }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(36, 40, 36, 40); setBackgroundColor(Color.rgb(16,17,26)) }
        root.addView(TextView(this).apply { text = "AYU ALARM"; textSize = 15f; setTextColor(Color.rgb(139,124,255)) })
        root.addView(TextView(this).apply { text = alarm?.timeText() ?: "Wake up"; textSize = 52f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(0,24,0,8) })
        root.addView(TextView(this).apply { text = alarm?.label ?: "Time to wake up"; textSize = 18f; setTextColor(Color.LTGRAY); gravity = Gravity.CENTER; setPadding(0,0,0,44) })
        root.addView(Button(this).apply { text = "SNOOZE · 5 MIN"; setOnClickListener { scheduleSnooze(); finish() } }, LinearLayout.LayoutParams(-1,58))
        root.addView(Button(this).apply { text = "DISMISS"; setOnClickListener { finish() } }, LinearLayout.LayoutParams(-1,58))
        setContentView(root)
        try { val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION); ringtone = RingtoneManager.getRingtone(this, uri); ringtone?.play() } catch (_: Exception) { }
        if (alarm?.vibrate != false) { vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator; if (android.os.Build.VERSION.SDK_INT >= 26) vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0,700,500),0)) else @Suppress("DEPRECATION") vibrator?.vibrate(longArrayOf(0,700,500),0) }
    }
    private fun scheduleSnooze() { val i = android.content.Intent(this, AlarmReceiver::class.java).putExtra("alarm_id", alarmId); val pi = android.app.PendingIntent.getBroadcast(this, 900000 + alarmId, i, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE); (getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager).setExact(android.app.AlarmManager.RTC_WAKEUP, System.currentTimeMillis()+300000L, pi) }
    private fun stopSound() { try { ringtone?.stop() } catch (_: Exception) { }; vibrator?.cancel() }
    override fun onDestroy() { stopSound(); super.onDestroy() }
}
