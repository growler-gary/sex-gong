package com.shaun.sexgong.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shaun.sexgong.data.StatsUi
import com.shaun.sexgong.ui.theme.GongGold
import com.shaun.sexgong.ui.theme.GongGoldLight
import com.shaun.sexgong.ui.theme.GongRose

@Composable
fun StatsTab(stats: StatsUi?) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Stats", style = MaterialTheme.typography.headlineSmall, color = GongGoldLight)
        Text(
            "Current circle · week starts Sunday",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        if (stats == null || stats.totalAll == 0) {
            Text("No data yet — the charts are lonely.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            return
        }

        SectionTitle("This week")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("Sent", "${stats.sentThisWeek}", wow(stats.sentWowPct), Modifier.weight(1f))
            StatCard("Received", "${stats.receivedThisWeek}", wow(stats.receivedWowPct), Modifier.weight(1f))
            StatCard("Total", "${stats.totalThisWeek}", wow(stats.totalWowPct), Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Last week: ${stats.sentLastWeek} sent · ${stats.receivedLastWeek} received",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(20.dp))
        SectionTitle("Broader")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("Month sent", "${stats.sentMonth}", null, Modifier.weight(1f))
            StatCard("Month recv", "${stats.receivedMonth}", null, Modifier.weight(1f))
            StatCard("All time", "${stats.totalAll}", null, Modifier.weight(1f))
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("Type of sexy time")
        val maxPos = (stats.positionCounts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
        stats.positionCounts.forEach { (label, count) ->
            BarRow(label, count, count.toFloat() / maxPos)
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("Person most notified")
        if (stats.mostNotified.isEmpty()) {
            Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            stats.mostNotified.forEachIndexed { i, (name, count) ->
                Text(
                    "${i + 1}. $name · $count",
                    fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal,
                    color = if (i == 0) GongGoldLight else MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("Who gongs you most")
        if (stats.mostReceivedFrom.isEmpty()) {
            Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            stats.mostReceivedFrom.forEachIndexed { i, (name, count) ->
                Text(
                    "${i + 1}. $name · $count",
                    fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal,
                    color = if (i == 0) GongRose else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = GongGold,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun StatCard(label: String, value: String, wow: String?, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = GongGoldLight)
        if (wow != null) {
            Text(wow, style = MaterialTheme.typography.labelSmall, color = GongRose)
        }
    }
}

@Composable
private fun BarRow(label: String, count: Int, frac: Float) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label)
            Text("$count")
        }
        LinearProgressIndicator(
            progress = { frac.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = GongGold,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}

private fun wow(pct: Int?): String? = when {
    pct == null -> "new"
    pct > 0 -> "+$pct% vs last week"
    pct < 0 -> "$pct% vs last week"
    else -> "0% vs last week"
}
