package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.game.GameMode
import com.example.game.SignalHackUiState
import com.example.ui.theme.CoreEmerald
import com.example.ui.theme.CoreGold
import com.example.ui.theme.CyberGridBorderBright
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.HazardCrimson
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun VictoryOverlay(
    state: SignalHackUiState,
    onNextSector: () -> Unit,
    onReplaySeed: () -> Unit,
    onShareDaily: () -> Unit = {},
    onPlayClassic: () -> Unit = {},
) {
    val isDaily = state.gameMode == GameMode.DAILY
    val dailyInfo = state.dailyChallenge
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD2060B14))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(22.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(colors = listOf(Color(0xFF0E2326), CyberSurface))
                )
                .border(1.8.dp, Brush.linearGradient(listOf(CoreGold, CoreEmerald)), shape)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(CoreGold.copy(alpha = 0.25f), CoreEmerald.copy(alpha = 0.25f))))
                    .border(1.5.dp, CoreGold, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Diamond,
                    contentDescription = null,
                    tint = CoreGold,
                    modifier = Modifier.size(30.dp),
                )
            }
            Text(
                text = if (isDaily) stringResource(R.string.daily_victory_title) else stringResource(R.string.victory_title),
                style = MaterialTheme.typography.headlineMedium,
                color = CoreGold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (isDaily && dailyInfo != null) {
                    stringResource(R.string.daily_victory_subtitle, dailyInfo.shortDateLabel, dailyInfo.seedCode)
                } else {
                    stringResource(R.string.victory_subtitle, state.level)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )

            if (isDaily && dailyInfo != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(CoreGold.copy(alpha = 0.14f))
                        .border(1.dp, CoreGold.copy(alpha = 0.52f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = dailyInfo.modifier.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = CoreGold,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutcomeMetric("TURNS", state.turn.toString().padStart(2, '0'), NeonCyan, Modifier.weight(1f))
                OutcomeMetric("INTEGRITY", "${state.integrity}/${state.maxIntegrity}", CoreEmerald, Modifier.weight(1f))
                if (isDaily) {
                    OutcomeMetric("STREAK", state.dailyStats.currentStreak.toString().padStart(2, '0'), CoreGold, Modifier.weight(1f))
                } else {
                    OutcomeMetric("BEST", maxOf(state.bestLevel, state.level).toString().padStart(2, '0'), CoreGold, Modifier.weight(1f))
                }
            }

            if (state.isNewRecordOnWin || state.restoredIntegrityOnWin) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.isNewRecordOnWin) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CoreGold.copy(alpha = 0.18f))
                                .border(1.dp, CoreGold.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                .testTag("new_record_badge")
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.scores_new_record),
                                style = MaterialTheme.typography.labelMedium,
                                color = CoreGold,
                            )
                        }
                    }
                    if (state.restoredIntegrityOnWin) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CoreEmerald.copy(alpha = 0.16f))
                                .border(1.dp, CoreEmerald.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.victory_integrity_restored),
                                style = MaterialTheme.typography.labelMedium,
                                color = CoreEmerald,
                            )
                        }
                    }
                }
            }

            if (isDaily) {
                Button(
                    onClick = onShareDaily,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("victory_share_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoreGold,
                        contentColor = TextOnNeon,
                    ),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.btn_share_run),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                Button(
                    onClick = onNextSector,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("next_sector_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoreEmerald,
                        contentColor = TextOnNeon,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.btn_next_sector),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            OutlinedButton(
                onClick = onReplaySeed,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("victory_replay_button"),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, CyberGridBorderBright),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text(
                    text = "${stringResource(R.string.btn_restart)} #${state.seedCode}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
            }

            if (isDaily) {
                TextButton(
                    onClick = onPlayClassic,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("victory_play_classic_button"),
                ) {
                    Text(
                        text = stringResource(R.string.btn_play_classic),
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan,
                    )
                }
            }
        }
    }
}

@Composable
fun DefeatOverlay(
    state: SignalHackUiState,
    onRetrySeed: () -> Unit,
    onNewSeed: () -> Unit,
    onPlayClassic: () -> Unit = {},
) {
    val isDaily = state.gameMode == GameMode.DAILY
    val dailyInfo = state.dailyChallenge
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD80A060C))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(22.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(colors = listOf(Color(0xFF240D16), CyberSurface))
                )
                .border(1.8.dp, HazardCrimson, shape)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(HazardCrimson.copy(alpha = 0.2f))
                    .border(1.5.dp, HazardCrimson, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = HazardCrimson,
                    modifier = Modifier.size(30.dp),
                )
            }
            Text(
                text = if (isDaily) stringResource(R.string.daily_defeat_title) else stringResource(R.string.defeat_title),
                style = MaterialTheme.typography.headlineMedium,
                color = HazardCrimson,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (isDaily && dailyInfo != null) {
                    stringResource(R.string.daily_defeat_subtitle, dailyInfo.shortDateLabel)
                } else {
                    stringResource(R.string.defeat_subtitle, state.level)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )

            if (isDaily && dailyInfo != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(CoreGold.copy(alpha = 0.14f))
                        .border(1.dp, CoreGold.copy(alpha = 0.52f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = dailyInfo.modifier.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = CoreGold,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isDaily && dailyInfo != null) {
                    OutcomeMetric("DAILY", dailyInfo.shortDateLabel, HazardAmber, Modifier.weight(1f))
                } else {
                    OutcomeMetric("SECTOR", state.level.toString().padStart(2, '0'), HazardAmber, Modifier.weight(1f))
                }
                OutcomeMetric("TURNS", state.turn.toString().padStart(2, '0'), NeonCyan, Modifier.weight(1f))
                OutcomeMetric("SEED", "#${state.seedCode}", TextPrimary, Modifier.weight(1f))
            }

            Button(
                onClick = onRetrySeed,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("defeat_retry_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HazardCrimson,
                    contentColor = TextPrimary,
                ),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(
                    text = stringResource(R.string.btn_restart),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            if (isDaily) {
                OutlinedButton(
                    onClick = onPlayClassic,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("defeat_play_classic_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = stringResource(R.string.btn_play_classic),
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan,
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onNewSeed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("defeat_new_seed_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                ) {
                    Icon(Icons.Rounded.Casino, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.btn_new_seed),
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan,
                    )
                }
            }
        }
    }
}

@Composable
private fun OutcomeMetric(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0A101D))
            .border(1.dp, CyberGridBorderBright.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = accent,
            maxLines = 1,
        )
    }
}
