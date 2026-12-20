package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PowerOff
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ActiveAbility
import com.example.game.DailyChallengeInfo
import com.example.game.DailyModifier
import com.example.game.GameMode
import com.example.game.SignalHackUiState
import com.example.game.StatusTone
import com.example.ui.theme.CoreEmerald
import com.example.ui.theme.CoreGold
import com.example.ui.theme.CyberGridBorder
import com.example.ui.theme.CyberGridBorderBright
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.EmpFrost
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.HazardCrimson
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PhaseViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TopBrandBar(
    seedCode: String,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            MiniSignalLogo()
            Column {
                Text(
                    text = "SIGNAL HACK",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(CoreEmerald, CircleShape)
                    )
                    Text(
                        text = "${stringResource(R.string.hud_seed_prefix)}$seedCode",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan.copy(alpha = 0.85f),
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.testTag("audio_toggle_button"),
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = stringResource(R.string.cd_audio_toggle),
                    tint = if (isMuted) TextMuted else NeonCyan,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(
                onClick = onOpenGuide,
                modifier = Modifier.testTag("guide_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = stringResource(R.string.cd_how_to_play),
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun MiniSignalLogo() {
    Canvas(modifier = Modifier.size(30.dp)) {
        val r = size.minDimension * 0.44f
        val path = Path()
        for (i in 0 until 6) {
            val angle = (PI / 3.0) * i - PI / 6.0
            val px = center.x + (r * cos(angle)).toFloat()
            val py = center.y + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        drawPath(
            path = path,
            brush = Brush.linearGradient(colors = listOf(Color(0xFF0A2436), Color(0xFF0A1D22))),
        )
        drawPath(
            path = path,
            brush = Brush.linearGradient(colors = listOf(NeonCyan, CoreEmerald)),
            style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round),
        )
        drawCircle(
            brush = Brush.linearGradient(colors = listOf(NeonCyan, CoreEmerald)),
            radius = r * 0.34f,
        )
    }
}

@Composable
fun TelemetryStrip(
    level: Int,
    integrity: Int,
    maxIntegrity: Int,
    turns: Int,
    gameMode: GameMode = GameMode.CLASSIC,
    dailyDateLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val isDaily = gameMode == GameMode.DAILY && dailyDateLabel != null
        HudStatCard(
            label = if (isDaily) stringResource(R.string.mode_daily) else stringResource(R.string.hud_level_label),
            value = if (isDaily) dailyDateLabel else level.toString().padStart(2, '0'),
            accent = CoreGold,
            compactValue = isDaily,
            modifier = Modifier.weight(0.95f),
        )
        IntegrityHudCard(
            integrity = integrity,
            maxIntegrity = maxIntegrity,
            modifier = Modifier.weight(1.3f),
        )
        HudStatCard(
            label = stringResource(R.string.hud_turns_label),
            value = turns.toString().padStart(2, '0'),
            accent = NeonCyan,
            modifier = Modifier.weight(0.85f),
        )
    }
}

@Composable
private fun HudStatCard(
    label: String,
    value: String,
    accent: Color,
    compactValue: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(CyberSurface.copy(alpha = 0.88f))
            .border(1.dp, CyberGridBorderBright.copy(alpha = 0.7f), shape)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compactValue) 14.sp else 18.sp,
            color = accent,
            maxLines = 1,
        )
    }
}

@Composable
private fun IntegrityHudCard(
    integrity: Int,
    maxIntegrity: Int,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val barColor by animateColorAsState(
        targetValue = when {
            integrity >= 3 -> CoreEmerald
            integrity == 2 -> HazardAmber
            else -> HazardCrimson
        },
        animationSpec = tween(250),
        label = "integrity_color",
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(CyberSurface.copy(alpha = 0.88f))
            .border(1.dp, CyberGridBorderBright.copy(alpha = 0.7f), shape)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = barColor,
                modifier = Modifier.size(11.dp),
            )
            Text(
                text = "${stringResource(R.string.hud_integrity_label)} $integrity/$maxIntegrity",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            for (i in 0 until maxIntegrity) {
                val active = i < integrity
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (active) barColor else CyberSurfaceElevated
                        )
                        .border(
                            width = 0.75.dp,
                            color = if (active) Color.White.copy(alpha = 0.3f) else CyberGridBorder,
                            shape = RoundedCornerShape(3.dp),
                        )
                )
            }
        }
    }
}

