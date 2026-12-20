package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class TutorialDiagramType {
    OBJECTIVE,
    FIREWALLS,
    SENTINELS,
    ABILITIES,
    PROGRESSION,
}

@Composable
fun TutorialMiniDiagram(
    type: TutorialDiagramType,
    pulse: Float,
    rotation: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 260.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (type) {
            TutorialDiagramType.OBJECTIVE -> ObjectiveMiniBoard(pulse, rotation)
            TutorialDiagramType.FIREWALLS -> FirewallMiniBoard(pulse)
            TutorialDiagramType.SENTINELS -> SentinelMiniBoard(pulse)
            TutorialDiagramType.ABILITIES -> AbilitiesMiniBoard(pulse)
            TutorialDiagramType.PROGRESSION -> SectorScalingVisual(pulse)
        }
    }
}

@Composable
private fun ObjectiveMiniBoard(pulse: Float, rotation: Float) {
    MiniBoardFrame(accent = NeonCyan) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (row in 0..2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    for (col in 0..2) {
                        val isPlayer = row == 2 && col == 0
                        val isCore = row == 0 && col == 2
                        val isStep = (row == 2 && col == 1) || (row == 1 && col == 1) || (row == 0 && col == 1)
                        val isWall = row == 1 && col == 0
                        val borderColor = when {
                            isCore -> CoreGold.copy(alpha = 0.85f)
                            isPlayer -> NeonCyan
                            isStep -> NeonCyan.copy(alpha = 0.35f + 0.35f * pulse)
                            isWall -> CyberWallEdge
                            else -> CyberGridBorder
                        }
                        val bgColor = when {
                            isCore -> CoreEmerald.copy(alpha = 0.16f + 0.08f * pulse)
                            isPlayer -> NeonCyan.copy(alpha = 0.14f)
                            isStep -> NeonCyan.copy(alpha = 0.07f + 0.05f * pulse)
                            isWall -> CyberWallSurface
                            else -> CyberSurfaceElevated.copy(alpha = 0.6f)
                        }
                        MiniCell(bg = bgColor, border = borderColor, modifier = Modifier.weight(1f)) {
                            when {
                                isPlayer -> MiniPlayerHex(pulse)
                                isCore -> MiniCoreDiamond(pulse, rotation)
                                isWall -> MiniWallHatch()
                                isStep -> Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(NeonCyan.copy(alpha = 0.45f + 0.45f * pulse), CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }
        // Dashed route path hint overlay
        Canvas(modifier = Modifier.matchParentSize()) {
            val stepX = size.width / 3f
            val stepY = size.height / 3f
            fun center(r: Int, c: Int) = Offset(c * stepX + stepX / 2f, r * stepY + stepY / 2f)
            val route = Path().apply {
                moveTo(center(2, 0).x, center(2, 0).y)
                lineTo(center(2, 1).x, center(2, 1).y)
                lineTo(center(1, 1).x, center(1, 1).y)
                lineTo(center(0, 1).x, center(0, 1).y)
                lineTo(center(0, 2).x, center(0, 2).y)
            }
            drawPath(
                path = route,
                color = NeonCyan.copy(alpha = 0.45f + 0.35f * pulse),
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), phase = -pulse * 20f),
                ),
            )
        }
    }
}

