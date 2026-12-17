package com.famora.app

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray

class AlarmActivity : Activity() {

    private var ringtone: Ringtone? = null
    private var choreId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        choreId = intent.getLongExtra("choreId", -1L)
        val task = intent.getStringExtra("task") ?: "Scheduled chore"
        val member = intent.getStringExtra("member") ?: "Family member"

        startAlarmSound()
        showAlarmScreen(member, task)
    }

    private fun startAlarmSound() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: return

            ringtone = RingtoneManager.getRingtone(this, uri)

            ringtone?.apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = true
                }

                play()
            }
        } catch (_: Exception) {
        }
    }

    private fun showAlarmScreen(member: String, task: String) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 40, 28, 40)
            setBackgroundColor(AndroidColor.rgb(16, 27, 50))
        }

        fun addText(
            value: String,
            size: Float,
            color: Int,
            bold: Boolean = false
        ) {
            root.addView(TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                gravity = Gravity.CENTER
                if (bold) setTypeface(null, Typeface.BOLD)
                setPadding(8, 12, 8, 12)
            })
        }

        addText("FAMORA", 30f, AndroidColor.rgb(226, 189, 112), true)
        addText("TIME FOR YOUR CHORE", 15f, AndroidColor.WHITE, true)
        addText(task, 27f, AndroidColor.WHITE, true)
        addText("Assigned to: $member", 17f, AndroidColor.LTGRAY)

        val dismiss = Button(this).apply {
            text = "DISMISS"
            textSize = 17f
            setOnClickListener { closeAlarm() }
        }

        val done = Button(this).apply {
            text = "MARK AS DONE"
            textSize = 17f
            setOnClickListener {
                markChoreCompleted()
                closeAlarm()
            }
        }

        root.addView(
            dismiss,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                60
            ).apply {
                topMargin = 35
            }
        )

        root.addView(
            done,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                60
            ).apply {
                topMargin = 12
            }
        )

        setContentView(root)
    }

    private fun markChoreCompleted() {
        if (choreId < 0L) return

        val prefs = getSharedPreferences("famora_data", Context.MODE_PRIVATE)

        try {
            val array = JSONArray(prefs.getString("chores", "[]") ?: "[]")

            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)

                if (item.optLong("id") == choreId) {
                    item.put("completed", true)
                    break
                }
            }

            prefs.edit().putString("chores", array.toString()).apply()

            sendBroadcast(
                Intent("com.famora.CHORE_COMPLETED")
                    .setPackage(packageName)
                    .putExtra("choreId", choreId)
            )
        } catch (_: Exception) {
        }
    }

    private fun closeAlarm() {
        ringtone?.stop()
        ringtone = null

        val manager = getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        manager.cancel(choreId.hashCode())

        finish()
    }

    override fun onDestroy() {
        ringtone?.stop()
        ringtone = null
        super.onDestroy()
    }

    override fun onBackPressed() {
        closeAlarm()
    }
}
