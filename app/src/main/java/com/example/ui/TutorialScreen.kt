package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.R
import com.example.ui.theme.CoreEmerald
import com.example.ui.theme.CyberGridBorderBright
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.HazardCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PhaseViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@Immutable
private data class TutorialSlide(
    val badgeRes: Int,
    val titleRes: Int,
    val bodyRes: Int,
    val tipRes: Int,
    val accent: Color,
    val diagramType: TutorialDiagramType,
)

private val tutorialSlides = listOf(
    TutorialSlide(
        badgeRes = R.string.tutorial_slide1_badge,
        titleRes = R.string.tutorial_slide1_title,
        bodyRes = R.string.tutorial_slide1_body,
        tipRes = R.string.tutorial_slide1_tip,
        accent = NeonCyan,
        diagramType = TutorialDiagramType.OBJECTIVE,
    ),
    TutorialSlide(
        badgeRes = R.string.tutorial_slide2_badge,
        titleRes = R.string.tutorial_slide2_title,
        bodyRes = R.string.tutorial_slide2_body,
        tipRes = R.string.tutorial_slide2_tip,
        accent = HazardAmber,
        diagramType = TutorialDiagramType.FIREWALLS,
    ),
    TutorialSlide(
        badgeRes = R.string.tutorial_slide3_badge,
        titleRes = R.string.tutorial_slide3_title,
        bodyRes = R.string.tutorial_slide3_body,
        tipRes = R.string.tutorial_slide3_tip,
        accent = HazardCrimson,
        diagramType = TutorialDiagramType.SENTINELS,
    ),
    TutorialSlide(
        badgeRes = R.string.tutorial_slide4_badge,
        titleRes = R.string.tutorial_slide4_title,
        bodyRes = R.string.tutorial_slide4_body,
        tipRes = R.string.tutorial_slide4_tip,
        accent = PhaseViolet,
        diagramType = TutorialDiagramType.ABILITIES,
    ),
    TutorialSlide(
        badgeRes = R.string.tutorial_slide5_badge,
        titleRes = R.string.tutorial_slide5_title,
        bodyRes = R.string.tutorial_slide5_body,
        tipRes = R.string.tutorial_slide5_tip,
        accent = CoreEmerald,
        diagramType = TutorialDiagramType.PROGRESSION,
    ),
)

