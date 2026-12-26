package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CharacterAnimState
import com.example.model.CharacterConfig
import com.example.model.FloatingFeedback
import com.example.model.GameCatalog
import com.example.model.GrowthStage
import com.example.model.PetMood
import com.example.model.SoapBubble
import com.example.model.TouchZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Reusable intact full-body character renderer with grounded 2.5D motion,
 * synchronized facial expressions, and locked wearables.
 * Used in both the main room stage and mini-games.
 */
@Composable
fun MiloAvatarView(
    config: CharacterConfig = CharacterConfig(),
    animState: CharacterAnimState,
    mood: PetMood,
    isBlinking: Boolean,
    voiceAmplitude: Float,
    isListening: Boolean,
    tiltX: Float,
    nudgeX: Float,
    breathePhase: Float,
    livelyPhase: Float,
    jumpCycle: Float,
    equippedHat: String?,
    equippedGlasses: String?,
    equippedClothes: String,
    equippedAccessory: String?,
    soapBubbles: List<SoapBubble> = emptyList(),
    modifier: Modifier = Modifier
) {
    val smoothMouthOpen by animateFloatAsState(
        targetValue = when (animState) {
            CharacterAnimState.TALKING -> voiceAmplitude.coerceIn(0.16f, 1f)
            CharacterAnimState.LAUGH -> 0.62f + 0.30f * abs(sin(livelyPhase))
            CharacterAnimState.EATING -> 0.24f + 0.64f * abs(sin(livelyPhase * 1.1f))
            CharacterAnimState.SURPRISED -> 0.82f
            else -> 0f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mouthOpen"
    )

    val smoothTilt by animateFloatAsState(
        targetValue = tiltX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "smoothTilt"
    )
    val smoothNudge by animateFloatAsState(
        targetValue = nudgeX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "smoothNudge"
    )

    // Natural grounded 2.5D squash-and-stretch with feet anchored at TransformOrigin(0.5f, 0.96f)
    val breatheScaleY = 1f + sin(breathePhase) * if (animState == CharacterAnimState.SLEEPING) 0.014f else 0.018f
    val breatheScaleX = 1f - sin(breathePhase) * 0.008f

    var scaleX = breatheScaleX
    var scaleY = breatheScaleY
    var translateY = 0f
    var translateX = smoothNudge
    var rotZ = smoothTilt * 0.42f
    var rotY = smoothTilt * 0.95f

    when (animState) {
        CharacterAnimState.LAUGH -> {
            translateY = -abs(sin(livelyPhase)) * 16f
            rotZ += sin(livelyPhase) * 5.2f
            scaleX *= 1.028f
            scaleY *= 0.978f
        }
        CharacterAnimState.DANCING -> {
            translateX += sin(livelyPhase) * 24f
            translateY = -abs(cos(livelyPhase)) * 22f
            rotZ += sin(livelyPhase) * 8.0f
            rotY += cos(livelyPhase) * 14f
        }
        CharacterAnimState.JUMPING -> {
            translateY = -jumpCycle * 88f
            scaleY *= 1f + jumpCycle * 0.055f
            scaleX *= 1f - jumpCycle * 0.038f
            rotZ += (jumpCycle - 0.5f) * 7f
        }
        CharacterAnimState.TALKING -> {
            translateY = -smoothMouthOpen * 9f
            rotZ += sin(livelyPhase * 0.5f) * (2.2f + smoothMouthOpen * 3.8f)
            scaleY *= 1f + smoothMouthOpen * 0.022f
        }
        CharacterAnimState.SURPRISED -> {
            translateY = -16f
            scaleX *= 0.94f
            scaleY *= 1.065f
        }
        CharacterAnimState.SMILE -> {
            translateY = -abs(sin(breathePhase)) * 7f
            rotZ += sin(breathePhase) * 3.2f
        }
        CharacterAnimState.EATING -> {
            translateY = -abs(sin(livelyPhase)) * 6f
            scaleX *= 1f + abs(sin(livelyPhase)) * 0.025f
        }
        CharacterAnimState.PLAYING_TOY -> {
            translateY = -abs(sin(livelyPhase)) * 15f
            rotZ += sin(livelyPhase) * 5.5f
        }
        CharacterAnimState.SLEEPING -> {
            translateY = 10f
            rotZ = -4.2f + sin(breathePhase) * 1.1f
        }
        CharacterAnimState.BATHING -> {
            rotZ += sin(livelyPhase) * 4.2f
        }
        else -> {
            if (isListening) {
                rotZ += -4.5f
                scaleX *= 1.02f
                scaleY *= 1.02f
            }
        }
    }

    val density = LocalDensity.current

    Box(
        modifier = modifier.graphicsLayer {
            this.transformOrigin = TransformOrigin(0.5f, 0.96f)
            this.scaleX = scaleX
            this.scaleY = scaleY
            this.translationX = translateX
            this.translationY = translateY
            this.rotationZ = rotZ
            this.rotationY = rotY
            this.cameraDistance = 14f * density.density
        },
        contentAlignment = Alignment.Center
    ) {
        // Back wearables (Hero cape & Sparkle wings) behind intact Milo
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (equippedClothes == "clothes_hero") {
                drawHeroCapeBehind(breathePhase)
            }
            if (equippedAccessory == "acc_wings") {
                drawSparkleWingsBehind(livelyPhase)
            }
        }

        // Seamless intact original custom character image
        Image(
            painter = painterResource(id = config.drawableResId),
            contentDescription = stringResource(R.string.cd_milo_character),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(config.aspectRatio)
        )

        // Exact-aspect-ratio overlay for facial animations, locked wearables, and soap bubbles
        Canvas(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(config.aspectRatio)
        ) {
            val w = size.width
            val h = size.height

            drawFaceEyesOverlay(w, h, config, animState, mood, isBlinking)

            if (animState == CharacterAnimState.SMILE ||
                animState == CharacterAnimState.LAUGH ||
                animState == CharacterAnimState.DANCING ||
                mood == PetMood.ECSTATIC
            ) {
                drawCircle(
                    color = Color(0xFFFF6B8B).copy(alpha = 0.28f),
                    radius = w * 0.075f,
                    center = Offset(w * config.cheekLeftAnchor.x, h * config.cheekLeftAnchor.y)
                )
                drawCircle(
                    color = Color(0xFFFF6B8B).copy(alpha = 0.28f),
                    radius = w * 0.075f,
                    center = Offset(w * config.cheekRightAnchor.x, h * config.cheekRightAnchor.y)
                )
            }

            drawExpressiveMouthOverlay(w, h, config, animState, mood, smoothMouthOpen)
            drawClothesOverlay(w, h, config, equippedClothes)
            drawAccessoryOverlay(w, h, config, equippedAccessory)
            drawGlassesOverlay(w, h, config, equippedGlasses)
            drawHatOverlay(w, h, config, equippedHat)

            if (mood == PetMood.MESSY && soapBubbles.isEmpty()) {
                drawCircle(Color(0xFF7F5539).copy(alpha = 0.36f), w * 0.045f, Offset(w * 0.56f, h * 0.44f))
                drawCircle(Color(0xFF7F5539).copy(alpha = 0.28f), w * 0.032f, Offset(w * 0.38f, h * 0.52f))
            }

            soapBubbles.forEach { b ->
                val bx = w * b.xFrac
                val by = h * b.yFrac + sin(breathePhase + b.id) * 3f
                val br = b.radiusDp.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.85f),
                            Color(0xFFB3F0FF).copy(alpha = 0.62f),
                            Color(0xFF72D6FF).copy(alpha = 0.35f)
                        ),
                        center = Offset(bx - br * 0.28f, by - br * 0.28f),
                        radius = br
                    ),
                    radius = br,
                    center = Offset(bx, by)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.82f),
                    radius = br * 0.26f,
                    center = Offset(bx - br * 0.32f, by - br * 0.32f)
                )
            }
        }
    }
}

