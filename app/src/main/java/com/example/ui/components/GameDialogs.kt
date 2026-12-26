package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.GameCatalog
import com.example.model.GameUiState
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MiloCoral
import com.example.ui.theme.MintFresh
import com.example.ui.theme.SunnyCream
import com.example.ui.theme.SunnyGold
import kotlin.math.roundToInt

@Composable
fun SettingsDialog(
    state: GameUiState,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onChangePitch: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_dialog")
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "⚙️ " + stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = InkDark
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("settings_close_icon")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_close))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                SettingToggleRow(
                    emoji = "🔊",
                    label = stringResource(R.string.settings_sound_fx),
                    checked = state.soundEnabled,
                    onCheckedChange = onToggleSound,
                    testTag = "switch_sound"
                )
                SettingToggleRow(
                    emoji = "🎵",
                    label = stringResource(R.string.settings_music),
                    checked = state.musicEnabled,
                    onCheckedChange = onToggleMusic,
                    testTag = "switch_music"
                )
                SettingToggleRow(
                    emoji = "📳",
                    label = stringResource(R.string.settings_vibration),
                    checked = state.vibrationEnabled,
                    onCheckedChange = onToggleVibration,
                    testTag = "switch_vibration"
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "🎙️ ${stringResource(R.string.settings_voice_pitch)}: ${(state.voicePitch * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkDark
                )
                Slider(
                    value = state.voicePitch,
                    onValueChange = onChangePitch,
                    valueRange = 1.25f..1.75f,
                    colors = SliderDefaults.colors(
                        thumbColor = MiloCoral,
                        activeTrackColor = MiloCoral
                    ),
                    modifier = Modifier.testTag("slider_voice_pitch")
                )

                Text(
                    text = "🔒 " + stringResource(R.string.mic_privacy_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MiloCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_done_button")
                ) {
                    Text(stringResource(R.string.settings_close), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    emoji: String,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$emoji  $label",
            style = MaterialTheme.typography.bodyLarge,
            color = InkDark
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = MiloCoral),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun DailyRewardDialog(
    state: GameUiState,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("daily_reward_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "🎁 " + stringResource(R.string.daily_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = InkDark
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_close))
                    }
                }
                Text(
                    text = stringResource(R.string.daily_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))

                // 7-day reward grid (2 rows)
                val nextIndex = if (state.canClaimDaily) {
                    state.dailyStreak % GameCatalog.dailyRewards.size
                } else {
                    (state.dailyStreak - 1).coerceAtLeast(0)
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (day in 0..3) {
                            DailyDayTile(
                                dayNumber = day + 1,
                                coins = GameCatalog.dailyRewards[day],
                                isCollected = day < state.dailyStreak && (!state.canClaimDaily || day < nextIndex),
                                isToday = day == nextIndex && state.canClaimDaily,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (day in 4..6) {
                            DailyDayTile(
                                dayNumber = day + 1,
                                coins = GameCatalog.dailyRewards[day],
                                isCollected = day < state.dailyStreak && (!state.canClaimDaily || day < nextIndex),
                                isToday = day == nextIndex && state.canClaimDaily,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onClaim,
                    enabled = state.canClaimDaily,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SunnyGold,
                        contentColor = InkDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("claim_daily_button")
                ) {
                    Text(
                        text = if (state.canClaimDaily) {
                            "🎁 " + stringResource(R.string.daily_claim)
                        } else {
                            stringResource(R.string.daily_claimed_today)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyDayTile(
    dayNumber: Int,
    coins: Int,
    isCollected: Boolean,
    isToday: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            isToday -> SunnyCream
            isCollected -> Color(0xFFE7FBF4)
            else -> Color(0xFFF6F1EB)
        },
        border = BorderStroke(
            width = if (isToday) 2.dp else 1.dp,
            color = if (isToday) MiloCoral else Color.Transparent
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Day $dayNumber", style = MaterialTheme.typography.labelSmall, color = InkMuted)
            Text(text = if (isCollected) "✅" else "🪙", fontSize = 18.sp)
            Text("+$coins", style = MaterialTheme.typography.labelMedium, color = InkDark)
        }
    }
}

@Composable
fun AchievementsDialog(
    state: GameUiState,
    onClaimAchievement: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("achievements_dialog")
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "🏆 " + stringResource(R.string.achievements_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = InkDark
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_close))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 380.dp)
                ) {
                    items(GameCatalog.achievements, key = { it.id }) { def ->
                        val prog = (state.achievementProgress[def.id] ?: 0).coerceAtMost(def.target)
                        val completed = prog >= def.target
                        val claimed = def.id in state.claimedAchievementIds

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (completed && !claimed) SunnyCream else Color(0xFFF9F4EE),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                ) {
                                    Text(def.emoji, fontSize = 22.sp)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(def.title, style = MaterialTheme.typography.titleMedium, color = InkDark)
                                    Text(def.description, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { prog.toFloat() / def.target.coerceAtLeast(1) },
                                        color = if (completed) MintFresh else MiloCoral,
                                        trackColor = Color.White,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                if (completed && !claimed) {
                                    Button(
                                        onClick = { onClaimAchievement(def.id) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SunnyGold,
                                            contentColor = InkDark
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("claim_ach_${def.id}")
                                    ) {
                                        Text("+${def.rewardCoins}🪙", fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Text(
                                        text = if (claimed) "✅" else "$prog/${def.target}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
