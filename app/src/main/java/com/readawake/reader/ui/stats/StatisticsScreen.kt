package com.readawake.reader.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readawake.reader.domain.DailyReadingStat
import com.readawake.reader.domain.LocalAdaptiveLayoutSpec
import com.readawake.reader.domain.ReadingGoalsSummary
import com.readawake.reader.domain.ReadingStatisticsCalculator
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.ceil
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel,
    onNavigateBack: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = uiState.summary
    val goals = uiState.goals
    var showEditGoalDialog by remember { mutableStateOf(false) }
    val layoutSpec = LocalAdaptiveLayoutSpec.current
    val horizontalPad = layoutSpec.horizontalPaddingDp.dp
    val constrainedModifier = Modifier
        .widthIn(max = 840.dp)
        .fillMaxWidth()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Reading Statistics",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    if (onOpenSettings != null) {
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        val kpiSpacing = if (layoutSpec.isUltraCompactPhone) 10.dp else 12.dp
        val streakDays = summary.currentStreakDays
        val booksValue = "${summary.booksInProgressCount} active · ${summary.booksCompletedCount} done"

        LazyColumn(
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item {
                Box(modifier = constrainedModifier) {
                    ReadingGoalsCard(
                        goals = goals,
                        isUltraCompact = layoutSpec.isUltraCompactPhone,
                        onEditGoals = { showEditGoalDialog = true }
                    )
                }
            }

            if (layoutSpec.statsKpiColumns >= 4) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(kpiSpacing),
                        modifier = constrainedModifier
                    ) {
                        StatSummaryCard(
                            icon = Icons.Outlined.Timer,
                            label = "Today",
                            value = ReadingStatisticsCalculator.formatDuration(summary.todaySeconds),
                            modifier = Modifier.weight(1f)
                        )
                        StatSummaryCard(
                            icon = Icons.Outlined.Schedule,
                            label = "Total Time",
                            value = ReadingStatisticsCalculator.formatDuration(summary.totalSeconds),
                            modifier = Modifier.weight(1f)
                        )
                        StatSummaryCard(
                            icon = Icons.Outlined.LocalFireDepartment,
                            label = "Daily Streak",
                            value = "$streakDays ${if (streakDays == 1) "day" else "days"}",
                            modifier = Modifier.weight(1f)
                        )
                        StatSummaryCard(
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            label = "Books",
                            value = booksValue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(kpiSpacing),
                        modifier = constrainedModifier
                    ) {
                        StatSummaryCard(
                            icon = Icons.Outlined.Timer,
                            label = "Today",
                            value = ReadingStatisticsCalculator.formatDuration(summary.todaySeconds),
                            modifier = Modifier.weight(1f)
                        )
                        StatSummaryCard(
                            icon = Icons.Outlined.Schedule,
                            label = "Total Time",
                            value = ReadingStatisticsCalculator.formatDuration(summary.totalSeconds),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(kpiSpacing),
                        modifier = constrainedModifier
                    ) {
                        StatSummaryCard(
                            icon = Icons.Outlined.LocalFireDepartment,
                            label = "Daily Streak",
                            value = "$streakDays ${if (streakDays == 1) "day" else "days"}",
                            modifier = Modifier.weight(1f)
                        )
                        StatSummaryCard(
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            label = "Books",
                            value = booksValue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Box(modifier = constrainedModifier) {
                    SevenDayActivityChartCard(
                        days = summary.last7Days,
                        dailyGoalMinutes = goals.dailyGoalMinutes
                    )
                }
            }

            item {
                Text(
                    text = "Recent Sessions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = constrainedModifier.padding(top = 4.dp)
                )
            }

            if (uiState.recentSessions.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = constrainedModifier
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No reading sessions recorded yet",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Open any book and start reading to track your daily goals, streak, and 7-day chart.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(uiState.recentSessions, key = { it.id }) { session ->
                    Box(modifier = constrainedModifier) {
                        RecentSessionCard(session = session)
                    }
                }
            }
        }
    }

    if (showEditGoalDialog) {
        EditReadingGoalsDialog(
            currentDailyMinutes = goals.dailyGoalMinutes,
            currentWeeklyDays = goals.weeklyGoalDays,
            onDismiss = { showEditGoalDialog = false },
            onSave = { dailyMins, weeklyDays ->
                viewModel.updateGoals(dailyMins, weeklyDays)
                showEditGoalDialog = false
            }
        )
    }
}

