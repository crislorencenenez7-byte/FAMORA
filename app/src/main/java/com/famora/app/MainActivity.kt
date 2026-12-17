package com.famora.app

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

val Navy = Color(0xFF101B32)
val NavyCard = Color(0xFF1A2945)
private val NavyLight = Color(0xFF263957)
val Gold = Color(0xFFE2BD70)
private val GoldDark = Color(0xFFC69A43)
val SoftWhite = Color(0xFFF4F6FA)
val Muted = Color(0xFFB7C3D6)
private val Green = Color(0xFF80D8A5)

data class Chore(
    val id: Long,
    val member: String,
    val task: String,
    val timeMillis: Long,
    val completed: Boolean = false
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FamoraApp(this)
        }
    }
}

@Composable
fun FamoraApp(activity: Activity) {
    val chores = remember {
        mutableStateListOf<Chore>().apply {
            addAll(loadChores(activity))
        }
    }

    DisposableEffect(activity) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val completedId = intent.getLongExtra("choreId", -1L)
                if (completedId < 0L) return

                val index = chores.indexOfFirst { it.id == completedId }
                if (index >= 0 && !chores[index].completed) {
                    val updated = chores[index].copy(completed = true)
                    chores[index] = updated
                    saveChores(activity, chores)
                    cancelChoreAlarm(activity, updated)
                }
            }
        }

        val filter = IntentFilter("com.famora.CHORE_COMPLETED")

        if (Build.VERSION.SDK_INT >= 33) {
            activity.registerReceiver(
                receiver,
                filter,
                Context.RECEIVER_NOT_EXPORTED
            )
        } else {
            @Suppress("DEPRECATION")
            activity.registerReceiver(receiver, filter)
        }

        onDispose {
            try {
                activity.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        message = if (granted) {
            "Notifications enabled!"
        } else {
            "Notifications are disabled. Enable them in Settings."
        }
    }

    LaunchedEffect(Unit) {
        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                activity,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val completed = chores.count { it.completed }
    val pending = chores.size - completed
    val progress = if (chores.isEmpty()) 0f else completed.toFloat() / chores.size

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Gold,
            onPrimary = Navy,
            secondary = GoldDark,
            background = Navy,
            onBackground = SoftWhite,
            surface = NavyCard,
            onSurface = SoftWhite
        )
    ) {
        Scaffold(
            containerColor = Navy,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = Gold,
                    contentColor = Navy,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text("+  Add Chore", fontWeight = FontWeight.Bold)
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = NavyCard,
                    contentColor = Gold
                ) {
                    val tabs = listOf(
                        Triple("⌂", "Home", "Tahanan"),
                        Triple("✓", "Chores", "Gawain"),
                        Triple("♙", "Family", "Pamilya")
                    )

                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = {
                                Text(tab.first, fontSize = 21.sp)
                            },
                            label = {
                                Text(
                                    "${tab.second} / ${tab.third}",
                                    fontSize = 10.sp
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Gold,
                                selectedTextColor = Gold,
                                indicatorColor = NavyLight,
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp),
                contentPadding = PaddingValues(top = 22.dp, bottom = 100.dp)
            ) {
                item {
                    Header()
                }

                item {
                    FAMORAUpdateCard(activity)
                }

                if (message.isNotBlank()) {
                    item {
                        Text(
                            message,
                            color = Gold,
                            fontSize = 12.sp
                        )
                    }
                }

                when (selectedTab) {
                    0 -> {
                        item {
                            WelcomeCard()
                        }

                        item {
                            Text(
                                "FAMILY OVERVIEW / BUOD NG PAMILYA",
                                color = Gold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatCard(
                                    "TOTAL CHORES",
                                    "Mga gawain",
                                    chores.size.toString(),
                                    Modifier.weight(1f)
                                )
                                StatCard(
                                    "COMPLETED",
                                    "Tapos na",
                                    completed.toString(),
                                    Modifier.weight(1f)
                                )
                                StatCard(
                                    "PENDING",
                                    "Nakahabol",
                                    pending.toString(),
                                    Modifier.weight(1f)
                                )
                            }
                        }

                        item {
                            ProgressCard(progress, completed, chores.size)
                        }

                        item {
                            SectionHeading(
                                "UPCOMING CHORES",
                                "Mga susunod na gawain"
                            )
                        }

                        if (chores.isEmpty()) {
                            item {
                                EmptyState(
                                    "No chores yet",
                                    "Wala pang gawain. Tap Add Chore to get started."
                                )
                            }
                        } else {
                            items(
                                chores.sortedBy { it.timeMillis }.take(5),
                                key = { it.id }
                            ) { chore ->
                                ChoreCard(
                                    chore = chore,
                                    onComplete = {
                                        val updated = chore.copy(
                                            completed = !chore.completed
                                        )
                                        val index = chores.indexOfFirst {
                                            it.id == chore.id
                                        }
                                        if (index >= 0) chores[index] = updated
                                        saveChores(activity, chores)
                                        if (updated.completed) {
                                            cancelChoreAlarm(activity, updated)
                                        } else {
                                            scheduleChore(activity, updated)
                                        }
                                    },
                                    onDelete = {
                                        cancelChoreAlarm(activity, chore)
                                        chores.removeAll { it.id == chore.id }
                                        saveChores(activity, chores)
                                    }
                                )
                            }
                        }
                    }

                    1 -> {
                        item {
                            SectionHeading(
                                "ALL HOUSEHOLD CHORES",
                                "Lahat ng gawain sa bahay"
                            )
                        }

                        item {
                            Text(
                                "${chores.size} tasks • $completed completed • $pending pending",
                                color = Muted,
                                fontSize = 12.sp
                            )
                        }

                        if (chores.isEmpty()) {
                            item {
                                EmptyState(
                                    "Your task list is empty",
                                    "Tap Add Chore to assign your first task."
                                )
                            }
                        } else {
                            items(
                                chores.sortedBy { it.timeMillis },
                                key = { it.id }
                            ) { chore ->
                                ChoreCard(
                                    chore = chore,
                                    onComplete = {
                                        val updated = chore.copy(
                                            completed = !chore.completed
                                        )
                                        val index = chores.indexOfFirst {
                                            it.id == chore.id
                                        }
                                        if (index >= 0) chores[index] = updated
                                        saveChores(activity, chores)
                                        if (updated.completed) {
                                            cancelChoreAlarm(activity, updated)
                                        } else {
                                            scheduleChore(activity, updated)
                                        }
                                    },
                                    onDelete = {
                                        cancelChoreAlarm(activity, chore)
                                        chores.removeAll { it.id == chore.id }
                                        saveChores(activity, chores)
                                    }
                                )
                            }
                        }
                    }

                    2 -> {
                        item {
                            SectionHeading(
                                "FAMILY MEMBERS",
                                "Mga miyembro ng pamilya"
                            )
                        }

                        val members = chores
                            .map { it.member }
                            .distinctBy { it.lowercase(Locale.ROOT) }
                            .sorted()

                        if (members.isEmpty()) {
                            item {
                                EmptyState(
                                    "Welcome to your family space",
                                    "Add a chore with a family member's name to see them here."
                                )
                            }
                        } else {
                            items(members) { name ->
                                val memberChores = chores.filter {
                                    it.member.equals(name, ignoreCase = true)
                                }
                                val memberDone = memberChores.count {
                                    it.completed
                                }

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = NavyCard
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .background(Gold.copy(alpha = 0.15f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                name.take(1).uppercase(),
                                                color = Gold,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Spacer(Modifier.width(12.dp))

                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                name,
                                                color = SoftWhite,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "${memberChores.size} chores • $memberDone completed",
                                                color = Muted,
                                                fontSize = 12.sp
                                            )
                                        }

                                        Text(
                                            "$memberDone/${memberChores.size}",
                                            color = Gold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        "FAMORA 1.1 • YOUR FAMILY, IN HARMONY.",
                        color = Muted,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddChoreDialog(
            activity = activity,
            onDismiss = { showAddDialog = false },
            onSave = { member, task, startMillis ->
                val chore = Chore(
                    id = System.currentTimeMillis(),
                    member = member,
                    task = task,
                    timeMillis = startMillis
                )

                chores.add(chore)
                saveChores(activity, chores)
                scheduleChore(activity, chore)
                message = "Chore saved! Gawain ay naidagdag na."
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun Header() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.famora_logo),
                contentDescription = "FAMORA official logo",
                modifier = Modifier.size(58.dp),
                contentScale = ContentScale.Fit
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "FAMORA",
                    color = Gold,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )
                Text(
                    "FAMILY MANAGEMENT",
                    color = Muted,
                    fontSize = 8.sp,
                    letterSpacing = 1.5.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .background(NavyLight, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("✦", color = Gold, fontSize = 23.sp)
        }
    }
}

@Composable
private fun WelcomeCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "WELCOME HOME",
                color = Gold,
                fontSize = 10.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                "A happier home starts together.",
                color = SoftWhite,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Mas maayos na tahanan, sama-samang pamilya.",
                color = Muted,
                fontSize = 13.sp
            )
            Text(
                SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US)
                    .format(Date()),
                color = Gold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    subtitle: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(value, color = Gold, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(title, color = SoftWhite, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun ProgressCard(
    progress: Float,
    completed: Int,
    total: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard)
    ) {
        Column(
            modifier = Modifier.padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "DAILY FAMILY PROGRESS",
                        color = SoftWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text("Progreso ng pamilya", color = Muted, fontSize = 11.sp)
                }
                Text(
                    "${(progress * 100).toInt()}%",
                    color = Gold,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp),
                color = Gold,
                trackColor = NavyLight
            )

            Text(
                "$completed of $total chores completed • $completed sa $total ang tapos",
                color = Muted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            title,
            color = Gold,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 1.sp
        )
        Text(subtitle, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun ChoreCard(
    chore: Chore,
    onComplete: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = chore.completed,
                    onCheckedChange = { onComplete() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = Gold,
                        uncheckedColor = Muted,
                        checkmarkColor = Navy
                    )
                )

                Column(Modifier.weight(1f)) {
                    Text(
                        chore.task,
                        color = if (chore.completed) Muted else SoftWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        "Assigned to: ${chore.member}",
                        color = Muted,
                        fontSize = 11.sp
                    )
                }

                Text(
                    if (chore.completed) "DONE" else "CHORE",
                    color = if (chore.completed) Green else Gold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Navy.copy(alpha = 0.75f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        "START DATE & TIME",
                        color = Gold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        SimpleDateFormat(
                            "MMM d, h:mm a",
                            Locale.US
                        ).format(Date(chore.timeMillis)),
                        color = SoftWhite,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    ChoreCountdown(chore)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    "Delete / Alisin",
                    color = Color(0xFFFF9B9B),
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { onDelete() }
                )
            }
        }
    }
}

@Composable
private fun ChoreCountdown(chore: Chore) {
    var now by remember {
        mutableLongStateOf(System.currentTimeMillis())
    }

    LaunchedEffect(chore.id, chore.timeMillis, chore.completed) {
        while (!chore.completed && System.currentTimeMillis() < chore.timeMillis) {
            now = System.currentTimeMillis()
            delay(1000)
        }
        now = System.currentTimeMillis()
    }

    val remaining = chore.timeMillis - now

    val label = when {
        chore.completed -> "✓ COMPLETED"
        remaining <= 0 -> "● STARTED — TIME TO DO THIS CHORE"
        else -> {
            val seconds = remaining / 1000
            val days = seconds / 86400
            val hours = (seconds % 86400) / 3600
            val minutes = (seconds % 3600) / 60
            val secs = seconds % 60
            val countdown = if (days > 0) {
                "${days}d ${hours}h ${minutes}m"
            } else {
                String.format(
                    Locale.US,
                    "%02dh %02dm %02ds",
                    hours,
                    minutes,
                    secs
                )
            }
            "⏳ STARTS IN  $countdown"
        }
    }

    Text(
        label,
        color = when {
            chore.completed -> Green
            remaining <= 0 -> Gold
            else -> Muted
        },
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun EmptyState(title: String, description: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = NavyCard)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("✦", color = Gold, fontSize = 30.sp)
            Text(title, color = SoftWhite, fontWeight = FontWeight.Bold)
            Text(
                description,
                color = Muted,
                fontSize = 12.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun AddChoreDialog(
    activity: Activity,
    onDismiss: () -> Unit,
    onSave: (String, String, Long) -> Unit
) {
    var member by remember { mutableStateOf("") }
    var task by remember { mutableStateOf("") }

    val initialStart = remember {
        Calendar.getInstance().apply {
            add(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    var startMillis by remember { mutableLongStateOf(initialStart) }
    var error by remember { mutableStateOf("") }

    val startLabel = remember(startMillis) {
        SimpleDateFormat("MMM d, h:mm a", Locale.US)
            .format(Date(startMillis))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavyCard,
        shape = RoundedCornerShape(26.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    "✦  CREATE A CHORE",
                    color = Gold,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp
                )
                Text(
                    "Assign a task and set when it begins.",
                    color = Muted,
                    fontSize = 12.sp
                )
                Text(
                    "Magtalaga ng gawain at pumili ng simula.",
                    color = Muted,
                    fontSize = 11.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                OutlinedTextField(
                    value = member,
                    onValueChange = { member = it },
                    label = { Text("Family member / Pangalan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = task,
                    onValueChange = { task = it },
                    label = { Text("Chore name / Gawain") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(17.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Navy
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Text(
                            "START DATE & TIME",
                            color = Gold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Text(
                            startLabel,
                            color = SoftWhite,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "The chore and reminder begin at this exact time.",
                            color = Muted,
                            fontSize = 11.sp
                        )
                        OutlinedButton(
                            onClick = {
                                val selected = Calendar.getInstance().apply {
                                    timeInMillis = startMillis
                                }
                                DatePickerDialog(
                                    activity,
                                    { _, year, month, day ->
                                        val chosenDate = Calendar.getInstance().apply {
                                            timeInMillis = startMillis
                                            set(Calendar.YEAR, year)
                                            set(Calendar.MONTH, month)
                                            set(Calendar.DAY_OF_MONTH, day)
                                        }

                                        TimePickerDialog(
                                            activity,
                                            { _, hour, minute ->
                                                chosenDate.set(Calendar.HOUR_OF_DAY, hour)
                                                chosenDate.set(Calendar.MINUTE, minute)
                                                chosenDate.set(Calendar.SECOND, 0)
                                                chosenDate.set(Calendar.MILLISECOND, 0)
                                                startMillis = chosenDate.timeInMillis
                                                error = ""
                                            },
                                            chosenDate.get(Calendar.HOUR_OF_DAY),
                                            chosenDate.get(Calendar.MINUTE),
                                            false
                                        ).show()
                                    },
                                    selected.get(Calendar.YEAR),
                                    selected.get(Calendar.MONTH),
                                    selected.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("CHOOSE DATE & TIME")
                        }
                    }
                }

                if (error.isNotBlank()) {
                    Text(
                        error,
                        color = Color(0xFFFF9B9B),
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        member.isBlank() || task.isBlank() ->
                            error = "Please enter the member and chore name."

                        startMillis <= System.currentTimeMillis() ->
                            error = "Choose a future start date and time."

                        else ->
                            onSave(member.trim(), task.trim(), startMillis)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold,
                    contentColor = Navy
                ),
                shape = RoundedCornerShape(13.dp)
            ) {
                Text("SAVE CHORE", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = Muted)
            }
        }
    )
}

private fun saveChores(context: Context, chores: List<Chore>) {
    val array = JSONArray()

    chores.forEach { chore ->
        array.put(
            JSONObject()
                .put("id", chore.id)
                .put("member", chore.member)
                .put("task", chore.task)
                .put("timeMillis", chore.timeMillis)
                .put("completed", chore.completed)
        )
    }

    context.getSharedPreferences("famora_data", Context.MODE_PRIVATE)
        .edit()
        .putString("chores", array.toString())
        .apply()
}

private fun loadChores(context: Context): List<Chore> {
    return try {
        val raw = context.getSharedPreferences(
            "famora_data",
            Context.MODE_PRIVATE
        ).getString("chores", "[]") ?: "[]"

        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                add(
                    Chore(
                        id = item.getLong("id"),
                        member = item.getString("member"),
                        task = item.getString("task"),
                        timeMillis = item.getLong("timeMillis"),
                        completed = item.optBoolean("completed", false)
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun scheduleChore(context: Context, chore: Chore) {
    if (chore.completed) return

    val intent = Intent(context, AlarmReceiver::class.java).apply {
        action = "com.famora.CHORE.${chore.id}"
        putExtra("choreId", chore.id)
        putExtra("task", chore.task)
        putExtra("member", chore.member)
    }

    val pendingIntent = PendingIntent.getBroadcast(
        context,
        chore.id.hashCode(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val alarmManager = context.getSystemService(
        Context.ALARM_SERVICE
    ) as AlarmManager

    if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !alarmManager.canScheduleExactAlarms()
    ) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            chore.timeMillis,
            pendingIntent
        )
    } else {
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            chore.timeMillis,
            pendingIntent
        )
    }
}

private fun cancelChoreAlarm(context: Context, chore: Chore) {
    val intent = Intent(context, AlarmReceiver::class.java).apply {
        action = "com.famora.CHORE.${chore.id}"
    }

    val pendingIntent = PendingIntent.getBroadcast(
        context,
        chore.id.hashCode(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val alarmManager = context.getSystemService(
        Context.ALARM_SERVICE
    ) as AlarmManager

    alarmManager.cancel(pendingIntent)
    pendingIntent.cancel()
}
