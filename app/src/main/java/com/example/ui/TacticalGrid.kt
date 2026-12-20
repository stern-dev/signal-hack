package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ActiveAbility
import com.example.game.CORE_POS
import com.example.game.Direction
import com.example.game.GRID_SIZE
import com.example.game.GridPos
import com.example.game.LaserBeamFlash
import com.example.game.Sentinel
import com.example.game.SentinelAction
import com.example.game.SignalHackUiState
import com.example.ui.theme.CoreEmerald
import com.example.ui.theme.CoreGold
import com.example.ui.theme.CyberGridBorder
import com.example.ui.theme.CyberGridBorderBright
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.CyberWallEdge
import com.example.ui.theme.CyberWallSurface
import com.example.ui.theme.EmpFrost
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.HazardCrimson
import com.example.ui.theme.HazardCrimsonDeep
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PhaseViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TacticalGrid(
    state: SignalHackUiState,
    onTileTap: (GridPos) -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "grid_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rotation",
    )

    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(state.shakeTick) {
        if (state.shakeTick > 0) {
            val sequence = listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)
            for (target in sequence) {
                shakeOffset.animateTo(target, tween(34))
            }
        }
    }

    val damageFlash = remember { Animatable(0f) }
    LaunchedEffect(state.damageFlashTick) {
        if (state.damageFlashTick > 0) {
            damageFlash.snapTo(0.45f)
            damageFlash.animateTo(0f, tween(360))
        }
    }

    val validTargets = remember(state.playerPos, state.walls, state.revealedFirewalls, state.sentinels, state.activeAbility, state.phase) {
        state.validMoveTargets
    }
    val telegraphedLaserTiles = remember(state.sentinels) {
        buildSet {
            for (sentinel in state.sentinels) {
                if (sentinel.stunTurns == 0 && sentinel.nextAction is SentinelAction.Laser) {
                    addAll(sentinel.nextAction.beamTiles)
                }
            }
        }
    }
    val telegraphedMoveTiles = remember(state.sentinels) {
        buildSet {
            for (sentinel in state.sentinels) {
                if (sentinel.stunTurns == 0 && sentinel.nextAction is SentinelAction.Move) {
                    add(sentinel.nextAction.target)
                }
            }
        }
    }
    val empMode = state.activeAbility == ActiveAbility.EMP_FREEZE
    val phaseMode = state.activeAbility == ActiveAbility.PHASE_SHIFT

    val boardShape = RoundedCornerShape(18.dp)
    val crtAlpha by animateFloatAsState(
        targetValue = if (state.crtEnabled) 1f else 0f,
        animationSpec = tween(240),
        label = "crt_alpha",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .clip(boardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(CyberSurface, CyberVoid, Color(0xFF0B1322)),
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = 0.45f),
                        CyberGridBorderBright,
                        CoreEmerald.copy(alpha = 0.4f),
                    ),
                ),
                shape = boardShape,
            )
            .drawBehind {
                // Subtle corner telemetry ticks
                val tick = 14.dp.toPx()
                val stroke = 2.dp.toPx()
                drawLine(NeonCyan.copy(alpha = 0.8f), Offset(0f, tick), Offset(0f, 0f), stroke)
                drawLine(NeonCyan.copy(alpha = 0.8f), Offset(0f, 0f), Offset(tick, 0f), stroke)
                drawLine(CoreGold.copy(alpha = 0.85f), Offset(size.width - tick, 0f), Offset(size.width, 0f), stroke)
                drawLine(CoreGold.copy(alpha = 0.85f), Offset(size.width, 0f), Offset(size.width, tick), stroke)
            },
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
        ) {
            val boardSize = maxWidth
            val cellGap = 4.dp
            val cellSize = (boardSize - cellGap * (GRID_SIZE - 1)) / GRID_SIZE

            // 1. Base interactive 6x6 tile grid
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(cellGap),
            ) {
            for (row in 0 until GRID_SIZE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(cellGap),
                ) {
                    for (col in 0 until GRID_SIZE) {
                        val pos = GridPos(row, col)
                        val isWall = pos in state.walls
                        val isCore = pos == CORE_POS
                        val isRevealedFirewall = pos in state.revealedFirewalls
                        val isValidMove = pos in validTargets
                        val isLaserTarget = pos in telegraphedLaserTiles
                        val isMoveThreat = pos in telegraphedMoveTiles
                        val isVisited = pos in state.visitedTiles
                        val clueCount = state.revealedClues[pos]
                        val sentinelHere = state.sentinels.firstOrNull { it.pos == pos }
                        val isEmpCandidate = empMode && sentinelHere != null && sentinelHere.stunTurns == 0

                        GridCell(
                            pos = pos,
                            cellSize = cellSize,
                            isWall = isWall,
                            isCore = isCore,
                            isRevealedFirewall = isRevealedFirewall,
                            isValidMove = isValidMove,
                            isPhaseMode = phaseMode,
                            isLaserTarget = isLaserTarget,
                            isMoveThreat = isMoveThreat,
                            isVisited = isVisited,
                            isEmpCandidate = isEmpCandidate,
                            clueCount = clueCount,
                            pulse = pulse,
                            rotation = rotation,
                            onClick = { onTileTap(pos) },
                        )
                    }
                }
            }
        }

        // 2. Canvas telegraph beams, directional arrows, phase trails & active laser flashes
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepPx = (cellSize + cellGap).toPx()
            val cellPx = cellSize.toPx()

            fun centerOf(pos: GridPos): Offset = Offset(
                x = pos.col * stepPx + cellPx / 2f,
                y = pos.row * stepPx + cellPx / 2f,
            )

            // Draw Phase Shift trail if active during execution
            if (state.phaseTrail.size >= 2) {
                val start = centerOf(state.phaseTrail.first())
                val end = centerOf(state.phaseTrail.last())
                drawLine(
                    color = PhaseViolet.copy(alpha = 0.7f),
                    start = start,
                    end = end,
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = start,
                    end = end,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Draw Sentinel telegraph vectors (arrows & 2-tile laser scan previews)
            for (sentinel in state.sentinels) {
                if (sentinel.stunTurns > 0) continue
                val origin = centerOf(sentinel.pos)
                when (val action = sentinel.nextAction) {
                    is SentinelAction.Laser -> {
                        if (action.beamTiles.isNotEmpty()) {
                            val end = centerOf(action.beamTiles.last())
                            val beamAlpha = 0.38f + 0.30f * pulse
                            drawLine(
                                color = HazardCrimson.copy(alpha = beamAlpha * 0.55f),
                                start = origin,
                                end = end,
                                strokeWidth = cellPx * 0.36f,
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = HazardCrimson.copy(alpha = beamAlpha + 0.25f),
                                start = origin,
                                end = end,
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            drawArrowChevrons(
                                origin = origin,
                                direction = action.direction,
                                stepPx = stepPx,
                                tileCount = action.beamTiles.size,
                                color = HazardCrimson.copy(alpha = 0.9f),
                            )
                        }
                    }
                    is SentinelAction.Move -> {
                        val dest = centerOf(action.target)
                        val mid = Offset(
                            x = origin.x + (dest.x - origin.x) * 0.62f,
                            y = origin.y + (dest.y - origin.y) * 0.62f,
                        )
                        drawMoveArrow(
                            start = origin,
                            end = mid,
                            direction = action.direction,
                            color = HazardAmber.copy(alpha = 0.72f + 0.25f * pulse),
                        )
                    }
                    SentinelAction.Stunned -> Unit
                }
            }

            // Draw active firing laser beams during Execution Phase
            for (beam in state.activeLasers) {
                drawActiveLaser(
                    beam = beam,
                    centerOf = ::centerOf,
                    cellPx = cellPx,
                )
            }
        }

        // 3. Smooth spring-animated Sentinel AI nodes
        for (sentinel in state.sentinels) {
            key(sentinel.id) {
                AnimatedSentinelNode(
                    sentinel = sentinel,
                    cellSize = cellSize,
                    cellGap = cellGap,
                    isEmpMode = empMode && sentinel.stunTurns == 0,
                    pulse = pulse,
                )
            }
        }

        // 4. Smooth spring-animated Player node
        AnimatedPlayerNode(
            pos = state.playerPos,
            cellSize = cellSize,
            cellGap = cellGap,
            isPhaseMode = phaseMode,
            pulse = pulse,
        )

            // 5. Brief crimson damage flash overlay on Firewall or Laser hit
            if (damageFlash.value > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(HazardCrimson.copy(alpha = damageFlash.value))
                )
            }

            // 6. Glowing particle bursts & shockwave rings (touch-passive, idles at zero cost)
            ParticleBurstOverlay(
                events = state.pendingBursts,
                cellSize = cellSize,
                cellGap = cellGap,
            )
        }

        // 7. Touch-passive atmospheric CRT scanline, vignette, and slow sweep overlay
        if (crtAlpha > 0.01f) {
            CrtScanlineOverlay(
                alpha = crtAlpha,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun CrtScanlineOverlay(
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "crt_sweep")
    val sweepProgress by infinite.animateFloat(
        initialValue = -0.18f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "crt_sweep_y",
    )

    Canvas(modifier = modifier) {
        // 1. Subtle horizontal scanlines spaced crisply so clue numbers stay sharp
        val stepPx = 3.5.dp.toPx()
        val lineHeight = 1.25.dp.toPx()
        val scanlineColor = Color(0xFF02050B).copy(alpha = 0.22f * alpha)
        var y = 0f
        while (y < size.height) {
            drawRect(
                color = scanlineColor,
                topLeft = Offset(0f, y),
                size = Size(size.width, lineHeight),
            )
            y += stepPx
        }

        // 2. Slow vertical phosphor sweep band
        val bandHeight = size.height * 0.16f
        val bandCenter = size.height * sweepProgress
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    NeonCyan.copy(alpha = 0.075f * alpha),
                    Color.White.copy(alpha = 0.035f * alpha),
                    NeonCyan.copy(alpha = 0.055f * alpha),
                    Color.Transparent,
                ),
                startY = bandCenter - bandHeight / 2f,
                endY = bandCenter + bandHeight / 2f,
            ),
            topLeft = Offset(0f, bandCenter - bandHeight / 2f),
            size = Size(size.width, bandHeight),
        )

        // 3. Soft radial edge vignette framing the cyber-deck display
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Transparent,
                    Color(0xFF02060D).copy(alpha = 0.42f * alpha),
                ),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = size.maxDimension * 0.74f,
            ),
            size = size,
        )
    }
}

