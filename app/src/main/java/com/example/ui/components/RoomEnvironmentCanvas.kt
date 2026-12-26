package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CharacterAnimState
import com.example.model.GameCatalog
import com.example.model.GameRoom
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class RoomPalette(
    val wallTop: Color,
    val wallBottom: Color,
    val floorTop: Color,
    val floorBottom: Color,
    val rugOuter: Color,
    val rugInner: Color,
    val windowSkyTop: Color,
    val windowSkyBottom: Color,
    val accentTrim: Color
)

private fun resolvePalette(room: GameRoom, themeId: String, isNight: Boolean): RoomPalette {
    if (isNight) {
        return RoomPalette(
            wallTop = Color(0xFF151238),
            wallBottom = Color(0xFF28205E),
            floorTop = Color(0xFF1E1945),
            floorBottom = Color(0xFF110E2A),
            rugOuter = Color(0xFF4B3D99),
            rugInner = Color(0xFF6B5BD2),
            windowSkyTop = Color(0xFF0A0922),
            windowSkyBottom = Color(0xFF1E1B4B),
            accentTrim = Color(0xFF3E3480)
        )
    }

    if (room == GameRoom.BATH) {
        return RoomPalette(
            wallTop = Color(0xFFD6F6FF),
            wallBottom = Color(0xFFA6E9FA),
            floorTop = Color(0xFF7DD8F2),
            floorBottom = Color(0xFF4FBDE0),
            rugOuter = Color(0xFFFFFFFF),
            rugInner = Color(0xFFFFD166),
            windowSkyTop = Color(0xFF67D2FF),
            windowSkyBottom = Color(0xFFE0F7FF),
            accentTrim = Color(0xFFFFFFFF)
        )
    }

    if (room == GameRoom.FOOD) {
        return RoomPalette(
            wallTop = Color(0xFFFFF0D8),
            wallBottom = Color(0xFFFFD8A8),
            floorTop = Color(0xFFE9BA87),
            floorBottom = Color(0xFFD39A63),
            rugOuter = Color(0xFFFF6B35),
            rugInner = Color(0xFFFFB703),
            windowSkyTop = Color(0xFF72CAFF),
            windowSkyBottom = Color(0xFFFFF3C7),
            accentTrim = Color(0xFFFFFAF0)
        )
    }

    return when (themeId) {
        "theme_galaxy" -> RoomPalette(
            wallTop = Color(0xFF1D174A),
            wallBottom = Color(0xFF3B2B7E),
            floorTop = Color(0xFF2B2260),
            floorBottom = Color(0xFF1A1442),
            rugOuter = Color(0xFF7B61FF),
            rugInner = Color(0xFFFF4D8D),
            windowSkyTop = Color(0xFF0D0B29),
            windowSkyBottom = Color(0xFF311F6B),
            accentTrim = Color(0xFF9B7BFF)
        )
        "theme_beach" -> RoomPalette(
            wallTop = Color(0xFFBDF0FF),
            wallBottom = Color(0xFF7BE0FF),
            floorTop = Color(0xFFFEE5A5),
            floorBottom = Color(0xFFF3C677),
            rugOuter = Color(0xFF1EC99B),
            rugInner = Color(0xFFFFB703),
            windowSkyTop = Color(0xFF00B4D8),
            windowSkyBottom = Color(0xFF90E0EF),
            accentTrim = Color(0xFFFFFAF0)
        )
        "theme_treehouse" -> RoomPalette(
            wallTop = Color(0xFFD9F4C7),
            wallBottom = Color(0xFFA9E097),
            floorTop = Color(0xFFC98A55),
            floorBottom = Color(0xFF9E6435),
            rugOuter = Color(0xFF2D936C),
            rugInner = Color(0xFFFFD166),
            windowSkyTop = Color(0xFF56CCF2),
            windowSkyBottom = Color(0xFFD9F4C7),
            accentTrim = Color(0xFF8C5A34)
        )
        "theme_arcade" -> RoomPalette(
            wallTop = Color(0xFF240F4A),
            wallBottom = Color(0xFF53187A),
            floorTop = Color(0xFF26124A),
            floorBottom = Color(0xFF14092B),
            rugOuter = Color(0xFFFF2E93),
            rugInner = Color(0xFF00F5D4),
            windowSkyTop = Color(0xFF190A3B),
            windowSkyBottom = Color(0xFFFF2E93),
            accentTrim = Color(0xFF00F5D4)
        )
        else -> RoomPalette(
            wallTop = Color(0xFFFFF4DC),
            wallBottom = Color(0xFFFFE2B3),
            floorTop = Color(0xFFE7BA86),
            floorBottom = Color(0xFFC9935B),
            rugOuter = Color(0xFFFF7A45),
            rugInner = Color(0xFFFFC857),
            windowSkyTop = Color(0xFF4EC2FF),
            windowSkyBottom = Color(0xFFC8EEFF),
            accentTrim = Color(0xFFFFFCF7)
        )
    }
}

