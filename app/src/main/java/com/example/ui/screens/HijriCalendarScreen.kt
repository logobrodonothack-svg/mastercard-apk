package com.example.ui.screens

import android.icu.util.Calendar as IcuCalendar
import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone as IcuTimeZone
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MasterCardAmber
import com.example.ui.theme.MasterCardRed
import com.example.ui.theme.ObsidianBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class HijriCalendarMonth(
    val displayName: String,
    val arabicName: String,
    val icuMonthIndex: Int,
    val shortLabel: String,
    val featuredInModernView: Boolean = false
) {
    MUHARRAM("Muharram", "محرم", 0, "Muharram"),
    SAFAR("Safar", "صفر", 1, "Safar"),
    RABI_AL_AWWAL("Rabi al-Awwal", "ربيع الأول", 2, "Rabi I", featuredInModernView = true),
    RABI_AL_THANI("Rabi al-Thani", "ربيع الآخر", 3, "Rabi II", featuredInModernView = true),
    JUMADA_AL_AWWAL("Jumada al-Awwal", "جمادى الأولى", 4, "Jumada I", featuredInModernView = true),
    JUMADA_AL_THANI("Jumada al-Thani", "جمادى الآخرة", 5, "Jumada II", featuredInModernView = true),
    RAJAB("Rajab", "رجب", 6, "Rajab", featuredInModernView = true),
    SHABAN("Shaban", "شعبان", 7, "Shaban"),
    RAMZAN("Ramzan", "رمضان", 8, "Ramzan", featuredInModernView = true),
    SHAWWAL("Shawwal", "شوال", 9, "Shawwal"),
    DHU_AL_QADAH("Dhu al-Qadah", "ذو القعدة", 10, "Qadah"),
    DHU_AL_HIJJAH("Dhu al-Hijjah", "ذو الحجة", 11, "Hijjah")
}

private val HIJRI_YEARS = listOf(309, 1442, 1445, 1448)
private val WEEKDAY_HEADERS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
private const val SHORT_DISPLAY_DAYS_COUNT = 29

private data class HijriDayEntry(
    val hijriDay: Int,
    val dayOfWeekIndex: Int, // 0 = Sun .. 6 = Sat
    val gregorianShort: String,
    val gregorianFull: String
)

private data class HijriMonthSnapshot(
    val year: Int,
    val month: HijriCalendarMonth,
    val days: List<HijriDayEntry>,
    val actualMonthLength: Int,
    val day30GregorianFull: String?,
    val calculationLabel: String
)