@Composable
private fun GridCell(
    pos: GridPos,
    cellSize: Dp,
    isWall: Boolean,
    isCore: Boolean,
    isRevealedFirewall: Boolean,
    isValidMove: Boolean,
    isPhaseMode: Boolean,
    isLaserTarget: Boolean,
    isMoveThreat: Boolean,
    isVisited: Boolean,
    isEmpCandidate: Boolean,
    clueCount: Int?,
    pulse: Float,
    rotation: Float,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    val bgColor = when {
        isWall -> CyberWallSurface
        isRevealedFirewall -> HazardCrimsonDeep.copy(alpha = 0.45f)
        isCore -> CoreEmerald.copy(alpha = 0.14f + 0.08f * pulse)
        isEmpCandidate -> EmpFrost.copy(alpha = 0.16f + 0.12f * pulse)
        isValidMove && isPhaseMode -> PhaseViolet.copy(alpha = 0.18f + 0.10f * pulse)
        isValidMove -> NeonCyan.copy(alpha = 0.08f + 0.07f * pulse)
        isLaserTarget -> HazardCrimson.copy(alpha = 0.10f + 0.08f * pulse)
        isMoveThreat -> HazardAmber.copy(alpha = 0.07f + 0.04f * pulse)
        isVisited -> CyberSurfaceElevated.copy(alpha = 0.92f)
        else -> CyberSurfaceElevated.copy(alpha = 0.56f)
    }
    val borderColor = when {
        isWall -> CyberWallEdge
        isRevealedFirewall -> HazardCrimson.copy(alpha = 0.78f)
        isCore -> CoreGold.copy(alpha = 0.7f + 0.25f * pulse)
        isEmpCandidate -> EmpFrost.copy(alpha = 0.95f)
        isValidMove && isPhaseMode -> PhaseViolet.copy(alpha = 0.85f)
        isValidMove -> NeonCyan.copy(alpha = 0.62f)
        isLaserTarget -> HazardCrimson.copy(alpha = 0.50f)
        isMoveThreat -> HazardAmber.copy(alpha = 0.38f)
        else -> CyberGridBorder
    }

    val cdText = stringResource(R.string.cd_grid_cell, pos.row + 1, pos.col + 1)

    Box(
        modifier = Modifier
            .size(cellSize)
            .clip(shape)
            .background(bgColor)
            .border(
                width = if (isValidMove || isEmpCandidate || isCore || isRevealedFirewall) 1.5.dp else 1.dp,
                color = borderColor,
                shape = shape,
            )
            .semantics { contentDescription = cdText }
            .testTag("cell_${pos.row}_${pos.col}")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = if (isPhaseMode) PhaseViolet else NeonCyan),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isWall -> WallVisual()
            isRevealedFirewall -> FirewallVisual(pulse = pulse)
            isCore -> CoreVisual(pulse = pulse, rotation = rotation)
            else -> {
                if (clueCount != null) {
                    ClueNumberIndicator(count = clueCount)
                }
                if (isValidMove) {
                    CornerBracketHint(
                        color = if (isPhaseMode) PhaseViolet else NeonCyan,
                        alpha = 0.55f + 0.35f * pulse,
                    )
                }
            }
        }
    }
}

