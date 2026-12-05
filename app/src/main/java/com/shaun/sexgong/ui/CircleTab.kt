package com.shaun.sexgong.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.shaun.sexgong.ui.theme.GongDeep
import com.shaun.sexgong.ui.theme.GongGold
import com.shaun.sexgong.ui.theme.GongGoldLight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun OnboardingScreen(
    onCreate: (yourName: String, partnerName: String) -> Unit,
    onJoin: (code: String, yourName: String) -> Unit,
) {
    var yourName by remember { mutableStateOf("Sam") }
    var partner by remember { mutableStateOf("Alex") }
    var code by remember { mutableStateOf("") }
    var modeCreate by remember { mutableStateOf(true) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("SEX GONG", style = MaterialTheme.typography.headlineLarge, color = GongGoldLight, fontWeight = FontWeight.Black)
        Text("A ceremonial joke. Minimal permissions. Maximum gong.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = modeCreate, onClick = { modeCreate = true }, label = { Text("Create circle") })
            FilterChip(selected = !modeCreate, onClick = { modeCreate = false }, label = { Text("Join with code") })
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = yourName,
            onValueChange = { yourName = it },
            label = { Text("Your display name") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))
        if (modeCreate) {
            OutlinedTextField(
                value = partner,
                onValueChange = { partner = it },
                label = { Text("Partner name (optional)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { onCreate(yourName, partner) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = GongGold, contentColor = GongDeep),
            ) { Text("Create & continue", fontWeight = FontWeight.Bold) }
            Text(
                "Demo mode stores everything on this phone. Switch profiles in Circle to pretend to be Alex. Firebase multi-device comes next.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
        } else {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.filter { ch -> ch.isDigit() }.take(6) },
                label = { Text("6-digit invite code") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { onJoin(code, yourName) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = GongGold, contentColor = GongDeep),
            ) { Text("Join circle", fontWeight = FontWeight.Bold) }
            Text(
                "On this demo APK, the code must be created on the same device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
fun CircleTab(
    bag: UiBag,
    onSwitchProfile: (String) -> Unit,
    onAddFriend: (String) -> Unit,
    onRefreshInvite: () -> Unit,
    onFullScreen: (Boolean) -> Unit,
) {
    val ctx = LocalContext.current
    var friendName by remember { mutableStateOf("") }
    val me = bag.state?.activeProfileId
    val expFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    val circle = bag.circle
    val expiresIn = circle?.let {
        val ms = it.inviteExpiresAt - System.currentTimeMillis()
        if (ms <= 0) "expired" else {
            val h = TimeUnit.MILLISECONDS.toHours(ms)
            val d = h / 24
            if (d >= 1) "${d}d ${h % 24}h left" else "${h}h left"
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Circle", style = MaterialTheme.typography.headlineSmall, color = GongGoldLight)
        Spacer(Modifier.height(12.dp))

        if (circle != null) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(16.dp)
            ) {
                Text(circle.name, fontWeight = FontWeight.Bold, color = GongGold)
                Spacer(Modifier.height(8.dp))
                Text("Invite code", style = MaterialTheme.typography.labelMedium)
                Text(
                    circle.inviteCode.chunked(3).joinToString(" "),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = GongGoldLight,
                )
                Text(
                    "Expires ${expFmt.format(Date(circle.inviteExpiresAt))} ($expiresIn)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Link: sexgong://join/${circle.inviteCode}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(
                            ClipData.newPlainText(
                                "Sex Gong invite",
                                "Join my Sex Gong circle: ${circle.inviteCode}\nsexgong://join/${circle.inviteCode}",
                            )
                        )
                    }) { Text("Copy invite") }
                    OutlinedButton(onClick = onRefreshInvite) { Text("New code (3 days)") }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("Members · tap to act as them (local demo)", style = MaterialTheme.typography.titleSmall, color = GongGold)
        Spacer(Modifier.height(8.dp))
        bag.members.forEach { m ->
            val active = m.profileId == me
            FilterChip(
                selected = active,
                onClick = { onSwitchProfile(m.profileId) },
                label = {
                    Text(buildString {
                        append(m.displayNameFrozen)
                        if (active) append(" (you)")
                    })
                },
                modifier = Modifier.padding(end = 8.dp, bottom = 8.dp),
            )
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = friendName,
            onValueChange = { friendName = it },
            label = { Text("Add friend name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                if (friendName.isNotBlank()) {
                    onAddFriend(friendName)
                    friendName = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = GongGold, contentColor = GongDeep),
        ) { Text("Add to circle") }

        Spacer(Modifier.height(24.dp))
        Text("Settings", style = MaterialTheme.typography.titleSmall, color = GongGold)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Full-screen ceremony on gong")
            Switch(
                checked = bag.state?.fullScreenOnReceive != false,
                onCheckedChange = onFullScreen,
            )
        }
        Text(
            "Package: com.shaun.sexgong · v0.1 demo (local). Firebase + Play Store next.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}