@Composable
fun RoomEnvironmentStage(
    room: GameRoom,
    themeId: String,
    equippedFurnitureId: String,
    isSleeping: Boolean,
    lampOn: Boolean,
    animState: CharacterAnimState,
    isRinsingWater: Boolean,
    onInteractFurniture: () -> Unit,
    onToggleLamp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNight = isSleeping || (room == GameRoom.SLEEP && !lampOn)
    val targetPalette = resolvePalette(room, themeId, isNight)

    val wallTop by animateColorAsState(targetPalette.wallTop, tween(500), label = "wallTop")
    val wallBottom by animateColorAsState(targetPalette.wallBottom, tween(500), label = "wallBottom")
    val floorTop by animateColorAsState(targetPalette.floorTop, tween(500), label = "floorTop")
    val floorBottom by animateColorAsState(targetPalette.floorBottom, tween(500), label = "floorBottom")
    val rugOuter by animateColorAsState(targetPalette.rugOuter, tween(500), label = "rugOuter")
    val rugInner by animateColorAsState(targetPalette.rugInner, tween(500), label = "rugInner")

    val infinite = rememberInfiniteTransition(label = "roomAmbience")
    val ambientPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart),
        label = "ambientPhase"
    )
    val fastPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "fastPhase"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.67f

            // 1. Back Wall with depth gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(wallTop, wallBottom),
                    startY = 0f,
                    endY = horizonY
                ),
                size = Size(w, horizonY)
            )

            // Subtle architectural side walls (3D perspective corners)
            val cornerInset = w * 0.08f
            drawPath(
                path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(cornerInset, 0f)
                    lineTo(cornerInset, horizonY)
                    lineTo(0f, horizonY + h * 0.04f)
                    close()
                },
                color = Color.Black.copy(alpha = 0.06f)
            )
            drawPath(
                path = Path().apply {
                    moveTo(w, 0f)
                    lineTo(w - cornerInset, 0f)
                    lineTo(w - cornerInset, horizonY)
                    lineTo(w, horizonY + h * 0.04f)
                    close()
                },
                color = Color.Black.copy(alpha = 0.06f)
            )

            // Room-specific wall pattern
            if (room == GameRoom.BATH) {
                drawBathTiles(w, horizonY)
            } else if (themeId == "theme_arcade" && !isNight) {
                drawArcadeWallLines(w, horizonY, ambientPhase)
            } else if (themeId == "theme_galaxy" || isNight) {
                drawWallStars(w, horizonY, ambientPhase)
            }

            // 2. Perspective Window (centered-left behind character)
            drawRoomWindow(
                w = w,
                h = h,
                skyTop = targetPalette.windowSkyTop,
                skyBottom = targetPalette.windowSkyBottom,
                trimColor = targetPalette.accentTrim,
                isNight = isNight || themeId == "theme_galaxy",
                phase = ambientPhase
            )

            // 3. Baseboard trim
            drawRect(
                color = targetPalette.accentTrim.copy(alpha = 0.92f),
                topLeft = Offset(0f, horizonY - 12f),
                size = Size(w, 16f)
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.10f),
                start = Offset(0f, horizonY + 4f),
                end = Offset(w, horizonY + 4f),
                strokeWidth = 3f
            )

            // 4. Perspective 3D Floor
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(floorTop, floorBottom),
                    startY = horizonY,
                    endY = h
                ),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )

            // Perspective wood planks / tiles converging toward center vanishing point
            val plankCount = 7
            for (i in 0..plankCount) {
                val topX = w * (i.toFloat() / plankCount)
                val bottomX = w * 0.5f + (topX - w * 0.5f) * 1.65f
                drawLine(
                    color = Color.Black.copy(alpha = 0.07f),
                    start = Offset(topX, horizonY),
                    end = Offset(bottomX, h),
                    strokeWidth = 2f
                )
            }

            // 5. Cozy elliptical 3D rug under Milo
            val rugW = w * 0.78f
            val rugH = h * 0.145f
            val rugLeft = (w - rugW) / 2f
            val rugTop = horizonY + h * 0.055f
            drawOval(
                color = Color.Black.copy(alpha = 0.12f),
                topLeft = Offset(rugLeft, rugTop + 6f),
                size = Size(rugW, rugH)
            )
            drawOval(
                color = rugOuter,
                topLeft = Offset(rugLeft, rugTop),
                size = Size(rugW, rugH)
            )
            drawOval(
                color = rugInner.copy(alpha = 0.72f),
                topLeft = Offset(rugLeft + rugW * 0.12f, rugTop + rugH * 0.18f),
                size = Size(rugW * 0.76f, rugH * 0.64f)
            )

            // 6. Room-specific architectural props
            if (room == GameRoom.FOOD) {
                drawKitchenCounter(w, horizonY)
            } else if (room == GameRoom.SLEEP) {
                drawBedroomHeadboard(w, horizonY, isNight)
            } else if (room == GameRoom.BATH) {
                drawShowerHead(w, h, isRinsingWater, fastPhase)
            }

            // 7. Dance Party spotlights!
            if (animState == CharacterAnimState.DANCING) {
                drawDanceSpotlights(w, h, fastPhase)
            }

            // 8. Ambient warm sunlight beams / floating particles
            if (!isNight && room != GameRoom.BATH) {
                drawAmbientDustMotes(w, h, ambientPhase)
            }
        }

        // Interactive Furniture item placed in lower-left foreground/midground
        if (room == GameRoom.HOME || room == GameRoom.SHOP) {
            val furniture = GameCatalog.itemById(equippedFurnitureId)
            if (furniture != null) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = if (isNight) 0.18f else 0.72f),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp)
                        .offset(y = 88.dp)
                        .size(64.dp)
                        .clip(CircleShape)
                        .clickable { onInteractFurniture() }
                        .testTag("room_furniture_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = furniture.emoji, fontSize = 30.sp)
                    }
                }
            }
        }

        // Interactive Bedroom Lamp in Sleep room
        if (room == GameRoom.SLEEP) {
            val lampCd = stringResource(R.string.cd_lamp)
            Surface(
                shape = CircleShape,
                color = if (lampOn) Color(0xFFFFE58F) else Color(0xFF2D275C),
                shadowElevation = if (lampOn) 12.dp else 4.dp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 18.dp)
                    .offset(y = (-42).dp)
                    .size(62.dp)
                    .clip(CircleShape)
                    .clickable { onToggleLamp() }
                    .semantics { contentDescription = lampCd }
                    .testTag("bedroom_lamp_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = if (lampOn) "💡" else "🌙", fontSize = 28.sp)
                }
            }
        }
    }
}

