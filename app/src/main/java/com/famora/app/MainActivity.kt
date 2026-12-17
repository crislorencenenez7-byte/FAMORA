package com.famora.app

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Calendar

data class Chore(
    val member: String,
    val task: String,
    val time: String
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                100
            )
        }

        setContent {
            FamoraApp(this)
        }
    }
}

@Composable
fun FamoraApp(activity: Activity) {

    var member by remember { mutableStateOf("") }
    var task by remember { mutableStateOf("") }
    var selectedTime by remember { mutableStateOf("Not set") }
    var hour by remember { mutableIntStateOf(18) }
    var minute by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }

    val chores = remember { mutableStateListOf<Chore>() }

    val navy = Color(0xFF101B32)
    val blue = Color(0xFF3979F6)

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = blue,
            background = navy,
            surface = Color(0xFF1A2945)
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = navy
        ) {
            LazyColumn(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        "FAMORA",
                        fontSize = 32.sp,
                        color = Color.White
                    )
                    Text(
                        "YOUR FAMILY. YOUR TASKS. ON TIME.",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                }

                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF1A2945)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "CREATE HOUSEHOLD CHORE",
                                color = Color.White
                            )

                            OutlinedTextField(
                                value = member,
                                onValueChange = { member = it },
                                label = { Text("Family member name") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = task,
                                onValueChange = { task = it },
                                label = { Text("Task") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            OutlinedButton(
                                onClick = {
                                    TimePickerDialog(
                                        activity,
                                        { _, h, m ->
                                            hour = h
                                            minute = m
                                            selectedTime = String.format(
                                                "%02d:%02d", h, m
                                            )
                                        },
                                        hour,
                                        minute,
                                        false
                                    ).show()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Choose time: $selectedTime")
                            }

                            Button(
                                onClick = {
                                    if (member.isBlank() ||
                                        task.isBlank() ||
                                        selectedTime == "Not set"
                                    ) {
                                        message = "Complete all fields first."
                                    } else {
                                        scheduleChore(
                                            activity,
                                            member.trim(),
                                            task.trim(),
                                            hour,
                                            minute
                                        )

                                        chores.add(
                                            Chore(
                                                member.trim(),
                                                task.trim(),
                                                selectedTime
                                            )
                                        )

                                        message = "Reminder scheduled!"
                                        member = ""
                                        task = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("SCHEDULE REMINDER")
                            }

                            Text(
                                message,
                                color = Color(0xFF80D8A5)
                            )
                        }
                    }
                }

                item {
                    Text(
                        "FAMILY TASK SCHEDULE",
                        color = Color.White,
                        fontSize = 18.sp
                    )
                }

                if (chores.isEmpty()) {
                    item {
                        Text(
                            "No chores scheduled yet.",
                            color = Color.LightGray
                        )
                    }
                }

                items(chores) { chore ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF1A2945)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                chore.member,
                                color = Color.White,
                                fontSize = 18.sp
                            )
                            Text(chore.task, color = Color.LightGray)
                            Text(
                                chore.time,
                                color = Color(0xFF80B0FF)
                            )
                        }
                    }
                }

                item {
                    Text(
                        "FAMORA v1.0.0",
                        color = Color.Gray,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

fun scheduleChore(
    context: Context,
    member: String,
    task: String,
    hour: Int,
    minute: Int
) {
    val calendar = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)

        if (timeInMillis <= System.currentTimeMillis()) {
            add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    val intent = Intent(context, AlarmReceiver::class.java).apply {
        putExtra("task", "$member, oras na para sa $task!")
    }

    val requestCode = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()

    val pendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or
            PendingIntent.FLAG_IMMUTABLE
    )

    val alarmManager = context.getSystemService(
        Context.ALARM_SERVICE
    ) as AlarmManager

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !alarmManager.canScheduleExactAlarms()
    ) {
        context.startActivity(
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
        )
    }

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        alarmManager.canScheduleExactAlarms()
    ) {
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            pendingIntent
        )
    } else {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            pendingIntent
        )
    }
}