@Composable
fun StatusBanner(
    message: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
) {
    val accent = when (tone) {
        StatusTone.INFO -> TextSecondary
        StatusTone.ACCENT -> NeonCyan
        StatusTone.WARNING -> HazardAmber
        StatusTone.DANGER -> HazardCrimson
        StatusTone.SUCCESS -> CoreEmerald
    }
    val bg = when (tone) {
        StatusTone.INFO -> CyberSurface.copy(alpha = 0.72f)
        StatusTone.ACCENT -> NeonCyan.copy(alpha = 0.10f)
        StatusTone.WARNING -> HazardAmber.copy(alpha = 0.12f)
        StatusTone.DANGER -> HazardCrimson.copy(alpha = 0.15f)
        StatusTone.SUCCESS -> CoreEmerald.copy(alpha = 0.15f)
    }
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(1.dp, accent.copy(alpha = 0.38f), shape)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(accent, CircleShape)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
            color = if (tone == StatusTone.INFO) TextPrimary else accent,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun OverclockActionBar(
    state: SignalHackUiState,
    onEmpClick: () -> Unit,
    onPhaseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AbilityButton(
            title = stringResource(R.string.action_emp_title),
            subtitle = if (state.activeAbility == ActiveAbility.EMP_FREEZE) {
                stringResource(R.string.action_emp_active)
            } else {
                stringResource(R.string.action_emp_subtitle)
            },
            charges = state.empCharges,
            armed = state.activeAbility == ActiveAbility.EMP_FREEZE,
            accent = EmpFrost,
            icon = Icons.Rounded.AcUnit,
            testTag = "emp_ability_button",
            onClick = onEmpClick,
            modifier = Modifier.weight(1f),
        )
        AbilityButton(
            title = stringResource(R.string.action_phase_title),
            subtitle = if (state.activeAbility == ActiveAbility.PHASE_SHIFT) {
                stringResource(R.string.action_phase_active)
            } else {
                stringResource(R.string.action_phase_subtitle)
            },
            charges = state.phaseCharges,
            armed = state.activeAbility == ActiveAbility.PHASE_SHIFT,
            accent = PhaseViolet,
            icon = Icons.Rounded.Bolt,
            testTag = "phase_ability_button",
            onClick = onPhaseClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun AbilityButton(
    title: String,
    subtitle: String,
    charges: Int,
    armed: Boolean,
    accent: Color,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val available = charges > 0
    val shape = RoundedCornerShape(14.dp)
    val bgColor = when {
        armed -> accent.copy(alpha = 0.22f)
        available -> CyberSurfaceElevated
        else -> CyberSurface.copy(alpha = 0.5f)
    }
    val borderColor = when {
        armed -> accent
        available -> accent.copy(alpha = 0.48f)
        else -> CyberGridBorder
    }

    Column(
        modifier = modifier
            .heightIn(min = 66.dp)
            .clip(shape)
            .background(bgColor)
            .border(width = if (armed) 2.dp else 1.2.dp, color = borderColor, shape = shape)
            .testTag(testTag)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = accent),
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (available || armed) accent else TextMuted,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
                    color = if (available || armed) TextPrimary else TextMuted,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (available) accent.copy(alpha = 0.18f) else CyberGridBorder.copy(alpha = 0.45f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            ) {
                Text(
                    text = if (armed) "ARMED" else if (available) "${charges}x" else "0x",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = if (available || armed) accent else TextMuted,
                )
            }
        }
        Text(
            text = if (available || armed) subtitle else stringResource(R.string.action_spent),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (armed) accent else TextSecondary.copy(alpha = if (available) 0.9f else 0.55f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun UtilityActionRow(
    isDailyMode: Boolean,
    onRestart: () -> Unit,
    onNewSeed: () -> Unit,
    onShareDaily: () -> Unit,
    onScores: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CompactCyberButton(
            label = stringResource(R.string.btn_restart),
            icon = Icons.Rounded.Refresh,
            accent = TextPrimary,
            testTag = "restart_button",
            onClick = onRestart,
            modifier = Modifier.weight(1f),
        )
        if (isDailyMode) {
            CompactCyberButton(
                label = stringResource(R.string.btn_share),
                icon = Icons.Rounded.Share,
                accent = CoreGold,
                testTag = "share_daily_button",
                onClick = onShareDaily,
                modifier = Modifier.weight(1.1f),
            )
        } else {
            CompactCyberButton(
                label = stringResource(R.string.btn_new_seed),
                icon = Icons.Rounded.Casino,
                accent = NeonCyan,
                testTag = "new_seed_button",
                onClick = onNewSeed,
                modifier = Modifier.weight(1.1f),
            )
        }
        CompactCyberButton(
            label = stringResource(R.string.btn_scores),
            icon = Icons.Rounded.EmojiEvents,
            accent = CoreGold,
            testTag = "scores_button",
            onClick = onScores,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CompactCyberButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(CyberSurface.copy(alpha = 0.85f))
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .testTag(testTag)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = accent),
                onClick = onClick,
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            maxLines = 1,
        )
    }
}

@Composable
fun CompactLegendRow(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendChip(color = NeonCyan, label = stringResource(R.string.legend_player))
        LegendChip(color = CoreGold, label = stringResource(R.string.legend_core))
        LegendChip(color = HazardAmber, label = stringResource(R.string.legend_firewall))
        LegendChip(color = HazardCrimson, label = stringResource(R.string.legend_sentinel))
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, RoundedCornerShape(2.dp))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
        )
    }
}