private fun DrawScope.drawBathTiles(w: Float, horizonY: Float) {
    val tileW = 68f
    val tileH = 44f
    var row = 0
    var y = 0f
    while (y < horizonY) {
        val offsetX = if (row % 2 == 0) 0f else tileW / 2f
        drawLine(
            color = Color.White.copy(alpha = 0.35f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 2f
        )
        var x = -offsetX
        while (x < w) {
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(x, y),
                end = Offset(x, (y + tileH).coerceAtMost(horizonY)),
                strokeWidth = 2f
            )
            x += tileW
        }
        y += tileH
        row++
    }
}

private fun DrawScope.drawArcadeWallLines(w: Float, horizonY: Float, phase: Float) {
    for (i in 1..5) {
        val y = horizonY * (i / 6f)
        drawLine(
            color = Color(0xFF00F5D4).copy(alpha = 0.14f + 0.06f * sin(phase + i)),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 2.5f
        )
    }
}

private fun DrawScope.drawWallStars(w: Float, horizonY: Float, phase: Float) {
    for (i in 0 until 18) {
        val sx = ((i * 197 + 43) % 100) / 100f * w
        val sy = ((i * 131 + 29) % 88) / 100f * horizonY
        val twinkle = 0.35f + 0.55f * ((sin(phase * 1.5f + i) + 1f) / 2f)
        drawCircle(
            color = Color(0xFFFFF5B8).copy(alpha = twinkle),
            radius = if (i % 3 == 0) 4.2f else 2.6f,
            center = Offset(sx, sy)
        )
    }
}