private fun buildHijriMonthSnapshot(
    year: Int,
    month: HijriCalendarMonth,
    showFullMonth: Boolean
): HijriMonthSnapshot {
    val utcIcu = IcuTimeZone.getTimeZone("UTC")
    val shortFmt = SimpleDateFormat("MMM d", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    val fullFmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    val useCivil = year < 1300
    val cal = IslamicCalendar(utcIcu).apply {
        calculationType = if (useCivil) {
            IslamicCalendar.CalculationType.ISLAMIC_CIVIL
        } else {
            IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        }
        clear()
        set(IcuCalendar.YEAR, year)
        set(IcuCalendar.MONTH, month.icuMonthIndex)
        set(IcuCalendar.DAY_OF_MONTH, 1)
        set(IcuCalendar.HOUR_OF_DAY, 12)
    }

    val maxDays = cal.getActualMaximum(IcuCalendar.DAY_OF_MONTH)
    val displayCount = if (showFullMonth) maxDays else SHORT_DISPLAY_DAYS_COUNT
    val entries = (1..displayCount).map { day ->
        cal.set(IcuCalendar.DAY_OF_MONTH, day)
        val date = Date(cal.timeInMillis)
        val dowIndex = (cal.get(IcuCalendar.DAY_OF_WEEK) - IcuCalendar.SUNDAY).coerceIn(0, 6)
        HijriDayEntry(
            hijriDay = day,
            dayOfWeekIndex = dowIndex,
            gregorianShort = shortFmt.format(date),
            gregorianFull = fullFmt.format(date)
        )
    }

    val day30Text = if (!showFullMonth && maxDays >= 30) {
        cal.set(IcuCalendar.DAY_OF_MONTH, 30)
        fullFmt.format(Date(cal.timeInMillis))
    } else {
        null
    }

    return HijriMonthSnapshot(
        year = year,
        month = month,
        days = entries,
        actualMonthLength = maxDays,
        day30GregorianFull = day30Text,
        calculationLabel = if (useCivil) "Tabular Civil (Historical)" else "Umm al-Qura"
    )
}

@Composable
fun HijriCalendarScreen(
    initialYear: Int = 1448,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedYear by remember(initialYear) {
        mutableIntStateOf(if (initialYear in HIJRI_YEARS) initialYear else 1448)
    }
    var selectedMonth by remember(initialYear) {
        mutableStateOf(
            if (initialYear == 309) HijriCalendarMonth.MUHARRAM
            else HijriCalendarMonth.RABI_AL_AWWAL
        )
    }
    var showFullMonth by remember(initialYear) {
        mutableStateOf(initialYear == 309)
    }
    var showAllTwelveMonths by remember(initialYear) {
        mutableStateOf(initialYear == 309)
    }
    var selectedDay by remember(selectedYear, selectedMonth) { mutableIntStateOf(1) }

    val availableMonths = remember(selectedYear, showAllTwelveMonths) {
        if (selectedYear == 309 || showAllTwelveMonths) {
            HijriCalendarMonth.entries
        } else {
            HijriCalendarMonth.entries.filter { it.featuredInModernView }
        }
    }

    val effectiveMonth = remember(selectedMonth, availableMonths) {
        if (selectedMonth in availableMonths) selectedMonth else availableMonths.first()
    }

    val snapshot = remember(selectedYear, effectiveMonth, showFullMonth) {
        buildHijriMonthSnapshot(selectedYear, effectiveMonth, showFullMonth)
    }
    val yearComparisons = remember(effectiveMonth, showFullMonth) {
        HIJRI_YEARS.map { yr -> buildHijriMonthSnapshot(yr, effectiveMonth, showFullMonth) }
    }
    val allMonthsForYear = remember(selectedYear, availableMonths, showFullMonth) {
        availableMonths.map { m -> buildHijriMonthSnapshot(selectedYear, m, showFullMonth) }
    }

    val activeDayEntry = snapshot.days.firstOrNull { it.hijriDay == selectedDay } ?: snapshot.days.first()
    val rangeBadgeLabel = if (showFullMonth) "Days 1–${snapshot.actualMonthLength}" else "Days 1–29"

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
                        modifier = Modifier.testTag("hijri_calendar_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text(
                            text = if (selectedYear == 309) "309 AH Calendar" else "Hijri Calendar",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = if (selectedYear == 309) {
                                "Historical Year 309 AH • 921–922 CE • 12 Months"
                            } else {
                                "$rangeBadgeLabel • 309 / 1442 / 1445 / 1448 AH"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Hero header showing active month & selected day
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MasterCardAmber.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(containerColor = ObsidianBlack)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        ObsidianBlack,
                                        MasterCardRed.copy(alpha = 0.72f),
                                        MasterCardAmber.copy(alpha = 0.58f)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.NightsStay,
                                            contentDescription = null,
                                            tint = MasterCardAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "$rangeBadgeLabel • $selectedYear AH",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    text = effectiveMonth.arabicName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }

                            Text(
                                text = "${activeDayEntry.hijriDay} ${effectiveMonth.displayName} $selectedYear AH",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("hijri_selected_date_label")
                            )

                            Text(
                                text = "Gregorian: ${activeDayEntry.gregorianFull}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White.copy(alpha = 0.9f)
                            )

                            Text(
                                text = "Calculation: ${snapshot.calculationLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }

            // Year Selector: 309 / 1442 / 1445 / 1448
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select Year (AH)", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HIJRI_YEARS.forEach { year ->
                            val selected = selectedYear == year
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedYear = year
                                    if (year == 309) {
                                        showFullMonth = true
                                        showAllTwelveMonths = true
                                    } else {
                                        showFullMonth = false
                                    }
                                },
                                label = {
                                    Text(
                                        text = if (year == 309) "309" else "$year",
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MasterCardRed,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("hijri_year_$year")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !showFullMonth,
                            onClick = { showFullMonth = false },
                            label = { Text("Days 1–29") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("hijri_range_29")
                        )
                        FilterChip(
                            selected = showFullMonth,
                            onClick = { showFullMonth = true },
                            label = { Text("Full Month (${snapshot.actualMonthLength}d)") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("hijri_range_full")
                        )
                        if (selectedYear != 309) {
                            FilterChip(
                                selected = showAllTwelveMonths,
                                onClick = { showAllTwelveMonths = !showAllTwelveMonths },
                                label = { Text(if (showAllTwelveMonths) "12 Months" else "6 Key") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("hijri_toggle_12_months")
                            )
                        }
                    }
                }
            }

            // Month Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (selectedYear == 309 || showAllTwelveMonths) {
                            "Select Month (All 12 Islamic Months)"
                        } else {
                            "Select Month"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableMonths.forEach { month ->
                            val selected = effectiveMonth == month
                            FilterChip(
                                selected = selected,
                                onClick = { selectedMonth = month },
                                label = {
                                    Text(
                                        text = month.displayName,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MasterCardAmber,
                                    selectedLabelColor = ObsidianBlack
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("hijri_month_${month.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Calendar Grid
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$rangeBadgeLabel ${effectiveMonth.displayName} $selectedYear",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${snapshot.days.first().gregorianShort} – ${snapshot.days.last().gregorianShort}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            WEEKDAY_HEADERS.forEach { dayName ->
                                Text(
                                    text = dayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        val leadingBlanks = snapshot.days.first().dayOfWeekIndex
                        val cells: List<HijriDayEntry?> = List(leadingBlanks) { null } + snapshot.days
                        val rows = cells.chunked(7)

                        rows.forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (colIndex in 0 until 7) {
                                    val entry = week.getOrNull(colIndex)
                                    if (entry == null) {
                                        Spacer(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(0.95f)
                                        )
                                    } else {
                                        val isSelected = entry.hijriDay == selectedDay
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) MasterCardRed
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                            border = if (isSelected) BorderStroke(1.5.dp, MasterCardAmber) else null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { selectedDay = entry.hijriDay }
                                                .testTag("hijri_day_${entry.hijriDay}")
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 6.dp, horizontal = 2.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = entry.hijriDay.toString(),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) Color.White
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = entry.gregorianShort,
                                                    fontSize = 9.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Clip,
                                                    color = if (isSelected) Color.White.copy(alpha = 0.88f)
                                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (snapshot.day30GregorianFull != null) {
                            Text(
                                text = "Showing days 1–29. Note: ${snapshot.calculationLabel} lists day 30 as ${snapshot.day30GregorianFull}.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }

            // Year Comparison for selected month across 309 / 1442 / 1445 / 1448
            item {
                Text(
                    text = "${effectiveMonth.displayName} • 309 / 1442 / 1445 / 1448 AH",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            items(yearComparisons, key = { "cmp_${it.year}_${it.month.name}" }) { item ->
                val isCurrentYear = item.year == selectedYear
                Card(
                    onClick = {
                        selectedYear = item.year
                        if (item.year == 309) {
                            showFullMonth = true
                            showAllTwelveMonths = true
                        }
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        width = if (isCurrentYear) 1.5.dp else 1.dp,
                        color = if (isCurrentYear) MasterCardRed else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hijri_compare_${item.year}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (isCurrentYear) MasterCardRed.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = if (isCurrentYear) MasterCardRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${if (showFullMonth) "1–${item.actualMonthLength}" else "1–29"} ${item.month.displayName} ${item.year} AH",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${item.days.first().gregorianFull} → ${item.days.last().gregorianFull}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isCurrentYear) {
                            Surface(
                                color = EmeraldSuccess.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Selected",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Overview of months in selected year
            item {
                Text(
                    text = "All Months in $selectedYear AH ($rangeBadgeLabel)",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            items(allMonthsForYear, key = { "yr_${it.year}_${it.month.name}" }) { item ->
                val isSelected = item.month == effectiveMonth
                Card(
                    onClick = { selectedMonth = item.month },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MasterCardAmber else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hijri_summary_${item.month.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${if (showFullMonth) "1–${item.actualMonthLength}" else "1–29"} ${item.month.displayName} ${item.year}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${item.days.first().gregorianFull} – ${item.days.last().gregorianShort}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = item.month.arabicName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
