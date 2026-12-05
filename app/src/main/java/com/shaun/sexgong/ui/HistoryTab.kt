package com.shaun.sexgong.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shaun.sexgong.data.GongUi
import com.shaun.sexgong.ui.theme.GongGold
import com.shaun.sexgong.ui.theme.GongGoldLight
import com.shaun.sexgong.ui.theme.GongRose
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HistoryTab(gongs: List<GongUi>, onClear: () -> Unit) {
    var mode by remember { mutableStateOf(0) } // 0 list 1 calendar
    var selectedDay by remember { mutableStateOf<Long?>(null) }
    val dayFormat = remember { SimpleDateFormat("yyyyMMdd", Locale.getDefault()) }
    val pretty = remember { SimpleDateFormat("EEE MMM d · h:mm a", Locale.getDefault()) }
    val monthTitleFmt = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }

    var monthAnchor by remember {
        mutableStateOf(Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis)
    }

    val filtered = remember(gongs, selectedDay, mode) {
        if (mode == 1 && selectedDay != null) {
            val key = dayFormat.format(Date(selectedDay!!))
            gongs.filter { dayFormat.format(Date(it.createdAt)) == key }
        } else gongs
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("History", style = MaterialTheme.typography.headlineSmall, color = GongGoldLight)
            TextButton(onClick = onClear) { Text("Clear") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = mode == 0, onClick = { mode = 0; selectedDay = null }, label = { Text("List") })
            FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("Calendar") })
        }
        Spacer(Modifier.height(8.dp))

        if (mode == 1) {
            CalendarMonth(
                monthAnchor = monthAnchor,
                gongs = gongs,
                selectedDay = selectedDay,
                onPrev = {
                    val c = Calendar.getInstance().apply { timeInMillis = monthAnchor }
                    c.add(Calendar.MONTH, -1)
                    monthAnchor = c.timeInMillis
                },
                onNext = {
                    val c = Calendar.getInstance().apply { timeInMillis = monthAnchor }
                    c.add(Calendar.MONTH, 1)
                    monthAnchor = c.timeInMillis
                },
                onSelectDay = { selectedDay = it },
                title = monthTitleFmt.format(Date(monthAnchor)),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (selectedDay == null) "Tap a day" else "Ceremonies that day",
                style = MaterialTheme.typography.titleSmall,
                color = GongGold,
            )
        }

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "No ceremonies yet.\nGo make history.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 8.dp),
            ) {
                items(filtered, key = { it.id }) { g ->
                    GongRow(g, pretty)
                }
            }
        }
    }
}

@Composable
private fun GongRow(g: GongUi, pretty: SimpleDateFormat) {
    val dir = when {
        g.isSentByYou && g.isReceivedByYou -> "↔"
        g.isSentByYou -> "→"
        else -> "←"
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp)
    ) {
        Text(pretty.format(Date(g.createdAt)), style = MaterialTheme.typography.labelMedium, color = GongGold)
        Text(
            "$dir ${g.fromName} → ${g.toNames.joinToString(", ")}",
            fontWeight = FontWeight.SemiBold,
        )
        Text(g.positionLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CalendarMonth(
    monthAnchor: Long,
    gongs: List<GongUi>,
    selectedDay: Long?,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSelectDay: (Long) -> Unit,
    title: String,
) {
    val dayFormat = remember { SimpleDateFormat("yyyyMMdd", Locale.getDefault()) }
    val counts = remember(gongs, monthAnchor) {
        gongs.groupingBy { dayFormat.format(Date(it.createdAt)) }.eachCount()
    }
    val cal = Calendar.getInstance().apply { timeInMillis = monthAnchor }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    // Sunday-first
    cal.set(Calendar.DAY_OF_MONTH, 1)
    val firstDow = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun
    val leading = firstDow - Calendar.SUNDAY

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onPrev) { Text("‹") }
            Text(title, fontWeight = FontWeight.Bold, color = GongGoldLight)
            TextButton(onClick = onNext) { Text("›") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                Text(
                    it,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val cells = leading + daysInMonth
        val rows = (cells + 6) / 7
        var day = 1
        repeat(rows) {
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val index = it * 7 + col
                    if (index < leading || day > daysInMonth) {
                        Spacer(Modifier.weight(1f).aspectRatio(1f).padding(2.dp))
                    } else {
                        val d = day
                        val cellCal = Calendar.getInstance().apply {
                            timeInMillis = monthAnchor
                            set(Calendar.DAY_OF_MONTH, d)
                        }
                        val key = dayFormat.format(cellCal.time)
                        val count = counts[key] ?: 0
                        val sel = selectedDay != null && dayFormat.format(Date(selectedDay)) == key
                        Box(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        sel -> GongGold
                                        count > 0 -> GongRose.copy(alpha = 0.35f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    }
                                )
                                .then(
                                    if (count > 0 || true) Modifier.clickable { onSelectDay(cellCal.timeInMillis) }
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "$d",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (sel) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                                if (count > 0) {
                                    Text(
                                        "$count",
                                        fontSize = 9.sp,
                                        color = if (sel) MaterialTheme.colorScheme.onPrimary
                                        else GongGoldLight,
                                    )
                                }
                            }
                        }
                        day++
                    }
                }
            }
        }
    }
}