private fun DrawScope.drawRoomWindow(
    w: Float,
    h: Float,
    skyTop: Color,
    skyBottom: Color,
    trimColor: Color,
    isNight: Boolean,
    phase: Float
) {
    val winW = w * 0.42f
    val winH = h * 0.20f
    val winX = w * 0.50f - winW * 0.5f
    val winY = h * 0.15f

    // Window outer frame shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.10f),
        topLeft = Offset(winX - 6f, winY + 6f),
        size = Size(winW + 12f, winH + 12f),
        cornerRadius = CornerRadius(24f, 24f)
    )
    // Sky inside window
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(skyTop, skyBottom), winY, winY + winH),
        topLeft = Offset(winX, winY),
        size = Size(winW, winH),
        cornerRadius = CornerRadius(20f, 20f)
    )

    if (isNight) {
        // Glowing crescent moon
        val moonCenter = Offset(winX + winW * 0.72f, winY + winH * 0.34f)
        drawCircle(color = Color(0xFFFFF3B0).copy(alpha = 0.25f), radius = 34f, center = moonCenter)
        drawCircle(color = Color(0xFFFFE66D), radius = 20f, center = moonCenter)
        drawCircle(color = skyTop, radius = 16f, center = Offset(moonCenter.x + 8f, moonCenter.y - 4f))
    } else {
        // Cheerful sun + drifting cloud
        drawCircle(
            color = Color(0xFFFFE066),
            radius = 22f,
            center = Offset(winX + winW * 0.76f, winY + winH * 0.30f)
        )
        val cloudX = winX + winW * 0.24f + sin(phase * 0.5f) * 18f
        val cloudY = winY + winH * 0.46f
        drawCircle(Color.White.copy(alpha = 0.9f), 16f, Offset(cloudX, cloudY))
        drawCircle(Color.White.copy(alpha = 0.9f), 20f, Offset(cloudX + 18f, cloudY - 4f))
        drawCircle(Color.White.copy(alpha = 0.9f), 15f, Offset(cloudX + 36f, cloudY + 2f))
    }

    // Window frame & panes
    drawRoundRect(
        color = trimColor,
        topLeft = Offset(winX, winY),
        size = Size(winW, winH),
        cornerRadius = CornerRadius(20f, 20f),
        style = Stroke(width = 10f)
    )
    drawLine(
        color = trimColor,
        start = Offset(winX + winW / 2f, winY),
        end = Offset(winX + winW / 2f, winY + winH),
        strokeWidth = 7f
    )
    drawLine(
        color = trimColor,
        start = Offset(winX, winY + winH * 0.55f),
        end = Offset(winX + winW, winY + winH * 0.55f),
        strokeWidth = 7f
    )
}