@Composable
fun GridHeaderRow(
    gameMode: GameMode,
    onSelectMode: (GameMode) -> Unit,
    firewallsTotal: Int,
    sentinelCount: Int,
    crtEnabled: Boolean,
    onToggleCrt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent by animateColorAsState(
        targetValue = if (crtEnabled) NeonCyan else TextMuted,
        animationSpec = tween(220),
        label = "crt_pill_accent",
    )
    val bgColor by animateColorAsState(
        targetValue = if (crtEnabled) NeonCyan.copy(alpha = 0.14f) else CyberSurface.copy(alpha = 0.72f),
        animationSpec = tween(220),
        label = "crt_pill_bg",
    )
    val pillShape = RoundedCornerShape(999.dp)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Segmented CLASSIC | DAILY toggle pill
            Row(
                modifier = Modifier
                    .clip(pillShape)
                    .background(CyberSurface.copy(alpha = 0.86f))
                    .border(1.dp, CyberGridBorderBright.copy(alpha = 0.75f), pillShape)
                    .padding(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ModePillSegment(
                    label = stringResource(R.string.mode_classic),
                    selected = gameMode == GameMode.CLASSIC,
                    accent = NeonCyan,
                    testTag = "mode_classic_button",
                    onClick = { onSelectMode(GameMode.CLASSIC) },
                )
                ModePillSegment(
                    label = stringResource(R.string.mode_daily),
                    selected = gameMode == GameMode.DAILY,
                    accent = CoreGold,
                    testTag = "mode_daily_button",
                    onClick = { onSelectMode(GameMode.DAILY) },
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(pillShape)
                    .background(bgColor)
                    .border(
                        width = 1.dp,
                        color = if (crtEnabled) NeonCyan.copy(alpha = 0.62f) else CyberGridBorderBright,
                        shape = pillShape,
                    )
                    .testTag("crt_toggle_button")
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = NeonCyan),
                        onClick = onToggleCrt,
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tv,
                        contentDescription = stringResource(R.string.cd_crt_toggle),
                        tint = accent,
                        modifier = Modifier.size(12.dp),
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(if (crtEnabled) NeonCyan else TextMuted.copy(alpha = 0.5f), CircleShape)
                    )
                    Text(
                        text = if (crtEnabled) {
                            stringResource(R.string.crt_on_label)
                        } else {
                            stringResource(R.string.crt_off_label)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = accent,
                        maxLines = 1,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.grid_network_label),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = TextMuted,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = HazardAmber,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = "$firewallsTotal FW",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = HazardAmber,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = null,
                        tint = HazardCrimson,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = "$sentinelCount S",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = HazardCrimson,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModePillSegment(
    label: String,
    selected: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val pillShape = RoundedCornerShape(999.dp)
    val bg by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.20f) else Color.Transparent,
        animationSpec = tween(200),
        label = "mode_pill_bg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) accent else TextSecondary,
        animationSpec = tween(200),
        label = "mode_pill_fg",
    )
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(pillShape)
            .background(bg)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) accent.copy(alpha = 0.68f) else Color.Transparent,
                shape = pillShape,
            )
            .testTag(testTag)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = accent),
                onClick = onClick,
            )
            .padding(horizontal = 11.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = textColor,
            maxLines = 1,
        )
    }
}

@Composable
fun DailyModifierBanner(
    info: DailyChallengeInfo,
    streak: Int,
    todayCleared: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val mod = info.modifier
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        CoreGold.copy(alpha = 0.14f),
                        CyberSurface.copy(alpha = 0.90f),
                        HazardAmber.copy(alpha = 0.10f),
                    )
                )
            )
            .border(
                width = 1.1.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        CoreGold.copy(alpha = 0.68f),
                        HazardAmber.copy(alpha = 0.42f),
                    )
                ),
                shape = shape,
            )
            .testTag("daily_modifier_banner")
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(CoreGold.copy(alpha = 0.18f))
                .border(1.dp, CoreGold.copy(alpha = 0.55f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = dailyModifierIcon(mod),
                contentDescription = null,
                tint = CoreGold,
                modifier = Modifier.size(18.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = mod.title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = CoreGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${info.shortDateLabel} • #${info.seedCode}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
            Text(
                text = mod.ruleSummary,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextPrimary.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (todayCleared) CoreEmerald.copy(alpha = 0.18f) else CoreGold.copy(alpha = 0.14f)
                )
                .border(
                    width = 1.dp,
                    color = if (todayCleared) CoreEmerald.copy(alpha = 0.55f) else CoreGold.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(8.dp),
                )
                .padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = if (todayCleared) Icons.Rounded.CheckCircle else Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = if (todayCleared) CoreEmerald else CoreGold,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = "$streak",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (todayCleared) CoreEmerald else CoreGold,
            )
        }
    }
}

private fun dailyModifierIcon(modifier: DailyModifier): ImageVector = when (modifier) {
    DailyModifier.GLASS_KERNEL -> Icons.Rounded.BrokenImage
    DailyModifier.EMP_BLACKOUT -> Icons.Rounded.AcUnit
    DailyModifier.PHASE_LOCK -> Icons.Rounded.Bolt
    DailyModifier.SENTINEL_SURGE -> Icons.Rounded.Radar
    DailyModifier.FIREWALL_STORM -> Icons.Rounded.LocalFireDepartment
    DailyModifier.UNPLUGGED -> Icons.Rounded.PowerOff
    DailyModifier.OVERCHARGED_OPTICS -> Icons.Rounded.Visibility
}
