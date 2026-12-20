package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.GridPos
import com.example.game.ParticleBurstEvent
import com.example.game.ParticleBurstKind
import com.example.ui.theme.CoreEmerald
import com.example.ui.theme.CoreGold
import com.example.ui.theme.EmpFrost
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.HazardCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PhaseViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val MATRIX_GLYPHS = "0123456789ABCDEFアイウエオカキクケコサシスセソタチツテトナニヌネノ"

private class RainColumn(
    var headY: Float,
    var speedPxPerSec: Float,
    var trailLength: Int,
    var isCyan: Boolean,
    var glyphSeed: Int,
    var phaseShift: Float,
)

/**
 * Subtle always-on Matrix digital code rain rendered via pure Compose Canvas.
 * Uses Android Paint monospace glyphs directly for low-overhead smooth animation.
 */
@Composable
fun MatrixRainBackground(modifier: Modifier = Modifier) {
    val frameTick = remember { mutableLongStateOf(0L) }
    val columns = remember { mutableListOf<RainColumn>() }
    val rng = remember { Random(0x51A1C0DEL) }

    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                for (col in columns) {
                    col.headY += col.speedPxPerSec * dt
                    col.phaseShift += dt
                }
                frameTick.longValue = nanos
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Trigger draw invalidation each animation frame
        val ignored = frameTick.longValue
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        val colSpacing = 22.dp.toPx()
        val fontSizePx = 12.5.dp.toPx()
        val lineStep = fontSizePx * 1.28f
        val desiredCount = (size.width / colSpacing).toInt().coerceIn(8, 56)
        textPaint.textSize = fontSizePx

        if (columns.size != desiredCount) {
            columns.clear()
            repeat(desiredCount) {
                columns.add(
                    RainColumn(
                        headY = rng.nextFloat() * size.height - size.height * 0.4f,
                        speedPxPerSec = (34f + rng.nextFloat() * 58f).dp.toPx(),
                        trailLength = 5 + rng.nextInt(9),
                        isCyan = rng.nextFloat() < 0.42f,
                        glyphSeed = rng.nextInt(10000),
                        phaseShift = rng.nextFloat() * 10f,
                    )
                )
            }
        }

        drawIntoCanvas { canvas ->
            val nativeCanvas = canvas.nativeCanvas
            columns.forEachIndexed { idx, col ->
                val x = idx * colSpacing + colSpacing / 2f
                val maxTailY = col.headY - col.trailLength * lineStep
                if (maxTailY > size.height + lineStep) {
                    col.headY = -rng.nextFloat() * size.height * 0.35f - lineStep
                    col.speedPxPerSec = (34f + rng.nextFloat() * 58f).dp.toPx()
                    col.trailLength = 5 + rng.nextInt(9)
                    col.isCyan = rng.nextFloat() < 0.42f
                    col.glyphSeed = rng.nextInt(10000)
                }

                val baseColor = if (col.isCyan) NeonCyan else CoreEmerald
                val flickerStep = (col.phaseShift * 5.2f).toInt()

                for (step in 0 until col.trailLength) {
                    val y = col.headY - step * lineStep
                    if (y < -lineStep || y > size.height + lineStep) continue

                    val fade = 1f - (step.toFloat() / col.trailLength)
                    val isHead = step == 0
                    val alpha = if (isHead) 0.28f else (fade * fade) * 0.16f
                    val color = if (isHead) {
                        Color(0xFFD8FFF8).copy(alpha = alpha)
                    } else {
                        baseColor.copy(alpha = alpha)
                    }
                    textPaint.color = color.toArgb()

                    val charIndex = ((col.glyphSeed + step * 17 + (if (isHead) flickerStep else flickerStep / 3))
                        .mod(MATRIX_GLYPHS.length))
                    val ch = MATRIX_GLYPHS[charIndex].toString()
                    nativeCanvas.drawText(ch, x, y, textPaint)
                }
            }
        }
        // Keep read of frameTick explicit
        if (ignored < 0L) return@Canvas
    }
}