private fun DrawScope.drawKitchenCounter(w: Float, horizonY: Float) {
    val shelfY = horizonY - 96f
    drawRoundRect(
        color = Color(0xFFFFFAF2),
        topLeft = Offset(w * 0.06f, shelfY),
        size = Size(w * 0.24f, 16f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = Color(0xFFFFFAF2),
        topLeft = Offset(w * 0.70f, shelfY),
        size = Size(w * 0.24f, 16f),
        cornerRadius = CornerRadius(8f, 8f)
    )
}

private fun DrawScope.drawBedroomHeadboard(w: Float, horizonY: Float, isNight: Boolean) {
    val hbColor = if (isNight) Color(0xFF423687) else Color(0xFFFFB76B)
    drawRoundRect(
        color = hbColor,
        topLeft = Offset(w * 0.14f, horizonY - 120f),
        size = Size(w * 0.72f, 122f),
        cornerRadius = CornerRadius(32f, 32f)
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.18f),
        topLeft = Offset(w * 0.18f, horizonY - 102f),
        size = Size(w * 0.64f, 86f),
        cornerRadius = CornerRadius(24f, 24f)
    )
}

private fun DrawScope.drawShowerHead(w: Float, h: Float, isRinsing: Boolean, fastPhase: Float) {
    val pipeX = w * 0.5f
    drawLine(
        color = Color(0xFFB0C4D8),
        start = Offset(pipeX, 0f),
        end = Offset(pipeX, h * 0.12f),
        strokeWidth = 10f
    )
    drawRoundRect(
        color = Color(0xFFDDE7F0),
        topLeft = Offset(pipeX - 42f, h * 0.11f),
        size = Size(84f, 22f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    if (isRinsing) {
        val dropOffset = ((fastPhase / (2f * PI.toFloat())) * 70f)
        for (col in -3..3) {
            val sx = pipeX + col * 13f
            for (row in 0..8) {
                val sy = h * 0.14f + row * 72f + dropOffset
                if (sy < h * 0.78f) {
                    drawLine(
                        color = Color(0xFF4CC9F0).copy(alpha = 0.75f),
                        start = Offset(sx, sy),
                        end = Offset(sx + col * 1.4f, sy + 28f),
                        strokeWidth = 4.5f
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawDanceSpotlights(w: Float, h: Float, fastPhase: Float) {
    val swing = sin(fastPhase) * w * 0.16f
    drawPath(
        path = Path().apply {
            moveTo(w * 0.15f, 0f)
            lineTo(w * 0.32f + swing, h * 0.85f)
            lineTo(w * 0.64f + swing, h * 0.85f)
            close()
        },
        color = Color(0xFFFF4D8D).copy(alpha = 0.16f)
    )
    drawPath(
        path = Path().apply {
            moveTo(w * 0.85f, 0f)
            lineTo(w * 0.36f - swing, h * 0.85f)
            lineTo(w * 0.68f - swing, h * 0.85f)
            close()
        },
        color = Color(0xFF2FA8FF).copy(alpha = 0.16f)
    )
}

private fun DrawScope.drawAmbientDustMotes(w: Float, h: Float, phase: Float) {
    for (i in 0 until 10) {
        val px = ((i * 97 + 23) % 100) / 100f * w + cos(phase + i) * 14f
        val py = ((i * 67 + 17) % 68) / 100f * h + sin(phase * 1.2f + i) * 12f
        drawCircle(
            color = Color.White.copy(alpha = 0.32f),
            radius = 4f + (i % 3) * 2f,
            center = Offset(px, py)
        )
    }
}