@Composable
private fun WallVisual() {
    Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
        // Hardened block diagonal hazard hatching
        val spacing = 8.dp.toPx()
        var x = -size.height
        while (x < size.width + size.height) {
            drawLine(
                color = Color(0xFF283757),
                start = Offset(x, size.height),
                end = Offset(x + size.height, 0f),
                strokeWidth = 2.dp.toPx(),
            )
            x += spacing
        }
        drawRoundRect(
            color = CyberWallEdge.copy(alpha = 0.65f),
            cornerRadius = CornerRadius(4.dp.toPx()),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

@Composable
private fun FirewallVisual(pulse: Float) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(HazardCrimson.copy(alpha = 0.35f + 0.15f * pulse), Color.Transparent),
                ),
                radius = size.minDimension * 0.52f,
            )
        }
        Icon(
            imageVector = Icons.Rounded.LocalFireDepartment,
            contentDescription = stringResource(R.string.cd_firewall_node),
            tint = if (pulse > 0.5f) HazardAmber else HazardCrimson,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun CoreVisual(pulse: Float, rotation: Float) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * (0.30f + 0.06f * pulse)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CoreGold.copy(alpha = 0.45f), CoreEmerald.copy(alpha = 0.16f), Color.Transparent),
                ),
                radius = size.minDimension * 0.56f,
            )
            rotate(rotation) {
                val path = Path().apply {
                    moveTo(center.x, center.y - r * 1.25f)
                    lineTo(center.x + r * 1.25f, center.y)
                    lineTo(center.x, center.y + r * 1.25f)
                    lineTo(center.x - r * 1.25f, center.y)
                    close()
                }
                drawPath(
                    path = path,
                    color = CoreEmerald.copy(alpha = 0.85f),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            val inner = r * 0.72f
            val coreDiamond = Path().apply {
                moveTo(center.x, center.y - inner)
                lineTo(center.x + inner, center.y)
                lineTo(center.x, center.y + inner)
                lineTo(center.x - inner, center.y)
                close()
            }
            drawPath(
                path = coreDiamond,
                brush = Brush.linearGradient(colors = listOf(CoreGold, CoreEmerald)),
            )
            drawCircle(color = Color.White.copy(alpha = 0.85f), radius = r * 0.24f)
        }
    }
}