@Composable
private fun FirewallMiniBoard(pulse: Float) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MiniBoardFrame(accent = HazardAmber) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                for (row in 0..2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        for (col in 0..2) {
                            val isFirewall = (row == 0 && col == 1) || (row == 1 && col == 2)
                            val clue = when (row to col) {
                                0 to 0 -> 1
                                0 to 2 -> 2
                                1 to 1 -> 2
                                2 to 2 -> 1
                                2 to 0 -> 0
                                else -> null
                            }
                            val isPlayer = row == 2 && col == 1
                            MiniCell(
                                bg = when {
                                    isFirewall -> HazardCrimsonDeep.copy(alpha = 0.5f)
                                    isPlayer -> NeonCyan.copy(alpha = 0.14f)
                                    else -> CyberSurfaceElevated.copy(alpha = 0.78f)
                                },
                                border = when {
                                    isFirewall -> HazardCrimson.copy(alpha = 0.85f)
                                    isPlayer -> NeonCyan.copy(alpha = 0.8f)
                                    clue != null && clue >= 2 -> HazardAmber.copy(alpha = 0.55f)
                                    clue == 1 -> NeonCyan.copy(alpha = 0.38f)
                                    else -> CyberGridBorder
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                when {
                                    isFirewall -> Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = if (pulse > 0.5f) HazardAmber else HazardCrimson,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    isPlayer -> MiniPlayerHex(pulse)
                                    clue == 0 -> Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .background(TextMuted.copy(alpha = 0.4f), CircleShape)
                                    )
                                    clue != null -> Text(
                                        text = clue.toString(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = if (clue >= 2) HazardAmber else NeonCyan,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        // Mini 3/3 Integrity bar callout
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(CyberSurface)
                .border(1.dp, CoreEmerald.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = CoreEmerald, modifier = Modifier.size(12.dp))
            Text("3/3", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            repeat(3) { idx ->
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(7.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (idx < 2) CoreEmerald else CoreEmerald.copy(alpha = 0.35f + 0.4f * pulse))
                )
            }
        }
    }
}

@Composable
private fun SentinelMiniBoard(pulse: Float) {
    MiniBoardFrame(accent = HazardCrimson) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (row in 0..2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    for (col in 0..2) {
                        val isLaserOrigin = row == 0 && col == 0
                        val isLaserLane = row == 0 && col in 1..2
                        val isMover = row == 2 && col == 0
                        val isMoveTarget = row == 2 && col == 1
                        val isPlayer = row == 1 && col == 2
                        MiniCell(
                            bg = when {
                                isLaserLane -> HazardCrimson.copy(alpha = 0.14f + 0.10f * pulse)
                                isMoveTarget -> HazardAmber.copy(alpha = 0.10f + 0.06f * pulse)
                                isPlayer -> NeonCyan.copy(alpha = 0.12f)
                                else -> CyberSurfaceElevated.copy(alpha = 0.65f)
                            },
                            border = when {
                                isLaserOrigin || isLaserLane -> HazardCrimson.copy(alpha = 0.65f)
                                isMover || isMoveTarget -> HazardAmber.copy(alpha = 0.55f)
                                isPlayer -> NeonCyan.copy(alpha = 0.75f)
                                else -> CyberGridBorder
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            when {
                                isLaserOrigin -> MiniSentinelBadge(HazardCrimson)
                                isMover -> MiniSentinelBadge(HazardAmber)
                                isPlayer -> MiniPlayerHex(pulse)
                            }
                        }
                    }
                }
            }
        }
        Canvas(modifier = Modifier.matchParentSize()) {
            val stepX = size.width / 3f
            val stepY = size.height / 3f
            // Top row 2-tile red laser scan beam
            val laserStart = Offset(stepX * 0.55f, stepY * 0.5f)
            val laserEnd = Offset(stepX * 2.75f, stepY * 0.5f)
            drawLine(
                color = HazardCrimson.copy(alpha = 0.30f + 0.25f * pulse),
                start = laserStart,
                end = laserEnd,
                strokeWidth = 18.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = HazardCrimson,
                start = laserStart,
                end = laserEnd,
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            // Laser chevrons
            for (i in 1..2) {
                val cx = stepX * (i + 0.5f)
                val cy = stepY * 0.5f
                val s = 6.dp.toPx()
                drawLine(Color.White.copy(alpha = 0.9f), Offset(cx - s, cy - s), Offset(cx + s * 0.4f, cy), 2.dp.toPx(), StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.9f), Offset(cx - s, cy + s), Offset(cx + s * 0.4f, cy), 2.dp.toPx(), StrokeCap.Round)
            }
            // Bottom row amber patrol move arrow
            val moveStart = Offset(stepX * 0.72f, stepY * 2.5f)
            val moveEnd = Offset(stepX * 1.48f, stepY * 2.5f)
            val head = 6.5.dp.toPx()
            drawLine(HazardAmber, moveStart, moveEnd, 2.8.dp.toPx(), StrokeCap.Round)
            drawLine(HazardAmber, Offset(moveEnd.x - head, moveEnd.y - head * 0.8f), moveEnd, 2.6.dp.toPx(), StrokeCap.Round)
            drawLine(HazardAmber, Offset(moveEnd.x - head, moveEnd.y + head * 0.8f), moveEnd, 2.6.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
private fun AbilitiesMiniBoard(pulse: Float) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // EMP Freeze card
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(CyberSurface)
                .border(1.2.dp, EmpFrost.copy(alpha = 0.55f + 0.3f * pulse), RoundedCornerShape(14.dp))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EmpFrost.copy(alpha = 0.14f + 0.08f * pulse))
                    .border(1.5.dp, EmpFrost, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = EmpFrost, modifier = Modifier.size(26.dp))
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0C2A44))
                    .border(0.8.dp, EmpFrost, RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text("STUN 1T", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = EmpFrost)
            }
            Text("EMP FREEZE", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        }

        // Phase Shift card
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(CyberSurface)
                .border(1.2.dp, PhaseViolet.copy(alpha = 0.55f + 0.3f * pulse), RoundedCornerShape(14.dp))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PhaseViolet.copy(alpha = 0.14f + 0.08f * pulse))
                    .border(1.5.dp, PhaseViolet, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val wallLeft = size.width * 0.40f
                    val wallWidth = size.width * 0.20f
                    drawRect(
                        color = CyberWallSurface,
                        topLeft = Offset(wallLeft, size.height * 0.38f),
                        size = androidx.compose.ui.geometry.Size(wallWidth, size.height * 0.52f),
                    )
                    drawRect(
                        color = CyberWallEdge,
                        topLeft = Offset(wallLeft, size.height * 0.38f),
                        size = androidx.compose.ui.geometry.Size(wallWidth, size.height * 0.52f),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    val arc = Path().apply {
                        moveTo(size.width * 0.12f, size.height * 0.72f)
                        quadraticTo(
                            size.width * 0.50f,
                            size.height * (0.04f + 0.08f * (1f - pulse)),
                            size.width * 0.88f,
                            size.height * 0.72f,
                        )
                    }
                    drawPath(
                        path = arc,
                        color = PhaseViolet,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawCircle(NeonCyan, radius = 3.5.dp.toPx(), center = Offset(size.width * 0.12f, size.height * 0.72f))
                    drawCircle(PhaseViolet, radius = 4.dp.toPx(), center = Offset(size.width * 0.88f, size.height * 0.72f))
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF23133D))
                    .border(0.8.dp, PhaseViolet, RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text("LEAP 2x", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = PhaseViolet)
            }
            Text("PHASE SHIFT", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        }
    }
}

