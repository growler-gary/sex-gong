package com.shaun.sexgong.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shaun.sexgong.Positions
import com.shaun.sexgong.ui.theme.GongDeep
import com.shaun.sexgong.ui.theme.GongGold
import com.shaun.sexgong.ui.theme.GongGoldLight
import com.shaun.sexgong.ui.theme.GongRose

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GongTab(
    bag: UiBag,
    onToggleTarget: (String) -> Unit,
    onSelectAll: () -> Unit,
    onPosition: (String) -> Unit,
    onGong: () -> Unit,
) {
    val me = bag.state?.activeProfileId
    val others = bag.members.filter { it.profileId != me }
    val cooling = bag.cooldownRemainingMs > 0
    val seconds = (bag.cooldownRemainingMs / 1000).toInt()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "SEX GONG",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = GongGoldLight,
            letterSpacing = 4.sp,
        )
        Text(
            "Session complete protocol",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))

        Text("Notify", style = MaterialTheme.typography.titleSmall, color = GongGold)
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            others.forEach { m ->
                val selected = m.profileId in bag.selectedTargetIds
                FilterChip(
                    selected = selected,
                    onClick = { onToggleTarget(m.profileId) },
                    label = { Text(m.displayNameFrozen) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GongGold,
                        selectedLabelColor = GongDeep,
                    ),
                )
            }
            if (others.size > 1) {
                OutlinedButton(onClick = onSelectAll) { Text("Everyone") }
            }
        }
        if (others.isEmpty()) {
            Text(
                "Add a partner or friend in Circle tab.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }

        Spacer(Modifier.height(16.dp))
        Text("Optional position", style = MaterialTheme.typography.titleSmall, color = GongGold)
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Positions.all.forEach { p ->
                FilterChip(
                    selected = bag.positionId == p.id,
                    onClick = { onPosition(p.id) },
                    label = { Text("${p.glyph} ${p.label}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GongRose,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        Box(
            modifier = Modifier
                .size(220.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(GongGoldLight, GongGold, GongRose.copy(alpha = 0.8f))
                    )
                )
                .border(4.dp, GongGoldLight, CircleShape)
                .clickable(enabled = !cooling) { onGong() },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (cooling) "WAIT" else "GONG",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    color = GongDeep,
                )
                if (cooling) {
                    Text(
                        "${seconds / 60}:${String.format("%02d", seconds % 60)}",
                        fontWeight = FontWeight.Bold,
                        color = GongDeep,
                    )
                } else {
                    Text("tap to complete", color = GongDeep.copy(alpha = 0.75f))
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            if (cooling) "3-minute cooldown active"
            else "Widget on home screen works the same",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun CeremonyOverlay(state: CeremonyState, onDismiss: () -> Unit) {
    if (!state.visible) return
    Box(
        Modifier
            .fillMaxSize()
            .background(GongDeep.copy(alpha = 0.96f))
            .clickable { onDismiss() }
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, GongGold, RoundedCornerShape(24.dp))
                .padding(28.dp),
        ) {
            Text(
                "THE GONG HAS SOUNDED",
                fontWeight = FontWeight.Black,
                color = GongGoldLight,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Text(state.positionGlyph, fontSize = 64.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                state.positionLabel,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                if (state.asReceiver) "From ${state.fromName}"
                else "${state.fromName} → ${state.toNames}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GongGold, contentColor = GongDeep),
            ) {
                Text("Dismiss", fontWeight = FontWeight.Bold)
            }
        }
    }
}
