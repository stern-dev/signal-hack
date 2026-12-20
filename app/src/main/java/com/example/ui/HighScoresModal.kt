package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.DailyStatsSummary
import com.example.game.HighScoresSummary
import com.example.game.MAX_INTEGRITY
import com.example.game.SectorRecord
import com.example.ui.theme.CoreEmerald
import com.example.ui.theme.CoreGold
import com.example.ui.theme.CyberGridBorder
import com.example.ui.theme.CyberGridBorderBright
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.HazardCrimson
import com.example.ui.theme.HazardCrimsonDeep
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HighScoresModal(
    summary: HighScoresSummary,
    dailyStats: DailyStatsSummary = DailyStatsSummary(),
    onDismiss: () -> Unit,
    onClearScores: () -> Unit,
) {
    var confirmingClear by remember { mutableStateOf(false) }

    BackHandler {
        if (confirmingClear) {
            confirmingClear = false
        } else {
            onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDA050911))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(22.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(CyberSurfaceElevated, CyberSurface),
                    )
                )
                .border(
                    width = 1.6.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            CoreGold.copy(alpha = 0.72f),
                            CyberGridBorderBright,
                            NeonCyan.copy(alpha = 0.55f),
                        ),
                    ),
                    shape = shape,
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(CoreGold.copy(alpha = 0.16f))
                            .border(1.dp, CoreGold.copy(alpha = 0.65f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = CoreGold,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.scores_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = CoreGold,
                        )
                        Text(
                            text = stringResource(R.string.scores_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan.copy(alpha = 0.8f),
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_scores_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_scores),
                        tint = TextSecondary,
                    )
                }
            }

            // 3-Column Summary KPI Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScoreKpiCard(
                    label = stringResource(R.string.scores_kpi_best_sector),
                    value = summary.bestLevel.toString().padStart(2, '0'),
                    accent = CoreGold,
                    modifier = Modifier.weight(1f),
                )
                ScoreKpiCard(
                    label = stringResource(R.string.scores_kpi_fewest_turns),
                    value = summary.globalFewestTurns?.toString()?.padStart(2, '0') ?: "--",
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f),
                )
                ScoreKpiCard(
                    label = stringResource(R.string.scores_kpi_cleared),
                    value = summary.totalCleared.toString().padStart(2, '0'),
                    accent = CoreEmerald,
                    modifier = Modifier.weight(1f),
                )
            }

            // Daily Challenge KPI Strip
            Text(
                text = stringResource(R.string.daily_archive_label),
                style = MaterialTheme.typography.labelSmall,
                color = CoreGold.copy(alpha = 0.85f),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScoreKpiCard(
                    label = stringResource(R.string.daily_kpi_streak),
                    value = dailyStats.currentStreak.toString().padStart(2, '0'),
                    accent = CoreGold,
                    modifier = Modifier.weight(1f),
                )
                ScoreKpiCard(
                    label = stringResource(R.string.daily_kpi_today),
                    value = dailyStats.todayBestTurns?.toString()?.padStart(2, '0') ?: "--",
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f),
                )
                ScoreKpiCard(
                    label = stringResource(R.string.daily_kpi_days),
                    value = dailyStats.totalDaysCleared.toString().padStart(2, '0'),
                    accent = CoreEmerald,
                    modifier = Modifier.weight(1f),
                )
            }

            // Section Title + Ledger
            Text(
                text = stringResource(R.string.scores_section_ledger),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )

            if (summary.sectorRecords.isEmpty()) {
                EmptyScoresState()
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A101D))
                        .border(1.dp, CyberGridBorder, RoundedCornerShape(12.dp)),
                ) {
                    // Sticky column header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberSurfaceElevated.copy(alpha = 0.72f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.scores_col_sector),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            modifier = Modifier.weight(0.9f),
                        )
                        Text(
                            text = stringResource(R.string.scores_col_turns),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.9f),
                        )
                        Text(
                            text = stringResource(R.string.scores_col_integrity),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(0.9f),
                        )
                        Text(
                            text = stringResource(R.string.scores_col_seed),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1.1f),
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                    ) {
                        itemsIndexed(summary.sectorRecords, key = { _, rec -> rec.level }) { index, record ->
                            SectorRecordRow(
                                record = record,
                                isFastestGlobal = record.fewestTurns == summary.globalFewestTurns,
                                altBackground = index % 2 == 1,
                            )
                        }
                    }
                }
            }

            // Inline Clear Scores / Confirmation Footer
            val hasData = summary.sectorRecords.isNotEmpty() || summary.totalCleared > 0 || summary.bestLevel > 1
            if (hasData) {
                AnimatedContent(
                    targetState = confirmingClear,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "clear_scores_confirm",
                ) { isConfirming ->
                    if (isConfirming) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(HazardCrimsonDeep.copy(alpha = 0.28f))
                                .border(1.dp, HazardCrimson.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.scores_clear_confirm_prompt),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = { confirmingClear = false },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cancel_clear_scores_button"),
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, CyberGridBorderBright),
                            ) {
                                Text(
                                    text = stringResource(R.string.btn_cancel),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                            Button(
                                onClick = {
                                    confirmingClear = false
                                    onClearScores()
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("confirm_clear_scores_button"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HazardCrimson,
                                    contentColor = TextPrimary,
                                ),
                            ) {
                                Text(
                                    text = stringResource(R.string.scores_clear_confirm_yes),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { confirmingClear = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("clear_scores_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, HazardCrimson.copy(alpha = 0.45f)),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = HazardCrimson,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.scores_clear_button),
                                style = MaterialTheme.typography.labelMedium,
                                color = HazardCrimson,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreKpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0A101D))
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = TextSecondary,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = accent,
            maxLines = 1,
        )
    }
}

@Composable
private fun SectorRecordRow(
    record: SectorRecord,
    isFastestGlobal: Boolean,
    altBackground: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (altBackground) CyberSurfaceElevated.copy(alpha = 0.28f) else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "S${record.level.toString().padStart(2, '0')}",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            color = CoreGold,
            modifier = Modifier.weight(0.9f),
        )
        Text(
            text = record.fewestTurns.toString().padStart(2, '0'),
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            color = if (isFastestGlobal) CoreEmerald else NeonCyan,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(0.9f),
        )
        Row(
            modifier = Modifier.weight(0.9f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = CoreEmerald,
                modifier = Modifier.size(11.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "${record.bestIntegrity}/$MAX_INTEGRITY",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
            )
        }
        Text(
            text = "#${record.seedCode}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.1f),
        )
    }
}

@Composable
private fun EmptyScoresState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0A101D))
            .border(1.dp, CyberGridBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Radar,
            contentDescription = null,
            tint = NeonCyan.copy(alpha = 0.65f),
            modifier = Modifier.size(30.dp),
        )
        Text(
            text = stringResource(R.string.scores_empty_title),
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.scores_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}
