package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.VoicePhase
import com.example.model.GameRoom
import com.example.model.GameUiState
import com.example.model.ShopCategory
import com.example.ui.components.AchievementsDialog
import com.example.ui.components.BathControlsBar
import com.example.ui.components.DailyRewardDialog
import com.example.ui.components.FoodKitchenTray
import com.example.ui.components.HomeVoiceAndActionsBar
import com.example.ui.components.MiloCharacterStage
import com.example.ui.components.PlayArcadeDrawer
import com.example.ui.components.RoomEnvironmentStage
import com.example.ui.components.SettingsDialog
import com.example.ui.components.ShopDrawerPanel
import com.example.ui.components.SleepControlsBar
import com.example.ui.minigames.MiniGameContainer
import com.example.ui.theme.BerryPink
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MiloCoral
import com.example.ui.theme.MintFresh
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.StatCleanColor
import com.example.ui.theme.StatEnergyColor
import com.example.ui.theme.StatHappyColor
import com.example.ui.theme.StatHungerColor
import com.example.ui.theme.StatLowAlertColor
import com.example.ui.theme.SunnyGold
import com.example.viewmodel.TalkingMiloViewModel

@Composable
fun TalkingMiloApp(viewModel: TalkingMiloViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var micDeniedMessage by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        micDeniedMessage = !granted
    }

    // Back button returns to Home from secondary rooms
    BackHandler(enabled = state.currentRoom != GameRoom.HOME && state.activeMiniGame == null) {
        viewModel.selectRoom(GameRoom.HOME)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (state.activeMiniGame != null) {
            val activeType = state.activeMiniGame!!
            MiniGameContainer(
                type = activeType,
                gameState = state,
                soundEngine = viewModel.soundEngine,
                onFinish = { score -> viewModel.finishMiniGame(activeType, score) },
                onExit = { viewModel.exitMiniGame() },
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            )
        } else {
            // 1. Full-bleed 2.5D Room Environment Backdrop
            RoomEnvironmentStage(
                room = state.currentRoom,
                themeId = state.activeRoomTheme,
                equippedFurnitureId = state.equippedFurniture,
                isSleeping = state.isSleeping,
                lampOn = state.lampOn,
                animState = state.animState,
                isRinsingWater = state.isRinsingWater,
                onInteractFurniture = { viewModel.onInteractFurniture() },
                onToggleLamp = { viewModel.toggleSleep() },
                modifier = Modifier.fillMaxSize()
            )

            // 2. Main Foreground Layout (Top HUD + Center Custom Character + Contextual Controls + Bottom Nav)
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GameTopHud(
                    state = state,
                    onOpenDaily = { viewModel.setShowDaily(true) },
                    onOpenAchievements = { viewModel.setShowAchievements(true) },
                    onOpenSettings = { viewModel.setShowSettings(true) },
                    onTapStatRoom = { room -> viewModel.selectRoom(room) },
                    modifier = Modifier
                        .statusBarsPadding()
                        .widthIn(max = 600.dp)
                )

                // Banner notification (shop purchase, mic denied, low coins)
                val topBanner = state.bannerMessage
                    ?: if (micDeniedMessage) stringResource(R.string.mic_permission_denied) else null
                AnimatedVisibility(
                    visible = topBanner != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    if (topBanner != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = InkDark.copy(alpha = 0.88f),
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .clickable {
                                    micDeniedMessage = false
                                    viewModel.dismissBanner()
                                }
                        ) {
                            Text(
                                text = topBanner,
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Central Animated Custom Character Stage
                MiloCharacterStage(
                    config = state.characterConfig,
                    animState = state.animState,
                    mood = state.mood,
                    growthStage = state.growthStage,
                    isBlinking = state.isBlinking,
                    voiceAmplitude = voiceState.amplitude,
                    isListening = voiceState.phase == VoicePhase.RECORDING,
                    characterTiltX = state.characterTiltX,
                    characterNudgeX = state.characterNudgeX,
                    equippedHat = state.equippedHat,
                    equippedGlasses = state.equippedGlasses,
                    equippedClothes = state.equippedClothes,
                    equippedAccessory = state.equippedAccessory,
                    equippedToy = state.equippedToy,
                    activeFoodEmoji = state.activeFoodEmoji,
                    soapBubbles = if (state.currentRoom == GameRoom.BATH) state.soapBubbles else emptyList(),
                    floatingFeedbacks = state.floatingFeedbacks,
                    onTapZone = { zone -> viewModel.onTapCharacter(zone) },
                    onDoubleTap = { viewModel.onDoubleTapCharacter() },
                    onLongPress = { viewModel.onLongPressCharacter() },
                    onDrag = { dx, dy, nx, ny -> viewModel.onDragCharacter(dx, dy, nx, ny) },
                    onDragEnd = { viewModel.onDragRelease() },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )

                // Contextual Controls Panel per Active Room
                when (state.currentRoom) {
                    GameRoom.HOME -> HomeVoiceAndActionsBar(
                        state = state,
                        voiceState = voiceState,
                        hasMicPermission = hasMicPermission,
                        onRequestMicPermission = {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onStartRecording = { viewModel.startVoiceRecording() },
                        onStopRecording = { viewModel.stopVoiceRecording() },
                        onReplayVoice = { viewModel.replayVoice() },
                        onDeleteVoice = { viewModel.deleteVoiceRecording() },
                        onDance = { viewModel.triggerDancePartyBurst() },
                        onJump = { viewModel.triggerJumpAction() },
                        onPlayToy = { viewModel.triggerPlayWithToy() }
                    )
                    GameRoom.FOOD -> FoodKitchenTray(
                        state = state,
                        onFeed = { viewModel.feedFood(it) },
                        onOpenFoodShop = {
                            viewModel.selectShopCategory(ShopCategory.FOOD)
                            viewModel.selectRoom(GameRoom.SHOP)
                        }
                    )
                    GameRoom.BATH -> BathControlsBar(
                        state = state,
                        onSelectSoap = { viewModel.setBathModeSoap(true) },
                        onRinseShower = { viewModel.rinseShower() }
                    )
                    GameRoom.SLEEP -> SleepControlsBar(
                        isSleeping = state.isSleeping,
                        energy = state.energy,
                        onToggleSleep = { viewModel.toggleSleep() }
                    )
                    GameRoom.PLAY -> PlayArcadeDrawer(
                        onLaunchGame = { viewModel.startMiniGame(it) }
                    )
                    GameRoom.SHOP -> ShopDrawerPanel(
                        state = state,
                        onSelectCategory = { viewModel.selectShopCategory(it) },
                        onItemAction = { viewModel.buyOrEquipItem(it) }
                    )
                }

                // Bottom Navigation Bar with full safe-area navigationBarsPadding
                GameBottomNavBar(
                    currentRoom = state.currentRoom,
                    onSelectRoom = { viewModel.selectRoom(it) }
                )
            }
        }

        // Modal Dialogs
        if (state.showSettingsDialog) {
            SettingsDialog(
                state = state,
                onToggleSound = { viewModel.toggleSound(it) },
                onToggleMusic = { viewModel.toggleMusic(it) },
                onToggleVibration = { viewModel.toggleVibration(it) },
                onChangePitch = { viewModel.updateVoicePitch(it) },
                onDismiss = { viewModel.setShowSettings(false) }
            )
        }
        if (state.showDailyDialog) {
            DailyRewardDialog(
                state = state,
                onClaim = { viewModel.claimDailyReward() },
                onDismiss = { viewModel.setShowDaily(false) }
            )
        }
        if (state.showAchievementsDialog) {
            AchievementsDialog(
                state = state,
                onClaimAchievement = { viewModel.claimAchievement(it) },
                onDismiss = { viewModel.setShowAchievements(false) }
            )
        }
    }
}

@Composable
private fun GameTopHud(
    state: GameUiState,
    onOpenDaily: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit,
    onTapStatRoom: (GameRoom) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top Row: Level + Coins + Utility Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Level & XP Progress Pill
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White.copy(alpha = 0.92f),
                shadowElevation = 4.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MiloCoral)
                    ) {
                        Text(
                            text = "${state.level}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = state.growthStage.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = InkDark
                        )
                        LinearProgressIndicator(
                            progress = { state.xpProgress },
                            color = SunnyGold,
                            trackColor = Color(0xFFEDE2D6),
                            modifier = Modifier
                                .width(64.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }

            // Coins Pill
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFFFFF5D6),
                shadowElevation = 4.dp,
                modifier = Modifier.testTag("coins_balance_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(text = "🪙", fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${state.coins}",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Daily Gift, Achievements, Settings buttons (full 48dp IconButtons!)
            Row(verticalAlignment = Alignment.CenterVertically) {
                HudIconWithBadge(
                    icon = Icons.Default.CardGiftcard,
                    contentDesc = stringResource(R.string.cd_daily_reward),
                    tint = MiloCoral,
                    showBadge = state.canClaimDaily,
                    onClick = onOpenDaily,
                    testTag = "top_daily_button"
                )
                HudIconWithBadge(
                    icon = Icons.Default.EmojiEvents,
                    contentDesc = stringResource(R.string.cd_achievements),
                    tint = SunnyGold,
                    showBadge = state.unclaimedAchievementsCount > 0,
                    onClick = onOpenAchievements,
                    testTag = "top_achievements_button"
                )
                HudIconWithBadge(
                    icon = Icons.Default.Settings,
                    contentDesc = stringResource(R.string.cd_settings),
                    tint = InkDark,
                    showBadge = false,
                    onClick = onOpenSettings,
                    testTag = "top_settings_button"
                )
            }
        }

        // Second Row: 4 Pet Needs Meters + Mood Pill
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White.copy(alpha = 0.88f),
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatMiniMeter(
                    emoji = "🍎",
                    value = state.hunger,
                    color = StatHungerColor,
                    onClick = { onTapStatRoom(GameRoom.FOOD) },
                    modifier = Modifier.weight(1f)
                )
                StatMiniMeter(
                    emoji = "💖",
                    value = state.happiness,
                    color = StatHappyColor,
                    onClick = { onTapStatRoom(GameRoom.PLAY) },
                    modifier = Modifier.weight(1f)
                )
                StatMiniMeter(
                    emoji = "⚡",
                    value = state.energy,
                    color = StatEnergyColor,
                    onClick = { onTapStatRoom(GameRoom.SLEEP) },
                    modifier = Modifier.weight(1f)
                )
                StatMiniMeter(
                    emoji = "🫧",
                    value = state.cleanliness,
                    color = StatCleanColor,
                    onClick = { onTapStatRoom(GameRoom.BATH) },
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFF2DF)
                ) {
                    Text(
                        text = state.mood.emoji,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HudIconWithBadge(
    icon: ImageVector,
    contentDesc: String,
    tint: Color,
    showBadge: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Box(contentAlignment = Alignment.TopEnd) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.92f),
                shadowElevation = 3.dp,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDesc,
                        tint = tint,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
        if (showBadge) {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp, end = 8.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(BerryPink)
            )
        }
    }
}