@Composable
private fun ClueNumberIndicator(count: Int) {
    val color = when {
        count == 0 -> TextMuted.copy(alpha = 0.55f)
        count == 1 -> NeonCyan.copy(alpha = 0.88f)
        count == 2 -> HazardAmber
        else -> HazardCrimson
    }
    if (count == 0) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .background(TextMuted.copy(alpha = 0.35f), RoundedCornerShape(50))
        )
    } else {
        Text(
            text = count.toString(),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = color,
        )
    }
}

@Composable
private fun CornerBracketHint(color: Color, alpha: Float) {
    Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
        val len = 6.dp.toPx()
        val stroke = 1.6.dp.toPx()
        val c = color.copy(alpha = alpha)
        // Top-left
        drawLine(c, Offset(0f, len), Offset(0f, 0f), stroke)
        drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke)
        // Top-right
        drawLine(c, Offset(size.width - len, 0f), Offset(size.width, 0f), stroke)
        drawLine(c, Offset(size.width, 0f), Offset(size.width, len), stroke)
        // Bottom-left
        drawLine(c, Offset(0f, size.height - len), Offset(0f, size.height), stroke)
        drawLine(c, Offset(0f, size.height), Offset(len, size.height), stroke)
        // Bottom-right
        drawLine(c, Offset(size.width - len, size.height), Offset(size.width, size.height), stroke)
        drawLine(c, Offset(size.width, size.height - len), Offset(size.width, size.height), stroke)
    }
}

