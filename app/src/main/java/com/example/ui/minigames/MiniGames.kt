package com.example.ui.minigames

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.GameSfx
import com.example.audio.SoundEffectsEngine
import com.example.model.CharacterAnimState
import com.example.model.GameUiState
import com.example.model.MiniGameType
import com.example.model.PetMood
import com.example.ui.components.MiloAvatarView
import com.example.ui.theme.BerryPink
import com.example.ui.theme.InkDark
import com.example.ui.theme.MiloCoral
import com.example.ui.theme.MintFresh
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.TwilightDeep
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun MiniGameContainer(
    type: MiniGameType,
    gameState: GameUiState,
    soundEngine: SoundEffectsEngine,
    onFinish: (score: Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onExit() }

    when (type) {
        MiniGameType.SNACK_CATCH -> SnackCatchMiniGame(
            gameState = gameState,
            soundEngine = soundEngine,
            onFinish = onFinish,
            onExit = onExit,
            modifier = modifier
        )
        MiniGameType.BUBBLE_POP -> BubblePopMiniGame(
            soundEngine = soundEngine,
            onFinish = onFinish,
            onExit = onExit,
            modifier = modifier
        )
        MiniGameType.DANCE_PARTY -> DancePartyMiniGame(
            gameState = gameState,
            soundEngine = soundEngine,
            onFinish = onFinish,
            onExit = onExit,
            modifier = modifier
        )
    }
}

private data class FallingItem(
    val id: Long,
    val emoji: String,
    val xFrac: Float,
    val yFrac: Float,
    val speed: Float,
    val points: Int,
    val isBad: Boolean
)

