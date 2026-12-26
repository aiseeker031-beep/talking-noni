package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shower
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.VoicePhase
import com.example.audio.VoiceUiState
import com.example.model.CharacterAnimState
import com.example.model.GameCatalog
import com.example.model.GameUiState
import com.example.model.MiniGameType
import com.example.ui.theme.BerryPink
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MiloCoral
import com.example.ui.theme.MintFresh
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.TwilightIndigo

@Composable
fun HomeVoiceAndActionsBar(
    state: GameUiState,
    voiceState: VoiceUiState,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onReplayVoice: () -> Unit,
    onDeleteVoice: () -> Unit,
    onDance: () -> Unit,
    onJump: () -> Unit,
    onPlayToy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRecording = voiceState.phase == VoicePhase.RECORDING
    val isPlaying = voiceState.phase == VoicePhase.PLAYING
    val micScale by animateFloatAsState(
        targetValue = if (isRecording) 1.12f + voiceState.amplitude * 0.14f else 1f,
        animationSpec = spring(),
        label = "micPulse"
    )
    val toyEmoji = GameCatalog.itemById(state.equippedToy)?.emoji ?: "⚽"
    val micCd = stringResource(R.string.cd_microphone)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Voice status or hint pill
        val statusText = when {
            voiceState.errorMessage != null -> voiceState.errorMessage
            isRecording -> stringResource(R.string.mic_listening, voiceState.maxSeconds - voiceState.elapsedSeconds)
            isPlaying -> stringResource(R.string.mic_repeating)
            !hasMicPermission -> stringResource(R.string.mic_permission_needed)
            else -> stringResource(R.string.action_hint_touch)
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isRecording) BerryPink else Color.White.copy(alpha = 0.88f),
            shadowElevation = 2.dp
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = if (isRecording) Color.White else InkDark,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Dance Button
            QuickActionCircle(
                emoji = if (state.animState == CharacterAnimState.DANCING) "⏹️" else "🎵",
                label = stringResource(R.string.action_dance),
                bgColor = BerryPink,
                onClick = onDance,
                testTag = "home_dance_button"
            )

            // Jump Button
            QuickActionCircle(
                emoji = "⚡",
                label = stringResource(R.string.action_jump),
                bgColor = SunnyGold,
                onClick = onJump,
                testTag = "home_jump_button"
            )

            // Central Hold-to-Talk Microphone Button
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(74.dp)
                        .scale(micScale)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                if (isRecording) listOf(BerryPink, Color(0xFFFF2E63))
                                else listOf(MiloCoral, Color(0xFFFF9248))
                            )
                        )
                        .pointerInput(hasMicPermission) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                if (!hasMicPermission) {
                                    onRequestMicPermission()
                                    waitForUpOrCancellation()
                                } else {
                                    onStartRecording()
                                    waitForUpOrCancellation()
                                    onStopRecording()
                                }
                            }
                        }
                        .semantics { contentDescription = micCd }
                        .testTag("voice_mic_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isRecording) "Release!" else stringResource(R.string.mic_hold_to_talk),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkDark,
                    fontWeight = FontWeight.Bold
                )
            }

            // Play Toy Button
            QuickActionCircle(
                emoji = toyEmoji,
                label = stringResource(R.string.action_toy),
                bgColor = SkyBlue,
                onClick = onPlayToy,
                testTag = "home_toy_button"
            )

            // Replay / Delete Voice controls (always accessible if recording saved)
            if (voiceState.hasRecording) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MintFresh,
                        shadowElevation = 4.dp
                    ) {
                        IconButton(
                            onClick = onReplayVoice,
                            modifier = Modifier.testTag("voice_replay_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Replay,
                                contentDescription = stringResource(R.string.cd_replay_voice),
                                tint = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.92f),
                        shadowElevation = 3.dp
                    ) {
                        IconButton(
                            onClick = onDeleteVoice,
                            modifier = Modifier.testTag("voice_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_voice),
                                tint = InkDark
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionCircle(
    emoji: String,
    label: String,
    bgColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = CircleShape,
            color = bgColor,
            shadowElevation = 5.dp,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .clickable { onClick() }
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = emoji, fontSize = 23.sp)
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkDark
        )
    }
}

@Composable
fun FoodKitchenTray(
    state: GameUiState,
    onFeed: (String) -> Unit,
    onOpenFoodShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = Color.White.copy(alpha = 0.95f),
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(top = 12.dp, bottom = 10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🍽️ " + stringResource(R.string.food_kitchen_hint),
                    style = MaterialTheme.typography.titleMedium,
                    color = InkDark
                )
                Button(
                    onClick = onOpenFoodShop,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SunnyGold, contentColor = InkDark),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("kitchen_buy_more_button")
                ) {
                    Text("+ Snacks", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(GameCatalog.foodItems, key = { it.id }) { food ->
                    val qty = state.foodInventory[food.id] ?: 0
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (qty > 0) Color(0xFFFFF8EE) else Color(0xFFF3ECE6),
                        border = BorderStroke(1.5.dp, if (qty > 0) MiloCoral else Color(0xFFDCD2C8)),
                        modifier = Modifier
                            .width(102.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                if (qty > 0) onFeed(food.id) else onOpenFoodShop()
                            }
                            .testTag("feed_${food.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = food.emoji, fontSize = 30.sp)
                            Text(
                                text = food.name.substringAfter(" "),
                                style = MaterialTheme.typography.labelMedium,
                                color = InkDark,
                                maxLines = 1
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (qty > 0) MiloCoral else InkMuted
                            ) {
                                Text(
                                    text = if (qty > 0) "x$qty" else "Buy",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
fun BathControlsBar(
    state: GameUiState,
    onSelectSoap: () -> Unit,
    onRinseShower: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = Color.White.copy(alpha = 0.94f),
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (state.cleanliness >= 98f && state.soapBubbles.isEmpty()) {
                    "✨ " + stringResource(R.string.bath_sparkle_clean)
                } else {
                    "🫧 " + stringResource(R.string.bath_scrub_hint)
                },
                style = MaterialTheme.typography.titleMedium,
                color = InkDark
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onSelectSoap,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.bathModeSoap) BerryPink else Color(0xFFEDE5DC),
                        contentColor = if (state.bathModeSoap) Color.White else InkDark
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("bath_soap_button")
                ) {
                    Text("🧼 " + stringResource(R.string.bath_soap_mode), style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = onRinseShower,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SkyBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("bath_rinse_button")
                ) {
                    Icon(Icons.Default.Shower, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.bath_shower_mode), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun SleepControlsBar(
    isSleeping: Boolean,
    energy: Float,
    onToggleSleep: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = if (isSleeping) Color(0xFF221D4A).copy(alpha = 0.95f) else Color.White.copy(alpha = 0.95f),
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isSleeping) {
                    "🌙 " + stringResource(R.string.sleep_dreaming_hint) + " (${energy.toInt()}%)"
                } else {
                    "😴 Ready for a cozy nap? Energy: ${energy.toInt()}%"
                },
                style = MaterialTheme.typography.titleMedium,
                color = if (isSleeping) Color.White else InkDark
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onToggleSleep,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSleeping) SunnyGold else TwilightIndigo,
                    contentColor = if (isSleeping) InkDark else Color.White
                ),
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("sleep_toggle_button")
            ) {
                Icon(
                    imageVector = if (isSleeping) Icons.Default.WbSunny else Icons.Default.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSleeping) {
                        stringResource(R.string.sleep_wake_up)
                    } else {
                        stringResource(R.string.sleep_turn_off_lamp)
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
fun PlayArcadeDrawer(
    onLaunchGame: (MiniGameType) -> Unit,
    modifier: Modifier = Modifier
) {
    val games = listOf(
        Triple(MiniGameType.SNACK_CATCH, "🍕", Pair(stringResource(R.string.minigame_catch_title), MiloCoral)),
        Triple(MiniGameType.BUBBLE_POP, "🫧", Pair(stringResource(R.string.minigame_bubble_title), SkyBlue)),
        Triple(MiniGameType.DANCE_PARTY, "🎵", Pair(stringResource(R.string.minigame_dance_title), BerryPink))
    )

    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = Color.White.copy(alpha = 0.96f),
        shadowElevation = 12.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "🎮 " + stringResource(R.string.play_title),
                style = MaterialTheme.typography.titleLarge,
                color = InkDark,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                games.forEach { (type, emoji, pair) ->
                    val (title, color) = pair
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = color.copy(alpha = 0.14f),
                        border = BorderStroke(1.5.dp, color),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onLaunchGame(type) }
                            .testTag("launch_${type.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = emoji, fontSize = 30.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = InkDark,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = color
                            ) {
                                Text(
                                    text = stringResource(R.string.minigame_start),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