@Composable
private fun AnimatedPlayerNode(
    pos: GridPos,
    cellSize: Dp,
    cellGap: Dp,
    isPhaseMode: Boolean,
    pulse: Float,
) {
    val targetX = (cellSize + cellGap) * pos.col
    val targetY = (cellSize + cellGap) * pos.row
    val animX by animateDpAsState(
        targetValue = targetX,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.78f),
        label = "player_x",
    )
    val animY by animateDpAsState(
        targetValue = targetY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.78f),
        label = "player_y",
    )
    val accent = if (isPhaseMode) PhaseViolet else NeonCyan

    Box(
        modifier = Modifier
            .offset(x = animX, y = animY)
            .size(cellSize),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseR = size.minDimension * 0.34f
            // Outer glow ring
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.45f), Color.Transparent),
                ),
                radius = size.minDimension * (0.48f + 0.08f * pulse),
            )
            // Crisp hex node silhouette
            val hexPath = Path()
            for (i in 0 until 6) {
                val angle = (PI / 3.0) * i - PI / 6.0
                val px = center.x + (baseR * cos(angle)).toFloat()
                val py = center.y + (baseR * sin(angle)).toFloat()
                if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
            }
            hexPath.close()
            drawPath(
                path = hexPath,
                brush = Brush.linearGradient(colors = listOf(Color(0xFF0A2436), Color(0xFF0D1D30))),
            )
            drawPath(
                path = hexPath,
                color = accent,
                style = Stroke(width = 2.4.dp.toPx(), join = StrokeJoin.Round),
            )
            drawCircle(color = accent, radius = baseR * 0.42f)
            drawCircle(color = Color.White, radius = baseR * 0.18f)
        }
    }
}

