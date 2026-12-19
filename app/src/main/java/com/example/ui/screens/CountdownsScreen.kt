package com.example.ui.screens

import android.icu.util.Calendar as IcuCalendar
import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone as IcuTimeZone
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MasterCardAmber
import com.example.ui.theme.MasterCardRed
import com.example.ui.theme.ObsidianBlack
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class HolidayCountdownSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetMillis: Long,
    val cycleStartMillis: Long,
    val dateLabel: String,
    val icon: ImageVector,
    val accentStart: Color,
    val accentEnd: Color
)

private fun nextGregorianOccurrence(nowMillis: Long, monthZeroBased: Int, dayOfMonth: Int): Pair<Long, Long> {
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val target = Calendar.getInstance().apply {
        set(Calendar.YEAR, nowCal.get(Calendar.YEAR))
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, dayOfMonth)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    if (target.timeInMillis <= nowMillis) {
        target.add(Calendar.YEAR, 1)
    }
    val previous = (target.clone() as Calendar).apply { add(Calendar.YEAR, -1) }
    return target.timeInMillis to previous.timeInMillis
}

private fun nextHijriOccurrence(nowMillis: Long, hijriMonthZeroBased: Int): Triple<Long, Long, Int> {
    val tz = IcuTimeZone.getDefault()
    val currentHijri = IslamicCalendar(tz).apply {
        calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        timeInMillis = nowMillis
    }
    var targetYear = currentHijri.get(IcuCalendar.YEAR)
    val candidate = IslamicCalendar(tz).apply {
        calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        clear()
        set(IcuCalendar.YEAR, targetYear)
        set(IcuCalendar.MONTH, hijriMonthZeroBased)
        set(IcuCalendar.DAY_OF_MONTH, 1)
        set(IcuCalendar.HOUR_OF_DAY, 0)
        set(IcuCalendar.MINUTE, 0)
        set(IcuCalendar.SECOND, 0)
        set(IcuCalendar.MILLISECOND, 0)
    }
    if (candidate.timeInMillis <= nowMillis) {
        targetYear += 1
        candidate.set(IcuCalendar.YEAR, targetYear)
    }
    val prevCandidate = IslamicCalendar(tz).apply {
        calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        clear()
        set(IcuCalendar.YEAR, targetYear - 1)
        set(IcuCalendar.MONTH, hijriMonthZeroBased)
        set(IcuCalendar.DAY_OF_MONTH, 1)
        set(IcuCalendar.HOUR_OF_DAY, 0)
        set(IcuCalendar.MINUTE, 0)
        set(IcuCalendar.SECOND, 0)
        set(IcuCalendar.MILLISECOND, 0)
    }
    return Triple(candidate.timeInMillis, prevCandidate.timeInMillis, targetYear)
}