@Composable
fun MiloCharacterStage(
    config: CharacterConfig,
    animState: CharacterAnimState,
    mood: PetMood,
    growthStage: GrowthStage,
    isBlinking: Boolean,
    voiceAmplitude: Float,
    isListening: Boolean,
    characterTiltX: Float,
    characterNudgeX: Float,
    equippedHat: String?,
    equippedGlasses: String?,
    equippedClothes: String,
    equippedAccessory: String?,
    equippedToy: String,
    activeFoodEmoji: String?,
    soapBubbles: List<SoapBubble>,
    floatingFeedbacks: List<FloatingFeedback>,
    onTapZone: (TouchZone) -> Unit,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit,
    onDrag: (dx: Float, dy: Float, normX: Float, normY: Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "miloStageAnim")

    val breathePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "breathe"
    )
    val livelyPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(460, easing = LinearEasing), RepeatMode.Restart),
        label = "lively"
    )
    val jumpCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(640, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "jumpCycle"
    )

    val jumpLift = if (animState == CharacterAnimState.JUMPING) jumpCycle * 88f else 0f
    val shadowScale = (1f - (jumpLift / 220f)).coerceIn(0.55f, 1.05f)

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        val stageHeight = maxHeight
        val charHeight = (stageHeight * 0.80f).coerceIn(240.dp, 440.dp)

        // Dynamic soft floor contact shadow
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
                .offset(x = (characterNudgeX * 0.35f).dp)
                .fillMaxSize()
        ) {
            val shadowW = 190.dp.toPx() * shadowScale
            val shadowH = 34.dp.toPx() * shadowScale
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width / 2f, size.height - 20.dp.toPx()),
                    radius = shadowW * 0.6f
                ),
                topLeft = Offset((size.width - shadowW) / 2f, size.height - 20.dp.toPx() - shadowH / 2f),
                size = Size(shadowW, shadowH)
            )
        }

        // Growth Stage shimmer aura for Level 6+
        if (growthStage == GrowthStage.COOL_EXPLORER || growthStage == GrowthStage.SUPER_STAR) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * 0.56f
                val auraR = size.minDimension * 0.36f + sin(breathePhase) * 10f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFD166).copy(alpha = if (growthStage == GrowthStage.SUPER_STAR) 0.26f else 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = auraR
                    ),
                    radius = auraR,
                    center = Offset(cx, cy)
                )
            }
        }

        // Character Container with multi-gesture touch detection
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
                .fillMaxHeight(fraction = (charHeight / stageHeight).coerceIn(0.62f, 0.86f))
                .aspectRatio(config.aspectRatio * 1.48f)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { offset ->
                            val normY = (offset.y / size.height).coerceIn(0f, 1f)
                            val zone = when {
                                normY < 0.12f -> TouchZone.HEAD
                                normY < 0.26f -> TouchZone.FACE
                                normY < 0.68f -> TouchZone.BELLY
                                else -> TouchZone.FEET
                            }
                            onTapZone(zone)
                        },
                        onDoubleTap = { onDoubleTap() },
                        onLongPress = { onLongPress() }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val nx = (change.position.x / size.width).coerceIn(0f, 1f)
                            val ny = (change.position.y / size.height).coerceIn(0f, 1f)
                            onDrag(dragAmount.x, dragAmount.y, nx, ny)
                        }
                    )
                }
                .testTag("milo_character_stage"),
            contentAlignment = Alignment.Center
        ) {
            MiloAvatarView(
                config = config,
                animState = animState,
                mood = mood,
                isBlinking = isBlinking,
                voiceAmplitude = voiceAmplitude,
                isListening = isListening,
                tiltX = characterTiltX,
                nudgeX = characterNudgeX,
                breathePhase = breathePhase,
                livelyPhase = livelyPhase,
                jumpCycle = jumpCycle,
                equippedHat = equippedHat,
                equippedGlasses = equippedGlasses,
                equippedClothes = equippedClothes,
                equippedAccessory = equippedAccessory,
                soapBubbles = soapBubbles,
                modifier = Modifier.fillMaxSize()
            )

            if (animState == CharacterAnimState.PLAYING_TOY) {
                val toyEmoji = GameCatalog.itemById(equippedToy)?.emoji ?: "⚽"
                val bounceY = -abs(sin(livelyPhase)) * 54f
                Text(
                    text = toyEmoji,
                    fontSize = 42.sp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset { IntOffset(12, bounceY.roundToInt()) }
                )
            }

            if (animState == CharacterAnimState.EATING && activeFoodEmoji != null) {
                val munchY = -36f + sin(livelyPhase) * 14f
                Text(
                    text = activeFoodEmoji,
                    fontSize = 36.sp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 56.dp, start = 8.dp)
                        .offset { IntOffset(0, munchY.roundToInt()) }
                )
            }

            if (animState == CharacterAnimState.SLEEPING) {
                val driftY = -((breathePhase / (2f * PI.toFloat())) * 44f)
                Text(
                    text = "Zzz",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFE66D),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 18.dp, end = 6.dp)
                        .offset { IntOffset(0, driftY.roundToInt()) }
                )
            }

            if (isListening) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFF6B35),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-24).dp)
                ) {
                    Text(
                        text = "👂 Listening!",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Floating reaction bubbles
        floatingFeedbacks.forEach { fb ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.94f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20.dp)
                    .offset(x = fb.offsetX.dp, y = fb.offsetY.dp)
            ) {
                Text(
                    text = if (fb.emoji.isNotEmpty()) "${fb.emoji} ${fb.text}" else fb.text,
                    color = Color(0xFF251E2E),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawHeroCapeBehind(phase: Float) {
    val flutter = sin(phase * 1.4f) * size.width * 0.05f
    val capePath = Path().apply {
        moveTo(size.width * 0.34f, size.height * 0.25f)
        lineTo(size.width * 0.68f, size.height * 0.25f)
        lineTo(size.width * 0.88f + flutter, size.height * 0.72f)
        quadraticTo(size.width * 0.50f, size.height * 0.78f, size.width * 0.14f + flutter, size.height * 0.72f)
        close()
    }
    drawPath(
        path = capePath,
        brush = Brush.verticalGradient(listOf(Color(0xFFE63946), Color(0xFFB5172E)))
    )
}

private fun DrawScope.drawSparkleWingsBehind(phase: Float) {
    val flap = sin(phase * 0.9f) * size.height * 0.03f
    val leftWing = Path().apply {
        moveTo(size.width * 0.32f, size.height * 0.34f)
        cubicTo(
            size.width * 0.02f, size.height * 0.18f + flap,
            size.width * 0.02f, size.height * 0.52f + flap,
            size.width * 0.30f, size.height * 0.46f
        )
        close()
    }
    val rightWing = Path().apply {
        moveTo(size.width * 0.68f, size.height * 0.34f)
        cubicTo(
            size.width * 0.98f, size.height * 0.18f + flap,
            size.width * 0.98f, size.height * 0.52f + flap,
            size.width * 0.70f, size.height * 0.46f
        )
        close()
    }
    val wingBrush = Brush.linearGradient(listOf(Color(0xFFFFD6FF), Color(0xFFB8C0FF), Color(0xFFA0E7E5)))
    drawPath(leftWing, brush = wingBrush, alpha = 0.88f)
    drawPath(rightWing, brush = wingBrush, alpha = 0.88f)
}

private fun DrawScope.drawFaceEyesOverlay(
    w: Float,
    h: Float,
    config: CharacterConfig,
    animState: CharacterAnimState,
    mood: PetMood,
    isBlinking: Boolean
) {
    val skinTone = Color(0xFFD9A079)
    val lashColor = Color(0xFF2B1B14)
    val lx = w * config.eyeLeftAnchor.x
    val ly = h * config.eyeLeftAnchor.y
    val rx = w * config.eyeRightAnchor.x
    val ry = h * config.eyeRightAnchor.y
    val eyeW = w * 0.105f
    val eyeH = h * 0.023f

    if (animState == CharacterAnimState.SLEEPING || isBlinking) {
        drawOval(skinTone, Offset(lx - eyeW * 0.5f, ly - eyeH * 0.55f), Size(eyeW, eyeH * 1.15f))
        drawOval(skinTone, Offset(rx - eyeW * 0.55f, ry - eyeH * 0.55f), Size(eyeW * 1.15f, eyeH * 1.15f))
        drawArc(
            color = lashColor,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(lx - eyeW * 0.42f, ly - eyeH * 0.25f),
            size = Size(eyeW * 0.84f, eyeH * 0.7f),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )
        drawArc(
            color = lashColor,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(rx - eyeW * 0.46f, ry - eyeH * 0.25f),
            size = Size(eyeW * 0.96f, eyeH * 0.7f),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )
    } else if (animState == CharacterAnimState.LAUGH) {
        drawOval(skinTone, Offset(lx - eyeW * 0.5f, ly - eyeH * 0.55f), Size(eyeW, eyeH * 1.15f))
        drawOval(skinTone, Offset(rx - eyeW * 0.55f, ry - eyeH * 0.55f), Size(eyeW * 1.15f, eyeH * 1.15f))
        drawArc(
            color = lashColor,
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(lx - eyeW * 0.4f, ly - eyeH * 0.35f),
            size = Size(eyeW * 0.8f, eyeH * 0.85f),
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
        drawArc(
            color = lashColor,
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(rx - eyeW * 0.45f, ry - eyeH * 0.35f),
            size = Size(eyeW * 0.92f, eyeH * 0.85f),
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
    } else if (mood == PetMood.SLEEPY) {
        drawOval(skinTone, Offset(lx - eyeW * 0.5f, ly - eyeH * 0.58f), Size(eyeW, eyeH * 0.52f))
        drawOval(skinTone, Offset(rx - eyeW * 0.55f, ry - eyeH * 0.58f), Size(eyeW * 1.15f, eyeH * 0.52f))
    }
}

private fun DrawScope.drawExpressiveMouthOverlay(
    w: Float,
    h: Float,
    config: CharacterConfig,
    animState: CharacterAnimState,
    mood: PetMood,
    mouthOpen: Float
) {
    val mx = w * config.mouthAnchor.x
    val my = h * config.mouthAnchor.y
    val baseW = w * 0.13f

    if (mouthOpen > 0.08f) {
        val openW = if (animState == CharacterAnimState.SURPRISED) baseW * 0.72f else baseW * (0.85f + mouthOpen * 0.35f)
        val openH = h * (0.011f + mouthOpen * 0.024f)
        drawOval(
            color = Color(0xFF5A1E26),
            topLeft = Offset(mx - openW / 2f, my - openH * 0.4f),
            size = Size(openW, openH)
        )
        if (openH > 8f) {
            drawOval(
                color = Color(0xFFFF758F),
                topLeft = Offset(mx - openW * 0.30f, my + openH * 0.14f),
                size = Size(openW * 0.60f, openH * 0.42f)
            )
        }
        if (animState == CharacterAnimState.LAUGH || (animState == CharacterAnimState.TALKING && mouthOpen > 0.35f)) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(mx - openW * 0.34f, my - openH * 0.36f),
                size = Size(openW * 0.68f, openH * 0.24f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    } else if (animState == CharacterAnimState.SMILE || animState == CharacterAnimState.DANCING || mood == PetMood.ECSTATIC) {
        drawArc(
            color = Color(0xFF7B3E36),
            startAngle = 10f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(mx - baseW * 0.55f, my - h * 0.008f),
            size = Size(baseW * 1.1f, h * 0.018f),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawHatOverlay(
    w: Float,
    h: Float,
    config: CharacterConfig,
    hatId: String?
) {
    if (hatId == null) return
    val cx = w * config.hatAnchor.x
    val cy = h * config.hatAnchor.y

    when (hatId) {
        "hat_cap" -> {
            drawArc(
                color = Color(0xFF2FA8FF),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - w * 0.29f, cy - h * 0.048f),
                size = Size(w * 0.58f, h * 0.105f)
            )
            drawOval(
                color = Color(0xFF147ACC),
                topLeft = Offset(cx - w * 0.42f, cy - h * 0.002f),
                size = Size(w * 0.52f, h * 0.022f)
            )
            drawCircle(Color.White, w * 0.045f, Offset(cx - w * 0.05f, cy - h * 0.022f))
        }
        "hat_crown" -> {
            val crownPath = Path().apply {
                moveTo(cx - w * 0.22f, cy + h * 0.006f)
                lineTo(cx - w * 0.25f, cy - h * 0.052f)
                lineTo(cx - w * 0.09f, cy - h * 0.022f)
                lineTo(cx, cy - h * 0.064f)
                lineTo(cx + w * 0.09f, cy - h * 0.022f)
                lineTo(cx + w * 0.25f, cy - h * 0.052f)
                lineTo(cx + w * 0.22f, cy + h * 0.006f)
                close()
            }
            drawPath(crownPath, color = Color(0xFFFFB703))
            drawPath(crownPath, color = Color(0xFFE09100), style = Stroke(width = 3f))
            drawCircle(Color(0xFFFF4D8D), w * 0.032f, Offset(cx, cy - h * 0.015f))
            drawCircle(Color(0xFF2FA8FF), w * 0.024f, Offset(cx - w * 0.13f, cy - h * 0.012f))
            drawCircle(Color(0xFF1EC99B), w * 0.024f, Offset(cx + w * 0.13f, cy - h * 0.012f))
        }
        "hat_beanie" -> {
            drawArc(
                color = Color(0xFFE63946),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - w * 0.30f, cy - h * 0.056f),
                size = Size(w * 0.60f, h * 0.12f)
            )
            drawRoundRect(
                color = Color(0xFFC1121F),
                topLeft = Offset(cx - w * 0.31f, cy - h * 0.006f),
                size = Size(w * 0.62f, h * 0.024f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawCircle(Color(0xFFFFF3D6), w * 0.068f, Offset(cx, cy - h * 0.058f))
        }
        "hat_party" -> {
            val cone = Path().apply {
                moveTo(cx - w * 0.20f, cy + h * 0.006f)
                lineTo(cx + w * 0.02f, cy - h * 0.095f)
                lineTo(cx + w * 0.21f, cy + h * 0.006f)
                close()
            }
            drawPath(cone, color = Color(0xFFFF4D8D))
            drawCircle(Color(0xFFFFD166), w * 0.028f, Offset(cx - w * 0.04f, cy - h * 0.026f))
            drawCircle(Color(0xFF2FA8FF), w * 0.026f, Offset(cx + w * 0.06f, cy - h * 0.044f))
            drawCircle(Color(0xFFFFD166), w * 0.052f, Offset(cx + w * 0.02f, cy - h * 0.098f))
        }
        "hat_wizard" -> {
            drawOval(
                color = Color(0xFF5A3FD6),
                topLeft = Offset(cx - w * 0.38f, cy - h * 0.008f),
                size = Size(w * 0.76f, h * 0.028f)
            )
            val wiz = Path().apply {
                moveTo(cx - w * 0.24f, cy + h * 0.002f)
                lineTo(cx + w * 0.08f, cy - h * 0.115f)
                lineTo(cx + w * 0.24f, cy + h * 0.002f)
                close()
            }
            drawPath(wiz, color = Color(0xFF7B61FF))
            drawCircle(Color(0xFFFFE066), w * 0.03f, Offset(cx, cy - h * 0.045f))
            drawCircle(Color(0xFFFFE066), w * 0.022f, Offset(cx + w * 0.06f, cy - h * 0.022f))
        }
        "hat_bunny" -> {
            drawOval(Color.White, Offset(cx - w * 0.24f, cy - h * 0.105f), Size(w * 0.16f, h * 0.105f))
            drawOval(Color(0xFFFFB3C6), Offset(cx - w * 0.20f, cy - h * 0.092f), Size(w * 0.08f, h * 0.075f))
            drawOval(Color.White, Offset(cx + w * 0.08f, cy - h * 0.105f), Size(w * 0.16f, h * 0.105f))
            drawOval(Color(0xFFFFB3C6), Offset(cx + w * 0.12f, cy - h * 0.092f), Size(w * 0.08f, h * 0.075f))
        }
    }
}

private fun DrawScope.drawGlassesOverlay(
    w: Float,
    h: Float,
    config: CharacterConfig,
    glassesId: String?
) {
    if (glassesId == null) return
    val lx = w * config.eyeLeftAnchor.x
    val ly = h * config.eyeLeftAnchor.y
    val rx = w * config.eyeRightAnchor.x
    val ry = h * config.eyeRightAnchor.y
    val lensW = w * 0.145f
    val lensH = h * 0.036f

    when (glassesId) {
        "glass_shades" -> {
            drawRoundRect(Color(0xFF1A1625), Offset(lx - lensW * 0.5f, ly - lensH * 0.5f), Size(lensW, lensH), CornerRadius(12f, 12f))
            drawRoundRect(Color(0xFF1A1625), Offset(rx - lensW * 0.5f, ry - lensH * 0.5f), Size(lensW * 1.12f, lensH), CornerRadius(12f, 12f))
            drawLine(Color(0xFF1A1625), Offset(lx + lensW * 0.45f, ly), Offset(rx - lensW * 0.45f, ry), strokeWidth = 5f)
            drawLine(Color.White.copy(alpha = 0.45f), Offset(lx - lensW * 0.25f, ly - lensH * 0.2f), Offset(lx + lensW * 0.1f, ly + lensH * 0.2f), strokeWidth = 3f)
            drawLine(Color.White.copy(alpha = 0.45f), Offset(rx - lensW * 0.2f, ry - lensH * 0.2f), Offset(rx + lensW * 0.15f, ry + lensH * 0.2f), strokeWidth = 3f)
        }
        "glass_round" -> {
            drawCircle(Color(0xFF3A86FF).copy(alpha = 0.14f), lensW * 0.52f, Offset(lx, ly))
            drawCircle(Color(0xFF3A86FF).copy(alpha = 0.14f), lensW * 0.56f, Offset(rx, ry))
            drawCircle(Color(0xFF251E2E), lensW * 0.52f, Offset(lx, ly), style = Stroke(width = 4.2f))
            drawCircle(Color(0xFF251E2E), lensW * 0.56f, Offset(rx, ry), style = Stroke(width = 4.2f))
            drawLine(Color(0xFF251E2E), Offset(lx + lensW * 0.5f, ly), Offset(rx - lensW * 0.5f, ry), strokeWidth = 4f)
        }
        "glass_stars" -> {
            drawCircle(Color(0xFFFFB703).copy(alpha = 0.45f), lensW * 0.58f, Offset(lx, ly))
            drawCircle(Color(0xFFFFB703).copy(alpha = 0.45f), lensW * 0.62f, Offset(rx, ry))
            drawCircle(Color(0xFFFF9F1C), lensW * 0.58f, Offset(lx, ly), style = Stroke(width = 5f))
            drawCircle(Color(0xFFFF9F1C), lensW * 0.62f, Offset(rx, ry), style = Stroke(width = 5f))
            drawLine(Color(0xFFFF9F1C), Offset(lx + lensW * 0.5f, ly), Offset(rx - lensW * 0.5f, ry), strokeWidth = 4.5f)
        }
        "glass_hearts" -> {
            drawRoundRect(Color(0xFFFF4D8D).copy(alpha = 0.68f), Offset(lx - lensW * 0.52f, ly - lensH * 0.55f), Size(lensW * 1.04f, lensH * 1.1f), CornerRadius(18f, 18f))
            drawRoundRect(Color(0xFFFF4D8D).copy(alpha = 0.68f), Offset(rx - lensW * 0.52f, ry - lensH * 0.55f), Size(lensW * 1.14f, lensH * 1.1f), CornerRadius(18f, 18f))
            drawRoundRect(Color.White, Offset(lx - lensW * 0.52f, ly - lensH * 0.55f), Size(lensW * 1.04f, lensH * 1.1f), CornerRadius(18f, 18f), style = Stroke(width = 3.2f))
            drawRoundRect(Color.White, Offset(rx - lensW * 0.52f, ry - lensH * 0.55f), Size(lensW * 1.14f, lensH * 1.1f), CornerRadius(18f, 18f), style = Stroke(width = 3.2f))
        }
    }
}

private fun DrawScope.drawAccessoryOverlay(
    w: Float,
    h: Float,
    config: CharacterConfig,
    accessoryId: String?
) {
    if (accessoryId == null) return
    val cx = w * config.collarAnchor.x
    val cy = h * config.collarAnchor.y

    when (accessoryId) {
        "acc_bowtie" -> {
            val leftTri = Path().apply {
                moveTo(cx, cy)
                lineTo(cx - w * 0.13f, cy - h * 0.020f)
                lineTo(cx - w * 0.13f, cy + h * 0.020f)
                close()
            }
            val rightTri = Path().apply {
                moveTo(cx, cy)
                lineTo(cx + w * 0.13f, cy - h * 0.020f)
                lineTo(cx + w * 0.13f, cy + h * 0.020f)
                close()
            }
            drawPath(leftTri, color = Color(0xFFE63946))
            drawPath(rightTri, color = Color(0xFFE63946))
            drawCircle(Color(0xFFB5172E), w * 0.036f, Offset(cx, cy))
        }
        "acc_chain" -> {
            drawArc(
                color = Color(0xFFFFD166),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.18f, cy - h * 0.028f),
                size = Size(w * 0.36f, h * 0.068f),
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )
            drawCircle(Color(0xFFFFB703), w * 0.048f, Offset(cx, cy + h * 0.042f))
            drawCircle(Color.White, w * 0.018f, Offset(cx, cy + h * 0.042f))
        }
        "acc_scarf" -> {
            drawRoundRect(
                color = Color(0xFF1EC99B),
                topLeft = Offset(cx - w * 0.24f, cy - h * 0.018f),
                size = Size(w * 0.48f, h * 0.040f),
                cornerRadius = CornerRadius(16f, 16f)
            )
            drawRoundRect(
                color = Color(0xFF15A67E),
                topLeft = Offset(cx + w * 0.06f, cy + h * 0.012f),
                size = Size(w * 0.13f, h * 0.095f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.7f),
                start = Offset(cx + w * 0.06f, cy + h * 0.07f),
                end = Offset(cx + w * 0.19f, cy + h * 0.07f),
                strokeWidth = 4f
            )
        }
    }
}

private fun DrawScope.drawClothesOverlay(
    w: Float,
    h: Float,
    config: CharacterConfig,
    clothesId: String
) {
    val cx = w * config.chestAnchor.x
    val cy = h * config.chestAnchor.y
    when (clothesId) {
        "clothes_hero" -> {
            val shield = Path().apply {
                moveTo(cx - w * 0.11f, cy - h * 0.032f)
                lineTo(cx + w * 0.11f, cy - h * 0.032f)
                lineTo(cx + w * 0.14f, cy - h * 0.008f)
                lineTo(cx, cy + h * 0.040f)
                lineTo(cx - w * 0.14f, cy - h * 0.008f)
                close()
            }
            drawPath(shield, color = Color(0xFFFFB703))
            drawPath(shield, color = Color(0xFFE63946), style = Stroke(width = 4.5f))
            drawCircle(Color(0xFFE63946), w * 0.04f, Offset(cx, cy))
        }
        "clothes_rainbow" -> {
            val colors = listOf(Color(0xFFFF4D8D), Color(0xFFFFB703), Color(0xFF1EC99B), Color(0xFF2FA8FF))
            colors.forEachIndexed { idx, col ->
                val pad = idx * 6f
                drawArc(
                    color = col,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.16f + pad, cy - h * 0.036f + pad),
                    size = Size((w * 0.32f - pad * 2f).coerceAtLeast(8f), (h * 0.072f - pad * 2f).coerceAtLeast(8f)),
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
            }
        }
        "clothes_space" -> {
            drawCircle(Color(0xFF261D5C), w * 0.11f, Offset(cx, cy))
            drawCircle(Color(0xFF00F5D4), w * 0.11f, Offset(cx, cy), style = Stroke(width = 4f))
            drawCircle(Color(0xFFFFD166), w * 0.045f, Offset(cx, cy))
        }
        "clothes_varsity" -> {
            drawRoundRect(
                color = Color(0xFF2FA8FF),
                topLeft = Offset(cx - w * 0.055f, cy - h * 0.045f),
                size = Size(w * 0.11f, h * 0.055f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawCircle(Color(0xFFFFB703), w * 0.085f, Offset(cx, cy + h * 0.014f))
            drawCircle(Color(0xFFFFF3B0), w * 0.05f, Offset(cx, cy + h * 0.014f))
        }
    }
}