@Composable
private fun AnimatedSentinelNode(
    sentinel: Sentinel,
    cellSize: Dp,
    cellGap: Dp,
    isEmpMode: Boolean,
    pulse: Float,
) {
    val targetX = (cellSize + cellGap) * sentinel.pos.col
    val targetY = (cellSize + cellGap) * sentinel.pos.row
    val animX by animateDpAsState(
        targetValue = targetX,
        animationSpec = spring(stiffness = 340f, dampingRatio = 0.80f),
        label = "sentinel_x_${sentinel.id}",
    )
    val animY by animateDpAsState(
        targetValue = targetY,
        animationSpec = spring(stiffness = 340f, dampingRatio = 0.80f),
        label = "sentinel_y_${sentinel.id}",
    )
    val isStunned = sentinel.stunTurns > 0
    val mainColor = when {
        isStunned -> EmpFrost
        isEmpMode -> EmpFrost
        else -> HazardCrimson
    }

    Box(
        modifier = Modifier
            .offset(x = animX, y = animY)
            .size(cellSize),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(mainColor.copy(alpha = 0.36f + 0.12f * pulse), Color.Transparent),
                ),
                radius = size.minDimension * 0.48f,
            )
            val r = size.minDimension * 0.31f
            drawCircle(
                color = Color(0xFF1A0E18),
                radius = r,
            )
            drawCircle(
                color = mainColor,
                radius = r,
                style = Stroke(width = if (isEmpMode) 2.8.dp.toPx() else 2.2.dp.toPx()),
            )
        }
        Icon(
            imageVector = if (isStunned) Icons.Rounded.AcUnit else Icons.Rounded.Radar,
            contentDescription = stringResource(R.string.cd_sentinel_node),
            tint = mainColor,
            modifier = Modifier.size(18.dp),
        )
        if (isStunned) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .background(Color(0xE60C2A44), RoundedCornerShape(4.dp))
                    .border(0.75.dp, EmpFrost, RoundedCornerShape(4.dp))
                    .padding(horizontal = 3.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "STUN",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmpFrost,
                    lineHeight = 8.sp,
                )
            }
        }
    }
}

private fun DrawScope.drawArrowChevrons(
    origin: Offset,
    direction: Direction,
    stepPx: Float,
    tileCount: Int,
    color: Color,
) {
    val chevronSize = 7.dp.toPx()
    val stroke = 2.2.dp.toPx()
    for (i in 1..tileCount) {
        val cx = origin.x + direction.dCol * stepPx * (i - 0.12f)
        val cy = origin.y + direction.dRow * stepPx * (i - 0.12f)
        val dx = direction.dCol.toFloat()
        val dy = direction.dRow.toFloat()
        val px = -dy
        val py = dx
        val tip = Offset(cx + dx * chevronSize * 0.6f, cy + dy * chevronSize * 0.6f)
        val wing1 = Offset(cx - dx * chevronSize * 0.5f + px * chevronSize * 0.7f, cy - dy * chevronSize * 0.5f + py * chevronSize * 0.7f)
        val wing2 = Offset(cx - dx * chevronSize * 0.5f - px * chevronSize * 0.7f, cy - dy * chevronSize * 0.5f - py * chevronSize * 0.7f)
        drawLine(color, wing1, tip, stroke, cap = StrokeCap.Round)
        drawLine(color, wing2, tip, stroke, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawMoveArrow(
    start: Offset,
    end: Offset,
    direction: Direction,
    color: Color,
) {
    val dx = direction.dCol.toFloat()
    val dy = direction.dRow.toFloat()
    val px = -dy
    val py = dx
    val arrowStart = Offset(start.x + dx * 16.dp.toPx(), start.y + dy * 16.dp.toPx())
    drawLine(color = color, start = arrowStart, end = end, strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
    val head = 6.5.dp.toPx()
    val wing1 = Offset(end.x - dx * head + px * head * 0.75f, end.y - dy * head + py * head * 0.75f)
    val wing2 = Offset(end.x - dx * head - px * head * 0.75f, end.y - dy * head - py * head * 0.75f)
    drawLine(color = color, start = wing1, end = end, strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
    drawLine(color = color, start = wing2, end = end, strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
}

private fun DrawScope.drawActiveLaser(
    beam: LaserBeamFlash,
    centerOf: (GridPos) -> Offset,
    cellPx: Float,
) {
    if (beam.tiles.isEmpty()) return
    val start = centerOf(beam.origin)
    val end = centerOf(beam.tiles.last())
    val outerWidth = if (beam.hitPlayer) cellPx * 0.56f else cellPx * 0.42f
    drawLine(
        color = HazardCrimson.copy(alpha = 0.55f),
        start = start,
        end = end,
        strokeWidth = outerWidth,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = HazardCrimson,
        start = start,
        end = end,
        strokeWidth = 7.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color.White,
        start = start,
        end = end,
        strokeWidth = 2.5.dp.toPx(),
        cap = StrokeCap.Round,
    )
}