@Composable
private fun StatMiniMeter(
    emoji: String,
    value: Float,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barColor = if (value < 28f) StatLowAlertColor else color
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = emoji, fontSize = 12.sp)
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "${value.toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = if (value < 28f) StatLowAlertColor else InkDark
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            color = barColor,
            trackColor = Color(0xFFECE2D8),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun GameBottomNavBar(
    currentRoom: GameRoom,
    onSelectRoom: (GameRoom) -> Unit
) {
    val navItems = listOf(
        Triple(GameRoom.HOME, Icons.Default.Home, Pair(stringResource(R.string.nav_home), MiloCoral)),
        Triple(GameRoom.FOOD, Icons.Default.Restaurant, Pair(stringResource(R.string.nav_food), Color(0xFFFF7A2F))),
        Triple(GameRoom.BATH, Icons.Default.Bathtub, Pair(stringResource(R.string.nav_bath), SkyBlue)),
        Triple(GameRoom.SLEEP, Icons.Default.Bedtime, Pair(stringResource(R.string.nav_sleep), Color(0xFF7B61FF))),
        Triple(GameRoom.PLAY, Icons.Default.SportsEsports, Pair(stringResource(R.string.nav_play), BerryPink)),
        Triple(GameRoom.SHOP, Icons.Default.ShoppingBag, Pair(stringResource(R.string.nav_shop), MintFresh))
    )

    Surface(
        color = Color.White.copy(alpha = 0.97f),
        shadowElevation = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            navItems.forEach { (room, icon, pair) ->
                val (label, accent) = pair
                val selected = room == currentRoom
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onSelectRoom(room) }
                        .testTag("nav_${room.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) accent else InkMuted,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) accent else InkMuted,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