private fun buildAllCountdowns(nowMillis: Long): List<HolidayCountdownSpec> {
    val fmt = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US)

    val (newYearTarget, newYearStart) = nextGregorianOccurrence(nowMillis, Calendar.JANUARY, 1)
    val newYearNumber = Calendar.getInstance().apply { timeInMillis = newYearTarget }.get(Calendar.YEAR)

    val (ramzanTarget, ramzanStart, ramzanYear) = nextHijriOccurrence(nowMillis, 8) // Ramadan = month 8
    val (christmasTarget, christmasStart) = nextGregorianOccurrence(nowMillis, Calendar.DECEMBER, 25)
    val (islamicNyTarget, islamicNyStart, islamicNyYear) = nextHijriOccurrence(nowMillis, 0) // Muharram = month 0
    val (halloweenTarget, halloweenStart) = nextGregorianOccurrence(nowMillis, Calendar.OCTOBER, 31)

    return listOf(
        HolidayCountdownSpec(
            id = "new_year",
            title = "New Year Countdown",
            subtitle = "Welcoming $newYearNumber",
            targetMillis = newYearTarget,
            cycleStartMillis = newYearStart,
            dateLabel = fmt.format(Date(newYearTarget)),
            icon = Icons.Filled.Celebration,
            accentStart = MasterCardRed,
            accentEnd = MasterCardAmber
        ),
        HolidayCountdownSpec(
            id = "ramzan",
            title = "Ramzan Countdown",
            subtitle = "1 Ramzan $ramzanYear AH (Umm al-Qura)",
            targetMillis = ramzanTarget,
            cycleStartMillis = ramzanStart,
            dateLabel = fmt.format(Date(ramzanTarget)),
            icon = Icons.Filled.NightsStay,
            accentStart = EmeraldSuccess,
            accentEnd = Color(0xFF0F766E)
        ),
        HolidayCountdownSpec(
            id = "christmas",
            title = "Christmas Countdown",
            subtitle = "December 25 Celebration",
            targetMillis = christmasTarget,
            cycleStartMillis = christmasStart,
            dateLabel = fmt.format(Date(christmasTarget)),
            icon = Icons.Filled.Park,
            accentStart = Color(0xFFB91C1C),
            accentEnd = EmeraldSuccess
        ),
        HolidayCountdownSpec(
            id = "islamic_new_year",
            title = "Islamic New Year Countdown",
            subtitle = "1 Muharram $islamicNyYear AH (Hijri New Year)",
            targetMillis = islamicNyTarget,
            cycleStartMillis = islamicNyStart,
            dateLabel = fmt.format(Date(islamicNyTarget)),
            icon = Icons.Filled.Star,
            accentStart = Color(0xFF1E3A8A),
            accentEnd = MasterCardAmber
        ),
        HolidayCountdownSpec(
            id = "halloween",
            title = "Halloween Countdown",
            subtitle = "October 31 Spooky Night",
            targetMillis = halloweenTarget,
            cycleStartMillis = halloweenStart,
            dateLabel = fmt.format(Date(halloweenTarget)),
            icon = Icons.Filled.Schedule,
            accentStart = Color(0xFF7C2D12),
            accentEnd = Color(0xFFEA580C)
        )
    )
}

@Composable
fun CountdownsScreen(
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    // Recompute dates whenever a countdown rolls over past midnight
    val bucketKey = nowMillis / 60_000L
    val specs = remember(bucketKey) { buildAllCountdowns(nowMillis) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("countdowns_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text("Live Countdowns", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "New Year • Ramzan • Christmas • Islamic New Year • Halloween",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(specs, key = { it.id }) { spec ->
                val remaining = (spec.targetMillis - nowMillis).coerceAtLeast(0L)
                val totalSec = remaining / 1_000L
                val days = totalSec / 86_400L
                val hours = (totalSec % 86_400L) / 3_600L
                val minutes = (totalSec % 3_600L) / 60L
                val seconds = totalSec % 60L

                val cycleLen = (spec.targetMillis - spec.cycleStartMillis).coerceAtLeast(1L)
                val elapsed = (nowMillis - spec.cycleStartMillis).coerceIn(0L, cycleLen)
                val progress = elapsed.toFloat() / cycleLen.toFloat()

                Card(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, spec.accentEnd.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("countdown_card_${spec.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        ObsidianBlack,
                                        spec.accentStart.copy(alpha = 0.72f),
                                        spec.accentEnd.copy(alpha = 0.52f)
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = spec.icon,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = spec.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = spec.subtitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                                Surface(
                                    color = Color.Black.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "${(progress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CountdownUnitTile(value = days.toString(), label = "DAYS", modifier = Modifier.weight(1f))
                                CountdownUnitTile(value = hours.toString().padStart(2, '0'), label = "HRS", modifier = Modifier.weight(1f))
                                CountdownUnitTile(value = minutes.toString().padStart(2, '0'), label = "MIN", modifier = Modifier.weight(1f))
                                CountdownUnitTile(value = seconds.toString().padStart(2, '0'), label = "SEC", modifier = Modifier.weight(1f))
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = Color.White,
                                    trackColor = Color.White.copy(alpha = 0.22f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                                Text(
                                    text = "Target: ${spec.dateLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.82f)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun CountdownUnitTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.36f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f)
            )
        }
    }
}
