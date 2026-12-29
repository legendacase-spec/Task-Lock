package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppThemeMode
import com.example.data.model.BonusDurationOption
import com.example.ui.TaskLockUiState
import com.example.ui.TodayTaskItem
import com.example.ui.components.CountdownRingCard
import com.example.ui.components.MonthlyRewardDialog
import com.example.ui.components.TaskCheckRow
import com.example.ui.theme.JetBrainsMono
import com.example.util.DateUtils

@Composable
fun HomeScreen(
    state: TaskLockUiState,
    onToggleTask: (Long) -> Unit,
    onUnlockClick: () -> Unit,
    onLockNowClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTasksTab: () -> Unit,
    onPhotoProofRequested: (TodayTaskItem) -> Unit,
    onNoteRequested: (TodayTaskItem) -> Unit,
    onClaimMonthlyBonus: (BonusDurationOption) -> Unit,
    onDismissCoachBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var showRewardDialog by remember { mutableStateOf(false) }

    val darkTheme = when (state.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val heroDrawable = if (darkTheme) {
        R.drawable.img_calm_horizon_dark_1798552381414
    } else {
        R.drawable.img_calm_horizon_1798552364868
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(heroDrawable) else null

    val progressAnim by animateFloatAsState(
        targetValue = state.taskProgressFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "taskProgress",
    )

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Minimal Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TaskLock",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${state.headerDateLabel} · ${if (state.isWeekend) "Weekend goal" else "Weekday goal"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Open settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Hero Streak Card with bespoke serene horizon art
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    tonalElevation = 2.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp),
                    ) {
                        AsyncImage(
                            model = heroDrawable,
                            contentDescription = "Calm morning horizon",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = if (darkTheme) {
                                            listOf(
                                                Color.Black.copy(alpha = 0.25f),
                                                Color(0xFF0E1B22).copy(alpha = 0.88f),
                                            )
                                        } else {
                                            listOf(
                                                Color.White.copy(alpha = 0.15f),
                                                Color(0xFF143545).copy(alpha = 0.82f),
                                            )
                                        },
                                    ),
                                ),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(22.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFFF3C677),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "CURRENT STREAK",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = state.currentStreak.toString(),
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = Color.White,
                                        modifier = Modifier
                                            .alignByBaseline()
                                            .testTag("home_streak_number"),
                                    )
                                    Text(
                                        text = if (state.currentStreak == 1) "day" else "days",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.alignByBaseline(),
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = Color(0xFFF3C677),
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = "Best ${state.longestStreak}d",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Remaining Screen Time Countdown Card
            item {
                CountdownRingCard(
                    remainingSeconds = state.remainingSeconds,
                    totalLimitSeconds = state.totalLimitSeconds,
                    progressFraction = state.timeRemainingFraction,
                    isUnlocked = state.isPhoneUnlocked,
                    monthlyBonusActive = state.monthlyBonusActive,
                    monthlyBonusExpiresAtMillis = state.monthlyBonusExpiresAtMillis,
                    extraBonusSecondsToday = state.extraBonusSecondsToday,
                    onLockNowClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLockNowClick()
                    },
                )
            }

            // Optional coach tip when App Blocker isn't configured yet
            item {
                AnimatedVisibility(visible = !state.isAccessibilityEnabled && !state.coachBannerDismissed) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onOpenSettings),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Enable full app locking",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = "Mode: ${state.lockMode.label}. Tap to set up App Blocker.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                )
                            }
                            IconButton(onClick = onDismissCoachBanner) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss tip",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
            }

            // Monthly +30 Temporary Minutes Reward Card (when unclaimed)
            if (!state.monthlyBonusClaimedThisMonth) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { showRewardDialog = true }
                            .testTag("home_monthly_reward_card"),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.58f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(24.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Monthly +30m reward ready",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Text(
                                    text = "Temporary boost — resets to 45 min after today",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.82f),
                                )
                            }
                            Text(
                                text = "Claim",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                }
            }

            // Today's Required Tasks Section Header + Progress
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.hardModeEnabled && state.hardModeRound > 0) {
                                    "Round ${state.hardModeRound + 1} tasks"
                                } else {
                                    "Today’s tasks"
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "${state.completedSinceRelock} of ${state.requiredTasksToday} required done",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = onOpenTasksTab) {
                            Text("All 35+")
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progressAnim },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (state.completedSinceRelock >= state.requiredTasksToday) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                }
            }

            // Checklist Items
            items(state.todayChecklist, key = { it.task.id }) { item ->
                TaskCheckRow(
                    item = item,
                    onToggle = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleTask(item.task.id)
                    },
                    onPhotoProofClick = { onPhotoProofRequested(item) },
                    onNoteClick = { onNoteRequested(item) },
                )
            }
        }

        // Anchored Primary Unlock CTA
        val unlockReady = state.canUnlockPhone
        val btnScale by animateFloatAsState(
            targetValue = if (unlockReady) 1f else 0.985f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "unlockBtnScale",
        )
        val btnContainerColor by animateColorAsState(
            targetValue = when {
                state.isPhoneUnlocked -> MaterialTheme.colorScheme.secondaryContainer
                unlockReady -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            },
            label = "unlockBtnColor",
        )
        val btnContentColor by animateColorAsState(
            targetValue = when {
                state.isPhoneUnlocked -> MaterialTheme.colorScheme.onSecondaryContainer
                unlockReady -> MaterialTheme.colorScheme.onSecondary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            label = "unlockBtnContent",
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                            MaterialTheme.colorScheme.background,
                        ),
                    ),
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Button(
                onClick = {
                    if (unlockReady) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUnlockClick()
                    }
                },
                enabled = unlockReady,
                colors = ButtonDefaults.buttonColors(
                    containerColor = btnContainerColor,
                    contentColor = btnContentColor,
                    disabledContainerColor = btnContainerColor,
                    disabledContentColor = btnContentColor,
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .height(58.dp)
                    .scale(btnScale)
                    .testTag("unlock_phone_button"),
            ) {
                Icon(
                    imageVector = if (state.isPhoneUnlocked || unlockReady) {
                        Icons.Rounded.LockOpen
                    } else {
                        Icons.Rounded.Lock
                    },
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = when {
                        state.isPhoneUnlocked -> "Unlocked · ${DateUtils.formatCountdown(state.remainingSeconds)} left"
                        unlockReady -> "Unlock Phone"
                        state.tasksRemainingToUnlock == 1 -> "Complete 1 more task to unlock"
                        else -> "Complete ${state.tasksRemainingToUnlock} more tasks to unlock"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }

    if (showRewardDialog) {
        MonthlyRewardDialog(
            onClaim = { option ->
                showRewardDialog = false
                onClaimMonthlyBonus(option)
            },
            onDismiss = { showRewardDialog = false },
        )
    }
}