@Composable
private fun SectorScalingVisual(pulse: Float) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CyberSurface)
            .border(1.2.dp, CoreEmerald.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SectorBadge("SEC 01", "2 Sentries", NeonCyan)
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
            SectorBadge("SEC 03", "3 Sentries", HazardAmber)
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
            SectorBadge("SEC 06+", "4 Sentries", HazardCrimson)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatusChip(
                icon = Icons.Rounded.AcUnit,
                label = "EMP 1x",
                accent = EmpFrost,
                modifier = Modifier.weight(1f),
            )
            StatusChip(
                icon = Icons.Rounded.Bolt,
                label = "PHASE 1x",
                accent = PhaseViolet,
                modifier = Modifier.weight(1f),
            )
            StatusChip(
                icon = Icons.Rounded.Refresh,
                label = "SEEDED",
                accent = CoreGold.copy(alpha = 0.75f + 0.25f * pulse),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SectorBadge(title: String, subtitle: String, accent: Color) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = accent)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), color = TextSecondary)
    }
}

@Composable
private fun StatusChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(CyberSurfaceElevated)
            .border(1.dp, CyberGridBorderBright, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextPrimary, maxLines = 1)
    }
}

@Composable
private fun MiniBoardFrame(
    accent: Color,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .widthIn(max = 210.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(shape)
            .background(Brush.linearGradient(listOf(CyberSurface, CyberVoid)))
            .border(1.4.dp, accent.copy(alpha = 0.55f), shape)
            .padding(10.dp),
        content = content,
    )
}

@Composable
private fun MiniCell(
    bg: Color,
    border: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.1.dp, border, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun MiniPlayerHex(pulse: Float) {
    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
        val r = size.minDimension * 0.40f
        drawCircle(
            brush = Brush.radialGradient(listOf(NeonCyan.copy(alpha = 0.45f), Color.Transparent)),
            radius = size.minDimension * (0.50f + 0.08f * pulse),
        )
        val path = Path()
        for (i in 0 until 6) {
            val angle = (PI / 3.0) * i - PI / 6.0
            val px = center.x + (r * cos(angle)).toFloat()
            val py = center.y + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        drawPath(path, Color(0xFF0A2436))
        drawPath(path, NeonCyan, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
        drawCircle(NeonCyan, radius = r * 0.4f)
        drawCircle(Color.White, radius = r * 0.16f)
    }
}

@Composable
private fun MiniCoreDiamond(pulse: Float, rotation: Float) {
    Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
        val r = size.minDimension * (0.34f + 0.05f * pulse)
        drawCircle(
            brush = Brush.radialGradient(listOf(CoreGold.copy(alpha = 0.42f), Color.Transparent)),
            radius = size.minDimension * 0.56f,
        )
        rotate(rotation) {
            val outer = Path().apply {
                moveTo(center.x, center.y - r * 1.2f)
                lineTo(center.x + r * 1.2f, center.y)
                lineTo(center.x, center.y + r * 1.2f)
                lineTo(center.x - r * 1.2f, center.y)
                close()
            }
            drawPath(outer, CoreEmerald, style = Stroke(width = 1.6.dp.toPx()))
        }
        val inner = Path().apply {
            moveTo(center.x, center.y - r * 0.72f)
            lineTo(center.x + r * 0.72f, center.y)
            lineTo(center.x, center.y + r * 0.72f)
            lineTo(center.x - r * 0.72f, center.y)
            close()
        }
        drawPath(inner, Brush.linearGradient(listOf(CoreGold, CoreEmerald)))
        drawCircle(Color.White.copy(alpha = 0.88f), radius = r * 0.2f)
    }
}

@Composable
private fun MiniSentinelBadge(color: Color) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .background(Color(0xFF1A0E18), CircleShape)
            .border(1.8.dp, color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Radar, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun MiniWallHatch() {
    Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
        val spacing = 7.dp.toPx()
        var x = -size.height
        while (x < size.width + size.height) {
            drawLine(
                color = Color(0xFF2E3F64),
                start = Offset(x, size.height),
                end = Offset(x + size.height, 0f),
                strokeWidth = 1.8.dp.toPx(),
            )
            x += spacing
        }
    }
}
