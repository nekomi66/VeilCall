package com.nekomi66.veilcall.ui.screens

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nekomi66.veilcall.BatterySetupNavigator
import com.nekomi66.veilcall.FakeCallViewModel
import com.nekomi66.veilcall.R
import com.nekomi66.veilcall.RomFamily
import com.nekomi66.veilcall.SimProviderOption
import com.nekomi66.veilcall.showAndroid6Dialog
import com.nekomi66.veilcall.ui.components.AnimatedIcon
import com.nekomi66.veilcall.ui.components.ExpressiveButton
import com.nekomi66.veilcall.ui.components.ExpressiveCardShape
import com.nekomi66.veilcall.ui.components.ExpressiveSoftShape
import com.nekomi66.veilcall.ui.components.bouncyClick
import com.nekomi66.veilcall.ui.components.expressiveSpring

private fun String.asVeilCallBrand(): String =
    replace("Phony", "隐铃").replace("FakeCall", "隐铃")

@Composable
fun OnboardingScreen(
    viewModel: FakeCallViewModel,
    onRequestPermissions: () -> Unit,
    onFinish: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    val permissionsReady = state.hasRequiredPermissions
    val callingAccountReady = state.isProviderEnabled
    val exactAlarmsReady = viewModel.canScheduleExactAlarms()
    val batteryOptimizationReady = BatterySetupNavigator.isBatteryOptimizationDisabled(context)
    val romFamily = BatterySetupNavigator.detectRomFamily()
    val canFinish = permissionsReady && callingAccountReady
    val completedSteps = listOf(
        permissionsReady,
        callingAccountReady,
        exactAlarmsReady,
        batteryOptimizationReady
    ).count { it }

    var showSimProviderDialog by remember { mutableStateOf(false) }
    var simProviderOptions by remember { mutableStateOf<List<SimProviderOption>>(emptyList()) }
    var showAdbHelp by remember { mutableStateOf(false) }

    val legacyAdbCommand = stringResource(R.string.onboarding_adb_command)
    val telecomUiAdbCommand = stringResource(R.string.onboarding_adb_command_telecomui)
    val enableAccountAdbCommand = stringResource(R.string.onboarding_adb_enable_command)
    val shareLabel = stringResource(R.string.onboarding_adb_share).asVeilCallBrand()
    val shareChooserTitle = stringResource(R.string.onboarding_adb_share_chooser).asVeilCallBrand()
    val callingAccountsAdbCommand = remember(context) {
        resolveCallingAccountsAdbCommand(context, legacyAdbCommand, telecomUiAdbCommand)
    }

    fun finishSetup() {
        viewModel.completeOnboarding()
        onFinish()
    }

    val heroScale by animateFloatAsState(
        targetValue = if (canFinish) 1.02f else 1f,
        animationSpec = expressiveSpring(),
        label = "heroScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(
                top = 18.dp,
                bottom = 36.dp
            )
        ) {
            item {
                Column(
                    modifier = Modifier.graphicsLayer {
                        scaleX = heroScale
                        scaleY = heroScale
                    },
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "隐铃 · 初始引导",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.onboarding_title).asVeilCallBrand(),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.onboarding_subtitle).asVeilCallBrand(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                OnboardingProgressCard(
                    completedSteps = completedSteps,
                    totalSteps = 4,
                    requiredReady = canFinish,
                    stepStates = listOf(
                        "基础权限" to permissionsReady,
                        "通话账户" to callingAccountReady,
                        "精准定时" to exactAlarmsReady,
                        "后台保活" to batteryOptimizationReady
                    )
                )
            }

            item {
                FeatureCard()
            }

            item {
                PermissionCard(
                    stepBadge = "步骤 1 · 必需",
                    title = stringResource(R.string.permission_mic_title).asVeilCallBrand(),
                    subtitle = stringResource(R.string.permission_mic_subtitle).asVeilCallBrand(),
                    icon = Icons.Outlined.Mic,
                    isReady = permissionsReady,
                    actionLabel = stringResource(R.string.permission_mic_action).asVeilCallBrand(),
                    onAction = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRequestPermissions()
                    }
                )
            }

            item {
                PermissionCard(
                    stepBadge = "步骤 2 · 必需",
                    title = stringResource(R.string.permission_phone_title).asVeilCallBrand(),
                    subtitle = stringResource(R.string.permission_phone_subtitle).asVeilCallBrand(),
                    icon = Icons.Outlined.Phone,
                    isReady = callingAccountReady,
                    actionLabel = stringResource(R.string.permission_phone_action).asVeilCallBrand(),
                    onAction = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
                            showAndroid6Dialog(context)
                        } else {
                            val intent = viewModel.openCallingAccountsIntent()
                            runCatching { context.startActivity(intent) }
                        }
                    }
                )
            }

            item {
                PermissionCard(
                    stepBadge = "步骤 3 · 推荐",
                    title = stringResource(R.string.permission_alarms_title).asVeilCallBrand(),
                    subtitle = stringResource(R.string.permission_alarms_subtitle).asVeilCallBrand(),
                    icon = Icons.Outlined.AccessTime,
                    isReady = exactAlarmsReady,
                    actionLabel = stringResource(R.string.permission_alarms_action).asVeilCallBrand(),
                    onAction = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val intent = viewModel.openExactAlarmSettingsIntent()
                        runCatching { context.startActivity(intent) }
                    }
                )
            }

            item {
                BatteryOptimizationCard(
                    stepBadge = "步骤 4 · 推荐",
                    isReady = batteryOptimizationReady,
                    romFamily = romFamily,
                    onOpenSystemSettings = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        BatterySetupNavigator.openSystemBatteryOptimization(context)
                    },
                    onOpenRomSettings = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        BatterySetupNavigator.openOemBackgroundSettings(context)
                    }
                )
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = ExpressiveCardShape,
                    tonalElevation = 1.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(animationSpec = expressiveSpring())
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .bouncyClick(onClick = { showAdbHelp = !showAdbHelp })
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnimatedIcon(
                                imageVector = Icons.Outlined.AccountCircle,
                                contentDescription = null,
                                shape = CircleShape,
                                backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.onboarding_calling_accounts_help_title).asVeilCallBrand(),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (showAdbHelp) "点击收起 ADB 辅助命令" else "部分定制系统隐藏入口时可展开查看 ADB 命令",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (showAdbHelp) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(
                            visible = showAdbHelp,
                            enter = expandVertically(animationSpec = expressiveSpring()) + fadeIn(animationSpec = expressiveSpring()),
                            exit = shrinkVertically(animationSpec = expressiveSpring()) + fadeOut(animationSpec = expressiveSpring())
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                AdbCommandBlock(
                                    subtitle = stringResource(R.string.onboarding_calling_accounts_help_subtitle).asVeilCallBrand(),
                                    command = callingAccountsAdbCommand,
                                    shareLabel = shareLabel,
                                    onShare = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        shareCommand(context, callingAccountsAdbCommand, shareChooserTitle)
                                    }
                                )
                                AdbCommandBlock(
                                    title = stringResource(R.string.onboarding_adb_enable_title).asVeilCallBrand(),
                                    subtitle = stringResource(R.string.onboarding_adb_enable_subtitle).asVeilCallBrand(),
                                    command = enableAccountAdbCommand,
                                    shareLabel = shareLabel,
                                    onShare = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        shareCommand(context, enableAccountAdbCommand, shareChooserTitle)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item {
                AnimatedVisibility(
                    visible = canFinish,
                    enter = expandVertically(animationSpec = expressiveSpring()) + fadeIn(animationSpec = expressiveSpring()),
                    exit = shrinkVertically(animationSpec = expressiveSpring()) + fadeOut(animationSpec = expressiveSpring())
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = ExpressiveCardShape,
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatusCheckBadge(isReady = true)
                            Text(
                                text = stringResource(R.string.onboarding_all_set).asVeilCallBrand(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            item {
                ExpressiveButton(
                    label = if (canFinish) {
                        stringResource(R.string.onboarding_finish_setup).asVeilCallBrand()
                    } else {
                        stringResource(R.string.onboarding_finish_setup_needs_permissions).asVeilCallBrand()
                    },
                    onClick = {
                        val options = viewModel.loadSimProviderOptions()
                        simProviderOptions = options
                        showSimProviderDialog = true
                    },
                    enabled = canFinish,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ExpressiveCardShape)
                )
            }

            item {
                ExpressiveButton(
                    label = stringResource(R.string.onboarding_skip_setup).asVeilCallBrand(),
                    onClick = { finishSetup() },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ExpressiveCardShape)
                )
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showSimProviderDialog) {
        SimProviderPickerDialog(
            options = simProviderOptions,
            onSelect = { option ->
                viewModel.applySimProviderName(option)
                showSimProviderDialog = false
                finishSetup()
            },
            onKeepCurrent = {
                showSimProviderDialog = false
                finishSetup()
            },
            onDismiss = { showSimProviderDialog = false }
        )
    }
}

@Composable
private fun OnboardingProgressCard(
    completedSteps: Int,
    totalSteps: Int,
    requiredReady: Boolean,
    stepStates: List<Pair<String, Boolean>>
) {
    val progress by animateFloatAsState(
        targetValue = (completedSteps.toFloat() / totalSteps.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = expressiveSpring(),
        label = "onboardingProgress"
    )

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = ExpressiveCardShape,
        tonalElevation = 1.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (requiredReady) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "配置进度",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (requiredReady) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    contentColor = if (requiredReady) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ) {
                    Text(
                        text = if (requiredReady) "必需项已就绪 · $completedSteps/$totalSteps" else "已完成 $completedSteps/$totalSteps",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                strokeCap = StrokeCap.Round,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                stepStates.forEach { (label, ready) ->
                    val pillColor by animateColorAsState(
                        targetValue = if (ready) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        animationSpec = expressiveSpring(),
                        label = "stepPillColor"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (ready) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = expressiveSpring(),
                        label = "stepPillText"
                    )
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = pillColor
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (ready) Icons.Outlined.CheckCircle else Icons.Outlined.AccessTime,
                                contentDescription = null,
                                tint = textColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = textColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCheckBadge(
    isReady: Boolean,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isReady) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.errorContainer
        },
        animationSpec = expressiveSpring(),
        label = "statusBadgeBg"
    )
    val tintColor by animateColorAsState(
        targetValue = if (isReady) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onErrorContainer
        },
        animationSpec = expressiveSpring(),
        label = "statusBadgeTint"
    )
    val badgeScale by animateFloatAsState(
        targetValue = if (isReady) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "statusBadgeScale"
    )

    Box(
        modifier = modifier
            .size(42.dp)
            .graphicsLayer {
                scaleX = badgeScale
                scaleY = badgeScale
            }
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isReady,
            transitionSpec = {
                (scaleIn(animationSpec = expressiveSpring(), initialScale = 0.6f) + fadeIn(animationSpec = expressiveSpring())) togetherWith
                    (scaleOut(animationSpec = expressiveSpring(), targetScale = 0.6f) + fadeOut(animationSpec = expressiveSpring()))
            },
            label = "statusBadgeIcon"
        ) { ready ->
            Icon(
                imageVector = if (ready) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = tintColor
            )
        }
    }
}

@Composable
private fun AdbCommandBlock(
    subtitle: String,
    command: String,
    shareLabel: String,
    onShare: () -> Unit,
    title: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = ExpressiveSoftShape,
            tonalElevation = 1.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        ) {
            Text(
                text = command,
                style = MaterialTheme.typography.labelLarge,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(14.dp)
            )
        }
        ExpressiveButton(
            label = shareLabel,
            onClick = onShare,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun BatteryOptimizationCard(
    stepBadge: String,
    isReady: Boolean,
    romFamily: RomFamily,
    onOpenSystemSettings: () -> Unit,
    onOpenRomSettings: () -> Unit
) {
    val romHint = when (romFamily) {
        RomFamily.HYPER_OS_XIAOMI -> stringResource(R.string.permission_battery_rom_hint_hyperos)
        RomFamily.OXYGEN_OS_ONEPLUS -> stringResource(R.string.permission_battery_rom_hint_oxygenos)
        RomFamily.COLOR_OS_OPPO_REALME -> stringResource(R.string.permission_battery_rom_hint_coloros)
        RomFamily.ONE_UI_SAMSUNG -> stringResource(R.string.permission_battery_rom_hint_oneui)
        RomFamily.GENERIC -> stringResource(R.string.permission_battery_rom_hint_generic)
    }.asVeilCallBrand()

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = ExpressiveCardShape,
        tonalElevation = 1.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (isReady) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Text(
                    text = stepBadge,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedIcon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = null,
                    shape = CircleShape,
                    backgroundColor = MaterialTheme.colorScheme.surfaceContainer,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.permission_battery_title).asVeilCallBrand(),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.permission_battery_subtitle).asVeilCallBrand(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusCheckBadge(isReady = isReady)
            }
            Text(
                text = romHint,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ExpressiveButton(
                label = stringResource(R.string.permission_battery_system_action).asVeilCallBrand(),
                onClick = onOpenSystemSettings,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
            ExpressiveButton(
                label = stringResource(R.string.permission_battery_oem_action).asVeilCallBrand(),
                onClick = onOpenRomSettings,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun FeatureCard() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = ExpressiveCardShape,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.onboarding_features_title).asVeilCallBrand(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            FeatureRow(
                icon = Icons.Outlined.Phone,
                title = stringResource(R.string.feature_realistic_calls_title).asVeilCallBrand(),
                subtitle = stringResource(R.string.feature_realistic_calls_subtitle).asVeilCallBrand()
            )
            FeatureRow(
                icon = Icons.Outlined.AccessTime,
                title = stringResource(R.string.feature_quick_presets_title).asVeilCallBrand(),
                subtitle = stringResource(R.string.feature_quick_presets_subtitle).asVeilCallBrand()
            )
            FeatureRow(
                icon = Icons.Outlined.Settings,
                title = stringResource(R.string.feature_audio_ivr_title).asVeilCallBrand(),
                subtitle = stringResource(R.string.feature_audio_ivr_subtitle).asVeilCallBrand()
            )
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AnimatedIcon(
            imageVector = icon,
            contentDescription = null,
            shape = CircleShape,
            backgroundColor = MaterialTheme.colorScheme.surfaceContainer,
            tint = MaterialTheme.colorScheme.primary,
            isActive = true
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PermissionCard(
    stepBadge: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    isReady: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = ExpressiveCardShape,
        tonalElevation = 1.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (isReady) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isReady) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                contentColor = if (isReady) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            ) {
                Text(
                    text = stepBadge,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedIcon(
                    imageVector = icon,
                    contentDescription = null,
                    shape = CircleShape,
                    backgroundColor = MaterialTheme.colorScheme.surfaceContainer,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusCheckBadge(isReady = isReady)
            }
            ExpressiveButton(
                label = if (isReady) stringResource(R.string.permission_completed).asVeilCallBrand() else actionLabel,
                onClick = onAction,
                enabled = !isReady,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

/**
 * Returns the ADB command that opens the Calling Accounts screen on this device.
 *
 * Android 17 moved the calling-account settings activity out of
 * `com.android.server.telecom` and into `com.google.android.telecomui`
 * (see nekomi66/VeilCall#7). A plain ADB command can only target one component, so we
 * resolve which one actually exists on the device and show the matching command,
 * falling back to the legacy one when the new package is unavailable.
 */
private fun resolveCallingAccountsAdbCommand(
    context: Context,
    legacyCommand: String,
    telecomUiCommand: String
): String {
    val telecomUiComponent = ComponentName(
        "com.google.android.telecomui",
        "com.android.server.telecomui.settings.EnableAccountPreferenceActivity"
    )
    val intent = Intent(Intent.ACTION_MAIN).setComponent(telecomUiComponent)
    val resolved = runCatching {
        context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
    }.getOrNull()
    return if (resolved != null) telecomUiCommand else legacyCommand
}

private fun shareCommand(context: Context, command: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, command)
    }
    val chooser = Intent.createChooser(send, chooserTitle)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(chooser) }
}