private class ActiveParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    var maxLife: Float,
    var radiusPx: Float,
    val color: Color,
    val coreColor: Color,
    val drag: Float,
    val gravityPx: Float,
)

private class ActiveRing(
    val x: Float,
    val y: Float,
    var life: Float,
    val maxLife: Float,
    val startRadiusPx: Float,
    val endRadiusPx: Float,
    val color: Color,
    val strokeWidthPx: Float,
)

/**
 * Touch-passive glowing particle burst & shockwave ring renderer positioned inside TacticalGrid.
 * Automatically suspends its frame loop when no particles remain to minimize battery/GPU use.
 */
@Composable
fun ParticleBurstOverlay(
    events: List<ParticleBurstEvent>,
    cellSize: Dp,
    cellGap: Dp,
    modifier: Modifier = Modifier,
) {
    val particles = remember { mutableListOf<ActiveParticle>() }
    val rings = remember { mutableListOf<ActiveRing>() }
    val lastConsumedId = remember { mutableLongStateOf(0L) }
    val frameTick = remember { mutableLongStateOf(0L) }
    var isRunning by remember { mutableStateOf(false) }
    val rng = remember { Random(0xBEEFC0DEL) }

    // Remember cell metrics converted during draw for spawning at exact tile centers
    var stepPxCache by remember { mutableStateOf(0f) }
    var cellPxCache by remember { mutableStateOf(0f) }
    var densityCache by remember { mutableStateOf(1f) }

    LaunchedEffect(events) {
        if (events.isEmpty()) {
            // Sector restarted/reset — clear any leftover burst IDs
            if (lastConsumedId.longValue > 0L) {
                particles.clear()
                rings.clear()
                isRunning = false
            }
            return@LaunchedEffect
        }

        val newest = events.filter { it.id > lastConsumedId.longValue }
        if (newest.isEmpty()) return@LaunchedEffect

        // Wait a single frame if Canvas hasn't measured yet
        if (cellPxCache <= 0f) {
            withFrameNanos { }
        }
        val stepPx = stepPxCache
        val cellPx = cellPxCache
        val d = densityCache
        if (cellPx <= 0f) return@LaunchedEffect

        for (event in newest) {
            lastConsumedId.longValue = maxOf(lastConsumedId.longValue, event.id)
            val cx = event.pos.col * stepPx + cellPx / 2f
            val cy = event.pos.row * stepPx + cellPx / 2f
            spawnBurst(
                particles = particles,
                rings = rings,
                cx = cx,
                cy = cy,
                kind = event.kind,
                cellPx = cellPx,
                density = d,
                rng = rng,
            )
        }
        if (particles.isNotEmpty() || rings.isNotEmpty()) {
            isRunning = true
        }
    }

    LaunchedEffect(isRunning) {
        if (!isRunning) return@LaunchedEffect
        var lastNanos = 0L
        while (particles.isNotEmpty() || rings.isNotEmpty()) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos

                var i = particles.lastIndex
                while (i >= 0) {
                    val p = particles[i]
                    p.life += dt
                    if (p.life >= p.maxLife) {
                        particles.removeAt(i)
                    } else {
                        p.x += p.vx * dt
                        p.y += p.vy * dt
                        val damping = (1f - p.drag * dt).coerceAtLeast(0.1f)
                        p.vx *= damping
                        p.vy = p.vy * damping + p.gravityPx * dt
                    }
                    i--
                }

                var r = rings.lastIndex
                while (r >= 0) {
                    val ring = rings[r]
                    ring.life += dt
                    if (ring.life >= ring.maxLife) {
                        rings.removeAt(r)
                    }
                    r--
                }

                frameTick.longValue = nanos
            }
        }
        isRunning = false
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        cellPxCache = cellSize.toPx()
        stepPxCache = (cellSize + cellGap).toPx()
        densityCache = density

        // Trigger draw invalidation when running
        val tick = frameTick.longValue
        if (tick < 0L) return@Canvas

        for (ring in rings) {
            val t = (ring.life / ring.maxLife).coerceIn(0f, 1f)
            val eased = 1f - (1f - t) * (1f - t)
            val radius = ring.startRadiusPx + (ring.endRadiusPx - ring.startRadiusPx) * eased
            val alpha = (1f - t) * (1f - t) * 0.85f
            drawCircle(
                color = ring.color.copy(alpha = alpha),
                radius = radius,
                center = Offset(ring.x, ring.y),
                style = Stroke(width = ring.strokeWidthPx * (1f - t * 0.55f)),
            )
        }

        for (p in particles) {
            val t = (p.life / p.maxLife).coerceIn(0f, 1f)
            val alpha = (1f - t) * (1f - t * 0.3f)
            val currentR = p.radiusPx * (1f - t * 0.45f)
            val pos = Offset(p.x, p.y)
            // Outer neon halo
            drawCircle(
                color = p.color.copy(alpha = alpha * 0.48f),
                radius = currentR * 2.5f,
                center = pos,
            )
            // Crisp bright core
            drawCircle(
                color = p.coreColor.copy(alpha = alpha * 0.96f),
                radius = currentR,
                center = pos,
            )
        }
    }
}