@Composable
private fun ReadingGoalsCard(
    goals: ReadingGoalsSummary,
    isUltraCompact: Boolean,
    onEditGoals: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val successColor = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
    val successBg = if (isDark) Color(0xFF1B3A20) else Color(0xFFE8F5E9)
    val ringColor = if (goals.isDailyGoalReached) successColor else MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val ringSize = if (isUltraCompact) 90.dp else 104.dp

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Reading Goals",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                TextButton(onClick = onEditGoals) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit Goal", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(ringSize)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 10.dp.toPx()
                        val inset = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * goals.dailyProgressFraction,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${goals.todayMinutes}/${goals.dailyGoalMinutes}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "min",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.width(if (isUltraCompact) 12.dp else 16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Today's Goal",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (goals.isDailyGoalReached) {
                            Surface(
                                color = successBg,
                                contentColor = successColor,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Done",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "${goals.todayMinutes} / ${goals.dailyGoalMinutes} min",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Weekly Goal",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { goals.weeklyProgressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${goals.activeDaysThisWeek} / ${goals.weeklyGoalDays} days this week",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EditReadingGoalsDialog(
    currentDailyMinutes: Int,
    currentWeeklyDays: Int,
    onDismiss: () -> Unit,
    onSave: (dailyMinutes: Int, weeklyDays: Int) -> Unit
) {
    val presets = listOf(20, 30, 60)
    var dailyInput by remember { mutableStateOf(currentDailyMinutes.toString()) }
    var weeklyDays by remember { mutableIntStateOf(currentWeeklyDays.coerceIn(1, 7)) }

    val parsedDaily = dailyInput.trim().toIntOrNull()
    val isDailyValid = parsedDaily != null && parsedDaily in 5..600

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Reading Goals") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Daily Goal (minutes)",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = parsedDaily == preset,
                            onClick = { dailyInput = preset.toString() },
                            label = { Text("${preset}m") }
                        )
                    }
                }
                OutlinedTextField(
                    value = dailyInput,
                    onValueChange = { text ->
                        if (text.all { it.isDigit() } && text.length <= 3) {
                            dailyInput = text
                        }
                    },
                    label = { Text("Custom minutes (5–600)") },
                    singleLine = true,
                    isError = dailyInput.isNotEmpty() && !isDailyValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Weekly Goal",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "$weeklyDays ${if (weeklyDays == 1) "day" else "days"} / week",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = weeklyDays.toFloat(),
                    onValueChange = { weeklyDays = it.roundToInt().coerceIn(1, 7) },
                    valueRange = 1f..7f,
                    steps = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = isDailyValid,
                onClick = {
                    if (isDailyValid) {
                        onSave(parsedDaily, weeklyDays)
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun StatSummaryCard(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SevenDayActivityChartCard(
    days: List<DailyReadingStat>,
    dailyGoalMinutes: Int
) {
    val maxMinutesRaw = maxOf(
        days.maxOfOrNull { it.minutes } ?: 0f,
        dailyGoalMinutes.toFloat()
    )
    val chartMaxMinutes = ceil(maxMinutesRaw.coerceAtLeast(10f) / 5f) * 5f
    val avgMinutes = if (days.isNotEmpty()) {
        (days.sumOf { it.minutes.toDouble() } / days.size).roundToInt()
    } else {
        0
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryBarColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    val goalLineColor = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Last 7 Days Activity",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Avg ${avgMinutes}m/day · Goal ${dailyGoalMinutes}m",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Max ${chartMaxMinutes.roundToInt()}m",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                days.forEach { day ->
                    val mins = day.minutes.roundToInt()
                    Text(
                        text = if (day.durationSeconds > 0 && mins == 0) "<1m" else if (mins > 0) "${mins}m" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                    listOf(0.05f, 0.5f, 0.98f).forEach { yRatio ->
                        val y = h * yRatio
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (yRatio < 0.9f) dashEffect else null
                        )
                    }

                    val count = days.size.coerceAtLeast(1)
                    val slotWidth = w / count
                    val barWidth = (slotWidth * 0.48f).coerceAtMost(34.dp.toPx())
                    val usableHeight = h * 0.93f
                    val cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                    days.forEachIndexed { index, stat ->
                        val left = index * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = trackColor.copy(alpha = 0.5f),
                            topLeft = Offset(left, h * 0.05f),
                            size = Size(barWidth, usableHeight),
                            cornerRadius = cornerRadius
                        )

                        val fraction = (stat.minutes / chartMaxMinutes).coerceIn(0f, 1f)
                        if (stat.durationSeconds > 0L) {
                            val barHeight = (usableHeight * fraction).coerceAtLeast(4.dp.toPx())
                            val top = (h * 0.98f) - barHeight
                            val isToday = index == days.lastIndex
                            drawRoundRect(
                                color = if (isToday) primaryColor else secondaryBarColor,
                                topLeft = Offset(left, top),
                                size = Size(barWidth, barHeight),
                                cornerRadius = cornerRadius
                            )
                        }
                    }

                    // Draw dashed Daily Goal reference line across the chart
                    val goalFraction = (dailyGoalMinutes.toFloat() / chartMaxMinutes).coerceIn(0f, 1f)
                    if (goalFraction > 0f) {
                        val goalY = (h * 0.98f) - (usableHeight * goalFraction)
                        drawLine(
                            color = goalLineColor.copy(alpha = 0.7f),
                            start = Offset(0f, goalY),
                            end = Offset(w, goalY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                days.forEachIndexed { idx, day ->
                    val isToday = idx == days.lastIndex
                    Text(
                        text = day.dayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (isToday) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentSessionCard(session: SessionDisplayItem) {
    val dateLabel = runCatching {
        LocalDate.ofEpochDay(session.dateEpochDay)
            .format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
    }.getOrDefault("")

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = session.bookTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = ReadingStatisticsCalculator.formatDuration(session.durationSeconds),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (session.pagesRead > 0) {
                    Text(
                        text = "${session.pagesRead} ${if (session.pagesRead == 1) "page" else "pages"} turned",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}