package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppThemeMode
import com.example.data.model.DailyGoalProgress
import com.example.data.model.ReaderViewMode
import com.example.data.model.ReadingLogItem
import com.example.data.model.ReadingStreakSummary
import com.example.data.model.UiState
import com.example.data.repository.BookshelfRepository
import com.example.data.sync.ReadingSyncUiState
import com.example.data.sync.SyncHealth
import com.example.notifications.ReadingReminderScheduler
import com.example.ui.theme.glassBorderBrush
import com.example.ui.theme.glassCardBrush
import com.example.ui.theme.glassPillSurfaceColor
import com.example.ui.theme.isAppDarkTheme
import com.example.ui.viewmodel.BookshelfViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private enum class WeeklyMetricMode(val label: String) {
    MINUTES("Minutes"),
    PAGES("Pages")
}

@Composable
fun DashboardScreen(
    viewModel: BookshelfViewModel,
    onShowMessage: (String) -> Unit,
    onOpenLanguagePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val booksUiState by viewModel.booksState.collectAsStateWithLifecycle()
    val logsUiState by viewModel.readingLogsState.collectAsStateWithLifecycle()
    val streakSummary by viewModel.readingStreakState.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val readerViewMode by viewModel.readerViewMode.collectAsStateWithLifecycle()

    val books = (booksUiState as? UiState.Success)?.data ?: emptyList()
    val logs = (logsUiState as? UiState.Success)?.data ?: emptyList()

    val completedCount = books.count { it.completed }
    val todayKey = remember { BookshelfRepository.todayDateKey() }
    val todayLog = logs.firstOrNull { it.dateKey == todayKey }
    val pagesToday = todayLog?.pagesRead?.toInt() ?: 0
    val minutesToday = todayLog?.minutesRead?.toInt() ?: 0
    val dailyGoalMinutes = (profile?.dailyGoalMinutes?.toInt() ?: 30).coerceIn(5, 600)
    val streakDays = streakSummary.currentStreakDays
    val totalPagesRead = profile?.totalPagesRead?.toInt() ?: 0

    var reminderEnabled by remember(profile?.reminderEnabled) {
        mutableStateOf(profile?.reminderEnabled ?: false)
    }
    var reminderHour by remember(profile?.reminderHour) {
        mutableIntStateOf(profile?.reminderHour?.toInt() ?: 20)
    }
    var reminderMinute by remember(profile?.reminderMinute) {
        mutableIntStateOf(profile?.reminderMinute?.toInt() ?: 0)
    }
    var goalMinutesDraft by remember(dailyGoalMinutes) {
        mutableIntStateOf(dailyGoalMinutes)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            reminderEnabled = true
            ReadingReminderScheduler.scheduleDailyReminder(context, reminderHour, reminderMinute)
            viewModel.updatePreferences(
                reminderEnabled = true,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute
            )
            onShowMessage("Daily reading reminder scheduled for ${formatTime(reminderHour, reminderMinute)}")
        } else {
            reminderEnabled = false
            onShowMessage("Notification permission denied. Enable notifications in settings for reminders.")
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 136.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 2x2 Summary Metrics Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Your Reading Journey",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatTile(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            iconTint = MaterialTheme.colorScheme.primary,
                            label = "Total Books",
                            value = "${books.size}",
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            icon = Icons.Filled.CheckCircle,
                            iconTint = MaterialTheme.colorScheme.tertiary,
                            label = "Finished",
                            value = "$completedCount",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatTile(
                            icon = Icons.Filled.AutoStories,
                            iconTint = MaterialTheme.colorScheme.secondary,
                            label = "Pages Read",
                            value = "$totalPagesRead",
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            icon = Icons.Filled.LocalFireDepartment,
                            iconTint = Color(0xFFEAB308),
                            label = "Streak Days",
                            value = "$streakDays d",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Multi-Device Cloud Sync Status Card
            item {
                CloudSyncStatusCard(syncState = syncState)
            }

            // Daily Reading Goal (Minutes per Day) Card
            item {
                val goalProgress = remember(minutesToday, dailyGoalMinutes) {
                    DailyGoalProgress.calculate(minutesToday, dailyGoalMinutes)
                }
                val animatedFraction by animateFloatAsState(
                    targetValue = goalProgress.progressFraction,
                    animationSpec = tween(durationMillis = 500),
                    label = "daily_goal_minutes_ring"
                )
                val primaryColor = MaterialTheme.colorScheme.primary
                val trackColor = MaterialTheme.colorScheme.secondaryContainer
                val goalMetColor = MaterialTheme.colorScheme.tertiary
                val presetMinutes = remember { listOf(15, 30, 45, 60, 90) }

                val isDark = isAppDarkTheme()
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = BorderStroke(1.dp, glassBorderBrush(isDark)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.testTag("daily_reading_goal_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(glassCardBrush(isDark, highlighted = true))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Daily Reading Goal",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Target minutes per day",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (goalProgress.isGoalReached) {
                                    goalMetColor.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                }
                            ) {
                                Text(
                                    text = if (goalProgress.isGoalReached) {
                                        "Goal Reached!"
                                    } else {
                                        "${goalProgress.percentComplete}%"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (goalProgress.isGoalReached) goalMetColor else primaryColor,
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("daily_goal_status_badge")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(102.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 11.dp.toPx()
                                    drawArc(
                                        color = trackColor,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = if (goalProgress.isGoalReached) goalMetColor else primaryColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedFraction,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$minutesToday",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("daily_goal_minutes_today")
                                    )
                                    Text(
                                        text = "/ $dailyGoalMinutes min",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = when {
                                        goalProgress.isGoalReached ->
                                            "Awesome work! You reached today's $dailyGoalMinutes min goal."
                                        minutesToday == 0 ->
                                            "Read or listen for $dailyGoalMinutes minutes today to complete your daily goal."
                                        else ->
                                            "${goalProgress.remainingMinutes} min left to hit your $dailyGoalMinutes min daily target."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Timer,
                                                contentDescription = null,
                                                tint = primaryColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "$minutesToday min today",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoStories,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "$pagesToday pp today",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Preset chips + stepper + slider for target minutes per day
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Daily target",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val next = (goalMinutesDraft - 5).coerceIn(5, 180)
                                                goalMinutesDraft = next
                                                viewModel.updateDailyGoalMinutes(next)
                                            },
                                            enabled = goalMinutesDraft > 5,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("decrease_goal_minutes_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Remove,
                                                contentDescription = "Decrease daily goal by 5 minutes",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "$goalMinutesDraft min / day",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor,
                                        modifier = Modifier.testTag("daily_goal_target_label")
                                    )

                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val next = (goalMinutesDraft + 5).coerceIn(5, 180)
                                                goalMinutesDraft = next
                                                viewModel.updateDailyGoalMinutes(next)
                                            },
                                            enabled = goalMinutesDraft < 180,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("increase_goal_minutes_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = "Increase daily goal by 5 minutes",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presetMinutes.forEach { preset ->
                                    val selected = goalMinutesDraft == preset
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            goalMinutesDraft = preset
                                            viewModel.updateDailyGoalMinutes(preset)
                                        },
                                        label = {
                                            Text(
                                                text = "${preset}m",
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = primaryColor,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.testTag("goal_preset_${preset}m")
                                    )
                                }
                            }

                            Slider(
                                value = goalMinutesDraft.coerceIn(5, 180).toFloat(),
                                onValueChange = { raw ->
                                    goalMinutesDraft = ((raw / 5f).roundToInt() * 5).coerceIn(5, 180)
                                },
                                onValueChangeFinished = {
                                    viewModel.updateDailyGoalMinutes(goalMinutesDraft)
                                },
                                valueRange = 5f..180f,
                                steps = 34,
                                colors = SliderDefaults.colors(
                                    thumbColor = primaryColor,
                                    activeTrackColor = primaryColor,
                                    inactiveTrackColor = MaterialTheme.colorScheme.secondaryContainer
                                ),
                                modifier = Modifier.testTag("daily_goal_minutes_slider")
                            )
                        }
                    }
                }
            }

            // Reading Streak Counter Card (consecutive days hitting daily reading goal)
            item {
                val goalProgress = remember(minutesToday, dailyGoalMinutes) {
                    DailyGoalProgress.calculate(minutesToday, dailyGoalMinutes)
                }
                ReadingStreakCard(
                    streakSummary = streakSummary,
                    dailyGoalMinutes = dailyGoalMinutes,
                    remainingMinutesToday = goalProgress.remainingMinutes
                )
            }

            // 7-Day Activity Bar Chart (Minutes / Pages)
            item {
                WeeklyReadingChartCard(
                    logs = logs,
                    dailyGoalMinutes = dailyGoalMinutes
                )
            }

            // Daily Reading Reminder Card
            item {
                val isDark = isAppDarkTheme()
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = BorderStroke(1.dp, glassBorderBrush(isDark)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(glassCardBrush(isDark))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Column {
                                    Text(
                                        text = "Daily Reading Reminder",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Scheduled at ${formatTime(reminderHour, reminderMinute)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = reminderEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS
                                            ) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            reminderEnabled = true
                                            ReadingReminderScheduler.scheduleDailyReminder(context, reminderHour, reminderMinute)
                                            viewModel.updatePreferences(
                                                reminderEnabled = true,
                                                reminderHour = reminderHour,
                                                reminderMinute = reminderMinute
                                            )
                                            onShowMessage("Daily reminder active for ${formatTime(reminderHour, reminderMinute)}")
                                        }
                                    } else {
                                        reminderEnabled = false
                                        ReadingReminderScheduler.cancelDailyReminder(context)
                                        viewModel.updatePreferences(reminderEnabled = false)
                                        onShowMessage("Daily reminder paused")
                                    }
                                },
                                modifier = Modifier.testTag("daily_reminder_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute ->
                                            reminderHour = hour
                                            reminderMinute = minute
                                            if (reminderEnabled) {
                                                ReadingReminderScheduler.scheduleDailyReminder(context, hour, minute)
                                            }
                                            viewModel.updatePreferences(
                                                reminderHour = hour,
                                                reminderMinute = minute
                                            )
                                            onShowMessage("Reminder time set to ${formatTime(hour, minute)}")
                                        },
                                        reminderHour,
                                        reminderMinute,
                                        false
                                    ).show()
                                },
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Change Time",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        val sent = ReadingReminderScheduler.showReminderNotificationNow(context)
                                        onShowMessage(
                                            if (sent) "Test reminder notification sent"
                                            else "Allow notifications to preview reminder"
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(24.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = "Test Reminder",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Theme & Layout Settings Card (App Theme & PDF Layout; Reader Theme lives in Settings sheet)
            item {
                val activeAppTheme = profile?.parsedAppTheme ?: AppThemeMode.SYSTEM
                val isDark = isAppDarkTheme()
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = BorderStroke(1.dp, glassBorderBrush(isDark)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(glassCardBrush(isDark))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(text = "Appearance & Layout", style = MaterialTheme.typography.titleMedium)

                        Text(
                            text = "App Theme",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = activeAppTheme == mode,
                                    onClick = { viewModel.updatePreferences(appTheme = mode) },
                                    label = {
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = mode.label,
                                                maxLines = 1,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text(
                            text = "PDF Reading Layout",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReaderViewMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = readerViewMode == mode,
                                    onClick = { viewModel.setReaderViewMode(mode) },
                                    label = {
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = mode.label,
                                                maxLines = 1,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val isDark = isAppDarkTheme()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = glassPillSurfaceColor(isDark),
        border = BorderStroke(1.dp, glassBorderBrush(isDark)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(glassCardBrush(isDark))
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WeeklyReadingChartCard(
    logs: List<ReadingLogItem>,
    dailyGoalMinutes: Int
) {
    var metricMode by remember { mutableStateOf(WeeklyMetricMode.MINUTES) }

    val last7Days = remember(logs, metricMode) {
        val logMap = logs.associateBy { it.dateKey }
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        (0..6).map { offset ->
            val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val key = BookshelfRepository.todayDateKey(dayCal)
            val label = dayFmt.format(dayCal.time).take(2)
            val log = logMap[key]
            val value = when (metricMode) {
                WeeklyMetricMode.MINUTES -> log?.minutesRead?.toInt() ?: 0
                WeeklyMetricMode.PAGES -> log?.pagesRead?.toInt() ?: 0
            }
            label to value
        }
    }

    val maxValue = when (metricMode) {
        WeeklyMetricMode.MINUTES -> maxOf(
            dailyGoalMinutes,
            last7Days.maxOfOrNull { it.second } ?: 10
        ).coerceAtLeast(10)
        WeeklyMetricMode.PAGES -> (last7Days.maxOfOrNull { it.second } ?: 10).coerceAtLeast(10)
    }

    val barColor = MaterialTheme.colorScheme.primary
    val goalReachedColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.secondaryContainer
    val goalLineColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)

    val isDark = isAppDarkTheme()
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, glassBorderBrush(isDark)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(glassCardBrush(isDark))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "7-Day Reading Activity",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (metricMode == WeeklyMetricMode.MINUTES) {
                        Text(
                            text = "Goal line: $dailyGoalMinutes min/day",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        WeeklyMetricMode.entries.forEach { mode ->
                            val selected = metricMode == mode
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                    )
                                    .clickable { metricMode = mode }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .testTag("weekly_chart_mode_${mode.name.lowercase()}")
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val count = last7Days.size
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.44f).coerceAtMost(36.dp.toPx())
                val chartHeight = size.height - 8.dp.toPx()

                last7Days.forEachIndexed { index, (_, value) ->
                    val left = slotWidth * index + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, chartHeight),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                    if (value > 0) {
                        val barH = ((value.toFloat() / maxValue.toFloat()) * chartHeight)
                            .coerceIn(10.dp.toPx(), chartHeight)
                        val fill = if (metricMode == WeeklyMetricMode.MINUTES && value >= dailyGoalMinutes) {
                            goalReachedColor
                        } else {
                            barColor
                        }
                        drawRoundRect(
                            color = fill,
                            topLeft = Offset(left, chartHeight - barH),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                    }
                }

                if (metricMode == WeeklyMetricMode.MINUTES) {
                    val goalRatio = (dailyGoalMinutes.toFloat() / maxValue.toFloat()).coerceIn(0.05f, 1f)
                    val goalY = chartHeight - (goalRatio * chartHeight)
                    drawLine(
                        color = goalLineColor,
                        start = Offset(0f, goalY),
                        end = Offset(size.width, goalY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                last7Days.forEach { (dayLabel, value) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = when {
                                value <= 0 -> "–"
                                metricMode == WeeklyMetricMode.MINUTES -> "${value}m"
                                else -> "$value"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (value > 0) FontWeight.SemiBold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingStreakCard(
    streakSummary: ReadingStreakSummary,
    dailyGoalMinutes: Int,
    remainingMinutesToday: Int
) {
    val activeAmber = Color(0xFFD97706)
    val activeAmberBg = Color(0xFFFEF3C7)
    val hitEmerald = MaterialTheme.colorScheme.tertiary
    val primaryColor = MaterialTheme.colorScheme.primary
    val hasActiveStreak = streakSummary.currentStreakDays > 0
    val dayUnit = if (streakSummary.currentStreakDays == 1) "day" else "days"

    val isDark = isAppDarkTheme()
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, glassBorderBrush(isDark)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.testTag("reading_streak_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(glassCardBrush(isDark))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (hasActiveStreak) activeAmberBg else MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = "Reading streak flame",
                                tint = if (hasActiveStreak) activeAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Reading Streak",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Consecutive days hitting $dailyGoalMinutes min/day",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (hasActiveStreak) activeAmberBg else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${streakSummary.currentStreakDays} $dayUnit",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (hasActiveStreak) activeAmber else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .testTag("reading_streak_counter")
                    )
                }
            }

            // Last 7 days goal-hit indicator strip
            if (streakSummary.last7Days.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    streakSummary.last7Days.forEach { day ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = when {
                                    day.hitGoal -> hitEmerald
                                    day.isToday && day.minutesRead > 0 -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.secondaryContainer
                                },
                                border = if (day.isToday && !day.hitGoal) {
                                    BorderStroke(1.5.dp, primaryColor)
                                } else null,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when {
                                        day.hitGoal -> Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "${day.dayLabel} goal met",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        day.isToday && day.minutesRead > 0 -> Text(
                                            text = "${day.minutesRead}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryColor
                                        )
                                        else -> Text(
                                            text = if (day.minutesRead > 0) "${day.minutesRead}" else "•",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Text(
                                text = day.dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                                color = if (day.isToday) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        streakSummary.hitToday && streakSummary.currentStreakDays > 1 ->
                            "On fire! ${streakSummary.currentStreakDays} consecutive days reaching your goal."
                        streakSummary.hitToday ->
                            "Day 1 complete! Hit your goal tomorrow to grow your streak."
                        streakSummary.currentStreakDays > 0 ->
                            "$remainingMinutesToday min left today to extend your streak to ${streakSummary.currentStreakDays + 1} days."
                        else ->
                            "Hit today's $dailyGoalMinutes min goal to start a new reading streak."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("reading_streak_best"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = activeAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Best: ${streakSummary.bestStreakDays}d",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudSyncStatusCard(
    syncState: ReadingSyncUiState
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val syncedColor = MaterialTheme.colorScheme.tertiary
    val warningColor = Color(0xFFD97706)
    val errorColor = MaterialTheme.colorScheme.error

    val statusIcon = when (syncState.health) {
        SyncHealth.SYNCING -> Icons.Filled.CloudSync
        SyncHealth.SYNCED -> Icons.Filled.CloudDone
        SyncHealth.PENDING_OFFLINE -> Icons.Filled.CloudOff
        SyncHealth.ERROR -> Icons.Filled.CloudOff
        SyncHealth.IDLE -> Icons.Filled.CloudSync
    }
    val statusTint = when (syncState.health) {
        SyncHealth.SYNCED -> syncedColor
        SyncHealth.SYNCING -> primaryColor
        SyncHealth.PENDING_OFFLINE -> warningColor
        SyncHealth.ERROR -> errorColor
        SyncHealth.IDLE -> primaryColor
    }
    val headline = when (syncState.health) {
        SyncHealth.SYNCING -> "Updating Reading Metrics..."
        SyncHealth.SYNCED -> "Local Library Sync"
        SyncHealth.PENDING_OFFLINE -> "Local Queue Active"
        SyncHealth.ERROR -> "Sync Retry Needed"
        SyncHealth.IDLE -> "Local Library Sync"
    }
    val subtitle = when (syncState.health) {
        SyncHealth.SYNCING -> "Updating reading progress & streak metrics"
        SyncHealth.PENDING_OFFLINE -> "${syncState.pendingChangesCount} update(s) queued — tap Sync Library on Home"
        SyncHealth.ERROR -> syncState.message ?: "Could not save reading metrics."
        SyncHealth.SYNCED, SyncHealth.IDLE -> {
            val timeLabel = formatRelativeSyncTime(syncState.lastSyncedAtMillis)
            val deviceLabel = syncState.lastSyncedDevice?.takeIf { it.isNotBlank() }
            when {
                deviceLabel != null && timeLabel != null -> "Saved locally • $deviceLabel • $timeLabel"
                timeLabel != null -> "Saved on device • $timeLabel"
                else -> "Progress & streak saved on this device"
            }
        }
    }

    val isDark = isAppDarkTheme()
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, glassBorderBrush(isDark)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.testTag("cloud_sync_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(glassCardBrush(isDark))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = statusTint.copy(alpha = 0.13f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (syncState.health == SyncHealth.SYNCING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = statusTint
                        )
                    } else {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = headline,
                            tint = statusTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("cloud_sync_status_text")
                )
            }
        }
    }
}

private fun formatRelativeSyncTime(syncedAtMillis: Long?): String? {
    if (syncedAtMillis == null || syncedAtMillis <= 0L) return null
    val elapsedMs = (System.currentTimeMillis() - syncedAtMillis).coerceAtLeast(0L)
    return when {
        elapsedMs < 45_000L -> "Just now"
        elapsedMs < 3_600_000L -> "${(elapsedMs / 60_000L).coerceAtLeast(1)}m ago"
        elapsedMs < 86_400_000L -> "${(elapsedMs / 3_600_000L).coerceAtLeast(1)}h ago"
        else -> SimpleDateFormat("MMM d", Locale.US).format(syncedAtMillis)
    }
}

private fun formatTime(hour: Int, minute: Int): String {
    val amPm = if (hour < 12) "AM" else "PM"
    val displayHour = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return String.format(Locale.US, "%d:%02d %s", displayHour, minute, amPm)
}