private fun spawnBurst(
    particles: MutableList<ActiveParticle>,
    rings: MutableList<ActiveRing>,
    cx: Float,
    cy: Float,
    kind: ParticleBurstKind,
    cellPx: Float,
    density: Float,
    rng: Random,
) {
    when (kind) {
        ParticleBurstKind.MOVE -> {
            rings.add(
                ActiveRing(
                    x = cx, y = cy, life = 0f, maxLife = 0.36f,
                    startRadiusPx = cellPx * 0.14f, endRadiusPx = cellPx * 0.58f,
                    color = NeonCyan, strokeWidthPx = 2.2f * density,
                )
            )
            repeat(10) { idx ->
                val angle = (2.0 * PI * idx / 10.0) + (rng.nextDouble() - 0.5) * 0.35
                val speed = (36f + rng.nextFloat() * 62f) * density
                particles.add(
                    ActiveParticle(
                        x = cx, y = cy,
                        vx = (cos(angle) * speed).toFloat(),
                        vy = (sin(angle) * speed).toFloat(),
                        life = 0f, maxLife = 0.32f + rng.nextFloat() * 0.16f,
                        radiusPx = (2.0f + rng.nextFloat() * 1.4f) * density,
                        color = NeonCyan, coreColor = Color.White,
                        drag = 3.2f, gravityPx = 0f,
                    )
                )
            }
        }
        ParticleBurstKind.PHASE -> {
            rings.add(
                ActiveRing(
                    x = cx, y = cy, life = 0f, maxLife = 0.44f,
                    startRadiusPx = cellPx * 0.12f, endRadiusPx = cellPx * 0.72f,
                    color = PhaseViolet, strokeWidthPx = 2.6f * density,
                )
            )
            repeat(14) { idx ->
                val angle = (2.0 * PI * idx / 14.0) + (rng.nextDouble() - 0.5) * 0.4
                val speed = (46f + rng.nextFloat() * 88f) * density
                val accent = if (idx % 3 == 0) NeonCyan else PhaseViolet
                particles.add(
                    ActiveParticle(
                        x = cx, y = cy,
                        vx = (cos(angle) * speed).toFloat(),
                        vy = (sin(angle) * speed).toFloat(),
                        life = 0f, maxLife = 0.38f + rng.nextFloat() * 0.22f,
                        radiusPx = (2.2f + rng.nextFloat() * 1.8f) * density,
                        color = accent, coreColor = Color.White,
                        drag = 2.8f, gravityPx = -12f * density,
                    )
                )
            }
        }
        ParticleBurstKind.FIREWALL -> {
            rings.add(
                ActiveRing(
                    x = cx, y = cy, life = 0f, maxLife = 0.50f,
                    startRadiusPx = cellPx * 0.12f, endRadiusPx = cellPx * 0.92f,
                    color = HazardCrimson, strokeWidthPx = 3.4f * density,
                )
            )
            repeat(20) {
                val angle = rng.nextDouble() * 2.0 * PI
                val speed = (58f + rng.nextFloat() * 124f) * density
                val isAmber = rng.nextFloat() < 0.45f
                particles.add(
                    ActiveParticle(
                        x = cx, y = cy,
                        vx = (cos(angle) * speed).toFloat(),
                        vy = (sin(angle) * speed).toFloat(),
                        life = 0f, maxLife = 0.42f + rng.nextFloat() * 0.30f,
                        radiusPx = (2.4f + rng.nextFloat() * 2.3f) * density,
                        color = if (isAmber) HazardAmber else HazardCrimson,
                        coreColor = if (isAmber) Color(0xFFFFF3C4) else Color(0xFFFFDCE2),
                        drag = 2.6f, gravityPx = 45f * density,
                    )
                )
            }
        }
        ParticleBurstKind.EMP -> {
            rings.add(
                ActiveRing(
                    x = cx, y = cy, life = 0f, maxLife = 0.46f,
                    startRadiusPx = cellPx * 0.16f, endRadiusPx = cellPx * 0.86f,
                    color = EmpFrost, strokeWidthPx = 3.0f * density,
                )
            )
            rings.add(
                ActiveRing(
                    x = cx, y = cy, life = 0f, maxLife = 0.30f,
                    startRadiusPx = cellPx * 0.08f, endRadiusPx = cellPx * 0.52f,
                    color = Color.White, strokeWidthPx = 1.6f * density,
                )
            )
            repeat(16) { idx ->
                val angle = (2.0 * PI * idx / 16.0) + (rng.nextDouble() - 0.5) * 0.25
                val speed = (50f + rng.nextFloat() * 94f) * density
                particles.add(
                    ActiveParticle(
                        x = cx, y = cy,
                        vx = (cos(angle) * speed).toFloat(),
                        vy = (sin(angle) * speed).toFloat(),
                        life = 0f, maxLife = 0.36f + rng.nextFloat() * 0.22f,
                        radiusPx = (2.0f + rng.nextFloat() * 1.6f) * density,
                        color = EmpFrost, coreColor = Color.White,
                        drag = 3.4f, gravityPx = 0f,
                    )
                )
            }
        }
        ParticleBurstKind.CORE_VICTORY -> {
            rings.add(
                ActiveRing(
                    x = cx, y = cy, life = 0f, maxLife = 0.65f,
                    startRadiusPx = cellPx * 0.15f, endRadiusPx = cellPx * 1.25f,
                    color = CoreGold, strokeWidthPx = 3.4f * density,
                )
            )
            rings.add(
                ActiveRing(
                    x = cx, y = cy, life = 0f, maxLife = 0.48f,
                    startRadiusPx = cellPx * 0.12f, endRadiusPx = cellPx * 0.88f,
                    color = CoreEmerald, strokeWidthPx = 2.4f * density,
                )
            )
            repeat(28) { idx ->
                val angle = (2.0 * PI * idx / 28.0) + (rng.nextDouble() - 0.5) * 0.25
                val speed = (65f + rng.nextFloat() * 140f) * density
                val isGold = idx % 2 == 0
                particles.add(
                    ActiveParticle(
                        x = cx, y = cy,
                        vx = (cos(angle) * speed).toFloat(),
                        vy = (sin(angle) * speed).toFloat(),
                        life = 0f, maxLife = 0.55f + rng.nextFloat() * 0.35f,
                        radiusPx = (2.6f + rng.nextFloat() * 2.1f) * density,
                        color = if (isGold) CoreGold else CoreEmerald,
                        coreColor = Color.White,
                        drag = 2.1f, gravityPx = 28f * density,
                    )
                )
            }
        }
    }
}