@Composable
fun TutorialScreen(
    isReplay: Boolean,
    onSkip: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tutorialSlides.size })
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }

    val activeSlide = tutorialSlides[pagerState.currentPage]
    val activeAccent by animateColorAsState(
        targetValue = activeSlide.accent,
        animationSpec = tween(280),
        label = "tutorial_accent",
    )
    val isFirstPage = pagerState.currentPage == 0
    val isLastPage = pagerState.currentPage == tutorialSlides.lastIndex

    val infinite = rememberInfiniteTransition(label = "tutorial_anim")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "tutorial_pulse",
    )
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "tutorial_rotation",
    )

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else {
            onSkip()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CyberVoid)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionRight, Key.D -> {
                        if (!isLastPage) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                        true
                    }
                    Key.DirectionLeft, Key.A -> {
                        if (!isFirstPage) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                        true
                    }
                    Key.Escape -> {
                        onSkip()
                        true
                    }
                    Key.Enter, Key.Spacebar -> {
                        if (isLastPage) {
                            onComplete()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                        true
                    }
                    else -> true // Block game hotkeys while tutorial is active
                }
            },
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_cyber_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.30f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xD8090D16), Color(0xB8090D16), Color(0xEA090D16)),
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(vertical = 12.dp),
        ) {
            val isWideCard = maxWidth >= 680.dp || maxHeight < 560.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Header: BRIEFING label, step counter, and persistent SKIP button
                Row(
                    modifier = Modifier
                        .widthIn(max = if (isWideCard) 760.dp else 520.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(activeAccent, CircleShape)
                        )
                        Text(
                            text = "${stringResource(R.string.tutorial_briefing_label)} // ${(pagerState.currentPage + 1).toString().padStart(2, '0')} OF ${tutorialSlides.size.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelMedium,
                            color = activeAccent,
                        )
                    }

                    TextButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkip()
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tutorial_skip_button"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.tutorial_skip),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                        )
                    }
                }

                // Center: Swipeable multi-step tutorial cards
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = if (isWideCard) 32.dp else 20.dp),
                    pageSpacing = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("tutorial_pager"),
                ) { pageIndex ->
                    val slide = tutorialSlides[pageIndex]
                    val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction).absoluteValue
                    val scale = lerp(0.94f, 1f, 1f - pageOffset.coerceIn(0f, 1f))
                    val alpha = lerp(0.55f, 1f, 1f - pageOffset.coerceIn(0f, 1f))

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        TutorialCard(
                            slide = slide,
                            isWideCard = isWideCard,
                            pulse = pulse,
                            rotation = rotation,
                        )
                    }
                }

                // Footer: Step indicator pills + Back / Next (Start Hacking) controls
                Column(
                    modifier = Modifier
                        .widthIn(max = if (isWideCard) 760.dp else 520.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Animated dot pills
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(tutorialSlides.size) { index ->
                            val selected = index == pagerState.currentPage
                            val width by animateDpAsState(
                                targetValue = if (selected) 26.dp else 8.dp,
                                animationSpec = spring(dampingRatio = 0.72f),
                                label = "dot_width_$index",
                            )
                            val color by animateColorAsState(
                                targetValue = if (selected) activeAccent else TextMuted.copy(alpha = 0.45f),
                                animationSpec = tween(220),
                                label = "dot_color_$index",
                            )
                            val stepDesc = stringResource(R.string.tutorial_cd_step_indicator, index + 1, tutorialSlides.size)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(width = width, height = 8.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .semantics { contentDescription = stepDesc }
                                    .testTag("tutorial_dot_$index")
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            scope.launch { pagerState.animateScrollToPage(index) }
                                        },
                                    ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!isFirstPage) {
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                },
                                modifier = Modifier
                                    .weight(0.85f)
                                    .heightIn(min = 50.dp)
                                    .testTag("tutorial_back_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, CyberGridBorderBright),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.tutorial_back),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                )
                            }
                        }

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (isLastPage) {
                                    onComplete()
                                } else {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                }
                            },
                            modifier = Modifier
                                .weight(if (isFirstPage) 1f else 1.35f)
                                .heightIn(min = 50.dp)
                                .testTag(if (isLastPage) "tutorial_start_button" else "tutorial_next_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = activeAccent,
                                contentColor = TextOnNeon,
                            ),
                        ) {
                            Text(
                                text = when {
                                    isLastPage && isReplay -> stringResource(R.string.tutorial_resume_sector)
                                    isLastPage -> stringResource(R.string.tutorial_start_hacking)
                                    else -> stringResource(R.string.tutorial_next)
                                },
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isLastPage) Icons.Rounded.PlayArrow else Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialCard(
    slide: TutorialSlide,
    isWideCard: Boolean,
    pulse: Float,
    rotation: Float,
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .widthIn(max = if (isWideCard) 740.dp else 460.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(CyberSurfaceElevated.copy(alpha = 0.96f), CyberSurface.copy(alpha = 0.96f)),
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(slide.accent.copy(alpha = 0.72f), CyberGridBorderBright, slide.accent.copy(alpha = 0.35f)),
                ),
                shape = shape,
            )
            .padding(22.dp),
    ) {
        if (isWideCard) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.weight(0.95f),
                    contentAlignment = Alignment.Center,
                ) {
                    TutorialMiniDiagram(type = slide.diagramType, pulse = pulse, rotation = rotation)
                }
                TutorialTextBlock(
                    slide = slide,
                    centered = false,
                    modifier = Modifier.weight(1.05f),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(slide.accent.copy(alpha = 0.14f))
                        .border(1.dp, slide.accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(slide.badgeRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = slide.accent,
                    )
                }

                TutorialMiniDiagram(type = slide.diagramType, pulse = pulse, rotation = rotation)

                TutorialTextBlock(
                    slide = slide,
                    centered = true,
                    showBadge = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun TutorialTextBlock(
    slide: TutorialSlide,
    centered: Boolean,
    modifier: Modifier = Modifier,
    showBadge: Boolean = true,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showBadge) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(slide.accent.copy(alpha = 0.14f))
                    .border(1.dp, slide.accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(slide.badgeRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = slide.accent,
                )
            }
        }
        Text(
            text = stringResource(slide.titleRes),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        )
        Text(
            text = stringResource(slide.bodyRes),
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
            color = TextSecondary,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(slide.accent.copy(alpha = 0.10f))
                .border(1.dp, slide.accent.copy(alpha = 0.30f), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(slide.accent, CircleShape)
            )
            Text(
                text = stringResource(slide.tipRes),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = slide.accent,
            )
        }
    }
}