@Composable
private fun SnackCatchMiniGame(
    gameState: GameUiState,
    soundEngine: SoundEffectsEngine,
    onFinish: (Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var score by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(30) }
    var isFinished by remember { mutableStateOf(false) }
    var runKey by remember { mutableIntStateOf(0) }
    var playerX by remember { mutableFloatStateOf(0.5f) }
    var walkVelocity by remember { mutableFloatStateOf(0f) }
    val items = remember { mutableStateListOf<FallingItem>() }
    var nextId by remember { mutableStateOf(1L) }

    val infinite = rememberInfiniteTransition(label = "catchRig")
    val runPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Restart),
        label = "runPhase"
    )

    LaunchedEffect(runKey) {
        score = 0
        timeLeft = 30
        isFinished = false
        playerX = 0.5f
        items.clear()

        var ticks = 0
        val treats = listOf(
            Triple("🍎", 12, false),
            Triple("🍕", 18, false),
            Triple("🧁", 15, false),
            Triple("🪙", 25, false),
            Triple("⭐", 30, false),
            Triple("🥾", -15, true)
        )

        while (timeLeft > 0) {
            delay(33L) // ~30 fps deterministic loop
            ticks++
            if (ticks % 30 == 0) {
                timeLeft--
            }
            if (ticks % 16 == 0 && items.size < 8) {
                val pick = treats[Random.nextInt(treats.size)]
                items.add(
                    FallingItem(
                        id = nextId++,
                        emoji = pick.first,
                        xFrac = Random.nextFloat() * 0.80f + 0.10f,
                        yFrac = -0.05f,
                        speed = Random.nextFloat() * 0.012f + 0.015f,
                        points = pick.second,
                        isBad = pick.third
                    )
                )
            }

            val toRemove = mutableListOf<Long>()
            for (i in items.indices) {
                val cur = items[i]
                val nextY = cur.yFrac + cur.speed
                if (nextY in 0.72f..0.90f && abs(cur.xFrac - playerX) < 0.14f) {
                    score = (score + cur.points).coerceAtLeast(0)
                    soundEngine.play(if (cur.isBad) GameSfx.ERROR_BUZZ else if (cur.points >= 25) GameSfx.COIN_DING else GameSfx.EAT_CRUNCH)
                    soundEngine.vibrate(if (cur.isBad) 35L else 16L, 90)
                    toRemove.add(cur.id)
                } else if (nextY > 1.05f) {
                    toRemove.add(cur.id)
                } else {
                    items[i] = cur.copy(yFrac = nextY)
                }
            }
            if (toRemove.isNotEmpty()) {
                items.removeAll { it.id in toRemove }
            }
        }
        isFinished = true
        onFinish(score)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF4CC9F0), Color(0xFFFFF4DC)))
            )
            .pointerInput(isFinished) {
                if (!isFinished) {
                    detectDragGestures(
                        onDragEnd = { walkVelocity = 0f },
                        onDragCancel = { walkVelocity = 0f }
                    ) { change, dragAmount ->
                        change.consume()
                        playerX = (change.position.x / size.width).coerceIn(0.10f, 0.90f)
                        walkVelocity = (dragAmount.x / 18f).coerceIn(-1.2f, 1.2f)
                    }
                }
            }
            .pointerInput(isFinished) {
                if (!isFinished) {
                    detectTapGestures { offset ->
                        val nextX = (offset.x / size.width).coerceIn(0.10f, 0.90f)
                        walkVelocity = ((nextX - playerX) * 4f).coerceIn(-1f, 1f)
                        playerX = nextX
                    }
                }
            }
            .testTag("minigame_snack_catch")
    ) {
        val maxW = constraints.maxWidth
        val maxH = constraints.maxHeight

        // Falling treats
        items.forEach { item ->
            Text(
                text = item.emoji,
                fontSize = 36.sp,
                modifier = Modifier.offset {
                    IntOffset(
                        x = (item.xFrac * maxW - 42).roundToInt(),
                        y = (item.yFrac * maxH - 42).roundToInt()
                    )
                }
            )
        }

        // Seamless intact Milo catching snacks with equipped wearables
        Box(
            modifier = Modifier
                .size(width = 112.dp, height = 160.dp)
                .offset {
                    IntOffset(
                        x = (playerX * maxW - 150).roundToInt(),
                        y = (maxH * 0.69f).roundToInt()
                    )
                }
        ) {
            MiloAvatarView(
                animState = CharacterAnimState.SMILE,
                mood = PetMood.ECSTATIC,
                isBlinking = false,
                voiceAmplitude = 0f,
                isListening = false,
                tiltX = walkVelocity * 11f,
                nudgeX = 0f,
                breathePhase = runPhase,
                livelyPhase = runPhase,
                jumpCycle = 0f,
                equippedHat = gameState.equippedHat,
                equippedGlasses = gameState.equippedGlasses,
                equippedClothes = gameState.equippedClothes,
                equippedAccessory = gameState.equippedAccessory,
                modifier = Modifier.fillMaxSize()
            )
        }

        MiniGameTopHud(
            title = stringResource(R.string.minigame_catch_title),
            score = score,
            timeLeft = timeLeft,
            onExit = onExit,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        if (!isFinished) {
            Text(
                text = "Slide left or right to catch snacks! Avoid 🥾",
                color = InkDark.copy(alpha = 0.78f),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
            )
        }

        if (isFinished) {
            MiniGameSummaryCard(
                score = score,
                onPlayAgain = { runKey++ },
                onBack = onExit,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

private data class PopBubble(
    val id: Long,
    val xFrac: Float,
    val yFrac: Float,
    val speed: Float,
    val radiusDp: Float,
    val isGold: Boolean,
    val color: Color
)

@Composable
private fun BubblePopMiniGame(
    soundEngine: SoundEffectsEngine,
    onFinish: (Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var score by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(25) }
    var isFinished by remember { mutableStateOf(false) }
    var runKey by remember { mutableIntStateOf(0) }
    val bubbles = remember { mutableStateListOf<PopBubble>() }
    var nextId by remember { mutableStateOf(1L) }

    val bubbleColors = remember {
        listOf(SkyBlue, BerryPink, MintFresh, Color(0xFF9B5DE5), MiloCoral)
    }

    LaunchedEffect(runKey) {
        score = 0
        timeLeft = 25
        isFinished = false
        bubbles.clear()

        var ticks = 0
        while (timeLeft > 0) {
            delay(33L)
            ticks++
            if (ticks % 30 == 0) timeLeft--
            if (ticks % 12 == 0 && bubbles.size < 10) {
                val isGold = Random.nextFloat() < 0.22f
                bubbles.add(
                    PopBubble(
                        id = nextId++,
                        xFrac = Random.nextFloat() * 0.76f + 0.12f,
                        yFrac = 1.05f,
                        speed = Random.nextFloat() * 0.008f + 0.009f,
                        radiusDp = if (isGold) 32f else Random.nextFloat() * 14f + 26f,
                        isGold = isGold,
                        color = if (isGold) SunnyGold else bubbleColors[Random.nextInt(bubbleColors.size)]
                    )
                )
            }
            val escaped = mutableListOf<Long>()
            for (i in bubbles.indices) {
                val b = bubbles[i]
                val ny = b.yFrac - b.speed
                if (ny < -0.10f) escaped.add(b.id) else bubbles[i] = b.copy(yFrac = ny)
            }
            if (escaped.isNotEmpty()) bubbles.removeAll { it.id in escaped }
        }
        isFinished = true
        onFinish(score)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1D2B64), Color(0xFF3E92CC)))
            )
            .testTag("minigame_bubble_pop")
    ) {
        val maxW = constraints.maxWidth
        val maxH = constraints.maxHeight

        bubbles.forEach { b ->
            val diameter = (b.radiusDp * 2).dp
            Surface(
                shape = CircleShape,
                color = b.color.copy(alpha = 0.72f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (b.xFrac * maxW - b.radiusDp * 2.2f).roundToInt(),
                            y = (b.yFrac * maxH - b.radiusDp * 2.2f).roundToInt()
                        )
                    }
                    .size(diameter.coerceAtLeast(52.dp))
                    .clip(CircleShape)
                    .clickable(enabled = !isFinished) {
                        bubbles.removeAll { it.id == b.id }
                        score += if (b.isGold) 25 else 12
                        soundEngine.play(if (b.isGold) GameSfx.COIN_DING else GameSfx.BUBBLE_POP)
                        soundEngine.vibrate(15L, 75)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (b.isGold) "🪙" else "🫧",
                        fontSize = if (b.isGold) 26.sp else 24.sp
                    )
                }
            }
        }

        MiniGameTopHud(
            title = stringResource(R.string.minigame_bubble_title),
            score = score,
            timeLeft = timeLeft,
            onExit = onExit,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        if (isFinished) {
            MiniGameSummaryCard(
                score = score,
                onPlayAgain = { runKey++ },
                onBack = onExit,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun DancePartyMiniGame(
    gameState: GameUiState,
    soundEngine: SoundEffectsEngine,
    onFinish: (Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(25) }
    var activePad by remember { mutableIntStateOf(0) }
    var miloPoseTilt by remember { mutableFloatStateOf(0f) }
    var isFinished by remember { mutableStateOf(false) }
    var runKey by remember { mutableIntStateOf(0) }

    val infinite = rememberInfiniteTransition(label = "danceRig")
    val dancePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(440, easing = LinearEasing), RepeatMode.Restart),
        label = "dancePhase"
    )

    LaunchedEffect(runKey) {
        score = 0
        streak = 0
        timeLeft = 25
        isFinished = false
        activePad = Random.nextInt(4)
        soundEngine.startDanceMusic()

        var ticks = 0
        while (timeLeft > 0) {
            delay(100L)
            ticks++
            if (ticks % 10 == 0) timeLeft--
            if (ticks % 11 == 0) {
                activePad = Random.nextInt(4)
            }
        }
        soundEngine.stopDanceMusic()
        isFinished = true
        onFinish(score)
    }

    val pads = listOf(
        Triple("⬅️", MiloCoral, GameSfx.DANCE_NOTE_1),
        Triple("⬆️", SkyBlue, GameSfx.DANCE_NOTE_2),
        Triple("⬇️", MintFresh, GameSfx.DANCE_NOTE_3),
        Triple("➡️", BerryPink, GameSfx.DANCE_NOTE_4)
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(TwilightDeep, Color(0xFF471C7A), Color(0xFF241142)))
            )
            .testTag("minigame_dance_party")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = BerryPink.copy(alpha = 0.16f),
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.25f, size.height * 0.35f)
            )
            drawCircle(
                color = SkyBlue.copy(alpha = 0.16f),
                radius = size.minDimension * 0.38f,
                center = Offset(size.width * 0.78f, size.height * 0.42f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 72.dp, bottom = 24.dp, start = 18.dp, end = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.16f)
            ) {
                Text(
                    text = if (streak >= 3) "🔥 Combo x$streak! Tap the glowing pad!" else "Tap the glowing dance pad!",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            // Intact dancing Milo with equipped wearables
            Box(modifier = Modifier.size(width = 180.dp, height = 245.dp)) {
                MiloAvatarView(
                    animState = CharacterAnimState.DANCING,
                    mood = PetMood.ECSTATIC,
                    isBlinking = false,
                    voiceAmplitude = 0f,
                    isListening = false,
                    tiltX = miloPoseTilt,
                    nudgeX = 0f,
                    breathePhase = dancePhase,
                    livelyPhase = dancePhase,
                    jumpCycle = 0f,
                    equippedHat = gameState.equippedHat,
                    equippedGlasses = gameState.equippedGlasses,
                    equippedClothes = gameState.equippedClothes,
                    equippedAccessory = gameState.equippedAccessory,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pads.forEachIndexed { idx, (emoji, color, sfx) ->
                    val isLit = idx == activePad && !isFinished
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (isLit) color else color.copy(alpha = 0.24f),
                        shadowElevation = if (isLit) 12.dp else 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(78.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(enabled = !isFinished) {
                                if (idx == activePad) {
                                    streak++
                                    score += 14 + (streak.coerceAtMost(6) * 2)
                                    miloPoseTilt = listOf(-14f, 14f, -9f, 9f)[idx]
                                    soundEngine.play(sfx)
                                    soundEngine.vibrate(18L, 100)
                                    activePad = (activePad + Random.nextInt(1, 4)) % 4
                                } else {
                                    streak = 0
                                    soundEngine.play(GameSfx.ERROR_BUZZ)
                                    soundEngine.vibrate(30L, 60)
                                }
                            }
                            .testTag("dance_pad_$idx")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = emoji, fontSize = if (isLit) 34.sp else 26.sp)
                        }
                    }
                }
            }
        }

        MiniGameTopHud(
            title = stringResource(R.string.minigame_dance_title),
            score = score,
            timeLeft = timeLeft,
            onExit = onExit,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        if (isFinished) {
            MiniGameSummaryCard(
                score = score,
                onPlayAgain = { runKey++ },
                onBack = onExit,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun MiniGameTopHud(
    title: String,
    score: Int,
    timeLeft: Int,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.92f),
            shadowElevation = 4.dp
        ) {
            IconButton(
                onClick = onExit,
                modifier = Modifier.testTag("minigame_exit_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.minigame_back),
                    tint = InkDark
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White.copy(alpha = 0.92f),
            shadowElevation = 4.dp
        ) {
            Text(
                text = "$title  •  ${stringResource(R.string.minigame_score_format, score)}",
                style = MaterialTheme.typography.labelLarge,
                color = InkDark,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (timeLeft <= 6) BerryPink else SunnyGold,
            shadowElevation = 4.dp
        ) {
            Text(
                text = stringResource(R.string.minigame_time_format, timeLeft),
                style = MaterialTheme.typography.labelLarge,
                color = if (timeLeft <= 6) Color.White else InkDark,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun MiniGameSummaryCard(
    score: Int,
    onPlayAgain: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coinsEarned = (score / 4).coerceIn(10, 120)
    val xpEarned = (score / 3).coerceIn(12, 95)

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
        shadowElevation = 14.dp,
        modifier = modifier
            .padding(24.dp)
            .widthIn(max = 360.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "🎉", fontSize = 46.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.minigame_game_over),
                style = MaterialTheme.typography.headlineMedium,
                color = InkDark
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.minigame_score_format, score),
                style = MaterialTheme.typography.titleLarge,
                color = MiloCoral
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SunnyGold.copy(alpha = 0.22f)
            ) {
                Text(
                    text = "🪙 " + stringResource(R.string.minigame_coins_earned, coinsEarned, xpEarned),
                    style = MaterialTheme.typography.titleMedium,
                    color = InkDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("minigame_summary_back")
                ) {
                    Text(stringResource(R.string.minigame_back), fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onPlayAgain,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MiloCoral),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("minigame_summary_replay")
                ) {
                    Text(stringResource(R.string.minigame_play_again), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
