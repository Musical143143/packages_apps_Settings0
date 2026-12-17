/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.aboutphone

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.os.SystemProperties
import android.provider.Settings
import android.text.BidiFormatter
import android.text.format.DateFormat
import android.text.format.Formatter
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.android.internal.logging.nano.MetricsProto.MetricsEvent
import com.android.settings.LegalSettings
import com.android.settings.R
import com.android.settings.core.SubSettingLauncher
import com.android.settings.deviceinfo.StorageDashboardFragment
import com.android.settings.deviceinfo.firmwareversion.FirmwareVersionSettings
import com.android.settings.deviceinfo.hardwareinfo.HardwareInfoFragment
import com.android.settings.wifi.tether.WifiDeviceNameTextValidator
import com.android.settingslib.DeviceInfoUtils
import com.android.settingslib.development.DevelopmentSettingsEnabler
import java.io.BufferedReader
import java.io.FileReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.settings.ZeroOneHubLink
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ExpressiveChip
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.ZeroOneExpressiveTheme
import org.zeroone.support.expressive.connectedItemShape
import org.zeroone.support.expressive.expressiveSquish
import org.zeroone.support.expressive.rememberHaptic
import org.zeroone.support.expressive.rememberTonePair

private const val PROP_ZEROONE_VERSION = "ro.zeroone.version"
private const val PROP_ZEROONE_RELEASE_TYPE = "ro.zeroone.releasetype"
private const val PROP_ZEROONE_BUILD_VARIANT = "ro.zeroone.build.variant"
private const val PROP_ZEROONE_MAINTAINER = "ro.zeroone.maintainer"
private const val PROP_VENDOR_SECURITY_PATCH = "ro.vendor.build.security_patch"
private const val PROP_BUILD_DATE_UTC = "ro.build.date.utc"

/** Reactive refresh handle so [AboutDevice] can trigger instant Compose updates. */
class AboutDeviceRefreshState {
    var tick by mutableIntStateOf(0)
        private set

    fun notifyChanged() {
        tick += 1
    }
}

/** Callback bridge from Compose UI to [AboutDevice] fragment host. */
interface AboutDeviceActions {
    fun onRequestRenameDevice(newName: String)
    fun onSecurityPatchClick()
    fun onBuildNumberClick()
}

/** Creates the ComposeView hosted by [AboutDevice]. */
fun createAboutDeviceComposeView(
    context: Context,
    refreshState: AboutDeviceRefreshState,
    actions: AboutDeviceActions,
): View = ComposeView(context).apply {
    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    setContent {
        ZeroOneExpressiveTheme {
            AboutDeviceScreen(
                refreshTick = refreshState.tick,
                actions = actions,
            )
        }
    }
}

private data class AboutDeviceSnapshot(
    val deviceName: String,
    val zeroOneVersion: String,
    val releaseType: String,
    val buildVariant: String,
    val buildDateShort: String,
    val maintainer: String,
    val androidVersion: String,
    val securityPatch: String,
    val securityPatchMonthShort: String,
    val vendorSecurityPatch: String,
    val buildNumber: String,
    val kernelShort: String,
    val kernelMajorMinor: String,
    val kernelFull: String,
    val socLabel: String,
    val ramGb: Int,
    val romGb: String,
    val batteryMah: Int,
    val displayResolution: String,
    val displayRefreshRate: String,
    val usedStorageFormatted: String,
    val totalStorageFormatted: String,
    val storageUsedFraction: Float,
    val devOptionsEnabled: Boolean,
    val canEditDeviceName: Boolean,
)

@Composable
private fun AboutDeviceScreen(
    refreshTick: Int,
    actions: AboutDeviceActions,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scrollState = rememberScrollState()
    val nestedScrollInterop = rememberNestedScrollInteropConnection()
    val haptic = rememberHaptic()

    var resumeTick by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf<AboutDeviceSnapshot?>(null) }
    var showFullKernel by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose { lifecycleOwner.lifecycle.removeObserver(lifecycleObserver) }
    }

    LaunchedEffect(context, refreshTick, resumeTick) {
        snapshot = withContext(Dispatchers.IO) { readAboutSnapshot(context) }
    }

    val data = snapshot ?: remember(context) { readFastPlaceholder(context) }
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollInterop)
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Editorial Hero Banner with diagonal stripe pattern, Official pill & big version numeral
            AboutEditorialHero(
                data = data,
                onRenameClick = {
                    if (data.canEditDeviceName) {
                        haptic(Haptic.CLICK)
                        showRenameDialog = true
                    }
                },
            )

            // 2. Three Tonal Quick-Stat Pills (Android / Patch / Kernel)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AboutStatPill(
                    value = data.androidVersion,
                    label = stringResource(R.string.about_bento_metric_android),
                    tone = ExpressiveTone.PRIMARY,
                    onClick = {
                        haptic(Haptic.CLICK)
                        launchSubSetting(
                            context,
                            FirmwareVersionSettings::class.java.name,
                            R.string.firmware_version,
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
                AboutStatPill(
                    value = data.securityPatchMonthShort.ifBlank { "--" },
                    label = stringResource(R.string.about_bento_metric_patch),
                    tone = ExpressiveTone.MINT,
                    onClick = {
                        haptic(Haptic.CLICK)
                        actions.onSecurityPatchClick()
                    },
                    modifier = Modifier.weight(1f),
                )
                AboutStatPill(
                    value = data.kernelMajorMinor,
                    label = stringResource(R.string.about_bento_metric_kernel),
                    tone = ExpressiveTone.TERTIARY,
                    onClick = {
                        haptic(Haptic.CLICK)
                        showFullKernel = !showFullKernel
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            // 3. Action Pills Row: Copy info & Open Hub
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HeroActionPill(
                    label = stringResource(R.string.zeroone_about_copy_info),
                    icon = Icons.Rounded.ContentCopy,
                    containerColor = if (isDark) colors.surfaceContainerHigh else colors.surfaceContainerLowest,
                    contentColor = colors.onSurface,
                    onClick = {
                        haptic(Haptic.CONFIRM)
                        val summaryText = buildString {
                            appendLine("Device: ${data.deviceName} (${Build.MODEL} / ${Build.DEVICE})")
                            appendLine("ZeroOne OS: ${formatZeroOneSummary(data)}")
                            appendLine("Android: ${data.androidVersion}")
                            if (data.securityPatch.isNotBlank()) {
                                appendLine("Security Patch: ${data.securityPatch}")
                            }
                            if (data.vendorSecurityPatch.isNotBlank()) {
                                appendLine("Vendor Patch: ${data.vendorSecurityPatch}")
                            }
                            if (data.maintainer.isNotBlank()) {
                                appendLine("Maintainer: ${data.maintainer}")
                            }
                            appendLine("Kernel: ${data.kernelShort}")
                            appendLine("Build: ${data.buildNumber}")
                            appendLine("Hardware: ${data.socLabel} · ${data.ramGb} GB RAM · ${data.romGb} GB")
                            if (data.batteryMah > 0) {
                                appendLine("Battery: ${data.batteryMah} mAh")
                            }
                            if (data.displayResolution.isNotBlank()) {
                                val disp = if (data.displayRefreshRate.isNotBlank()) {
                                    "${data.displayResolution} · ${data.displayRefreshRate}"
                                } else data.displayResolution
                                appendLine("Display: $disp")
                            }
                        }.trim()
                        copyToClipboard(context, context.getString(R.string.about_settings), summaryText)
                    },
                    modifier = Modifier.weight(1f),
                )
                HeroActionPill(
                    label = stringResource(R.string.zeroone_about_open_hub),
                    icon = Icons.Rounded.AutoAwesome,
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                    onClick = {
                        haptic(Haptic.CLICK)
                        runCatching { context.startActivity(ZeroOneHubLink.intent(null)) }
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            // 4. 2x2 Hardware Spec Cards (clean typographic grid)
            AboutHardwareGrid(
                data = data,
                onOpenHardware = {
                    haptic(Haptic.CLICK)
                    launchSubSetting(
                        context,
                        HardwareInfoFragment::class.java.name,
                        R.string.model_info,
                    )
                },
                onOpenStorage = {
                    haptic(Haptic.CLICK)
                    launchStorageSettings(context)
                },
                onCopySpec = { label, value ->
                    haptic(Haptic.CONFIRM)
                    copyToClipboard(context, label, value)
                },
            )

            // 5. Full-width Storage Bar Card
            AboutStorageBarCard(
                usedLabel = data.usedStorageFormatted,
                totalLabel = data.totalStorageFormatted,
                fraction = data.storageUsedFraction,
                onClick = {
                    haptic(Haptic.CLICK)
                    launchStorageSettings(context)
                },
            )

            // 6. SOFTWARE Connected Group (with dedicated circular Copy buttons on Kernel & Build number)
            val hasPatch = data.securityPatch.isNotBlank()
            val hasMaintainer = data.maintainer.isNotBlank()
            val softwareCount = 4 + (if (hasPatch) 1 else 0) + (if (hasMaintainer) 1 else 0)
            var swIdx = 0
            val zeroOneSummary = formatZeroOneSummary(data)
            val patchSummary = buildString {
                append(data.securityPatch)
                if (data.vendorSecurityPatch.isNotBlank()) {
                    append(" · ")
                    append(
                        stringResource(
                            R.string.about_bento_vendor_patch_suffix,
                            data.vendorSecurityPatch,
                        ),
                    )
                }
            }

            ConnectedGroup(label = stringResource(R.string.about_bento_section_software_short)) {
                AboutInfoRow(
                    title = stringResource(R.string.zeroone_about_zeroone_version),
                    summary = zeroOneSummary,
                    index = swIdx++,
                    count = softwareCount,
                    onClick = { runCatching { context.startActivity(ZeroOneHubLink.intent("about")) } },
                    onLongClick = {
                        copyToClipboard(
                            context,
                            context.getString(R.string.zeroone_about_zeroone_version),
                            zeroOneSummary,
                        )
                    },
                )
                AboutInfoRow(
                    title = stringResource(R.string.firmware_version),
                    summary = data.androidVersion,
                    index = swIdx++,
                    count = softwareCount,
                    onClick = {
                        launchSubSetting(
                            context,
                            FirmwareVersionSettings::class.java.name,
                            R.string.firmware_version,
                        )
                    },
                )
                if (hasPatch) {
                    AboutInfoRow(
                        title = stringResource(R.string.security_patch),
                        summary = patchSummary,
                        index = swIdx++,
                        count = softwareCount,
                        onClick = { actions.onSecurityPatchClick() },
                        onLongClick = {
                            copyToClipboard(
                                context,
                                context.getString(R.string.security_patch),
                                patchSummary,
                            )
                        },
                    )
                }
                AboutInfoRow(
                    title = stringResource(R.string.kernel_version),
                    summary = if (showFullKernel) data.kernelFull else data.kernelShort,
                    monoSummary = true,
                    index = swIdx++,
                    count = softwareCount,
                    onClick = { showFullKernel = !showFullKernel },
                    onCopyClick = {
                        copyToClipboard(
                            context,
                            context.getString(R.string.kernel_version),
                            data.kernelFull,
                        )
                    },
                )
                AboutInfoRow(
                    title = stringResource(R.string.build_number),
                    summary = data.buildNumber,
                    badge = if (data.devOptionsEnabled) {
                        stringResource(R.string.about_bento_dev_enabled_badge)
                    } else null,
                    monoSummary = true,
                    index = swIdx++,
                    count = softwareCount,
                    // Preserves 7-tap Developer Options unlock on the row itself!
                    onClick = {
                        actions.onBuildNumberClick()
                        resumeTick += 1
                    },
                    // Separate circular Copy button so copying never blocks 7-tap.
                    onCopyClick = {
                        copyToClipboard(
                            context,
                            context.getString(R.string.build_number),
                            data.buildNumber,
                        )
                    },
                )
                if (hasMaintainer) {
                    AboutInfoRow(
                        title = stringResource(R.string.about_bento_maintainer_title),
                        summary = data.maintainer,
                        index = swIdx,
                        count = softwareCount,
                        onClick = {
                            haptic(Haptic.CONFIRM)
                            copyToClipboard(
                                context,
                                context.getString(R.string.about_bento_maintainer_title),
                                data.maintainer,
                            )
                        },
                    )
                }
            }

            // 7. MORE Connected Group (Status & Legal)
            ConnectedGroup(label = stringResource(R.string.about_bento_section_more)) {
                AboutInfoRow(
                    title = stringResource(R.string.about_bento_status_title),
                    summary = stringResource(R.string.about_bento_status_summary),
                    index = 0,
                    count = 2,
                    onClick = {
                        launchSubSetting(
                            context,
                            MyDeviceInfoFragment::class.java.name,
                            R.string.about_bento_status_title,
                        )
                    },
                )
                AboutInfoRow(
                    title = stringResource(R.string.legal_information),
                    summary = stringResource(R.string.about_bento_legal_summary),
                    index = 1,
                    count = 2,
                    onClick = {
                        launchSubSetting(
                            context,
                            LegalSettings::class.java.name,
                            R.string.legal_information,
                        )
                    },
                )
            }
        }
    }

    if (showRenameDialog) {
        RenameDeviceDialog(
            currentName = data.deviceName,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                showRenameDialog = false
                if (newName != data.deviceName) {
                    actions.onRequestRenameDevice(newName)
                }
            },
        )
    }
}

@Composable
private fun AboutEditorialHero(
    data: AboutDeviceSnapshot,
    onRenameClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val isOfficial = data.releaseType.equals("OFFICIAL", ignoreCase = true)
    val heroStart = if (isDark) {
        lerp(colors.surfaceContainerHigh, colors.primaryContainer, 0.45f)
    } else {
        colors.primaryContainer
    }
    val heroEnd = if (isDark) {
        lerp(colors.surfaceContainer, colors.primaryContainer, 0.25f)
    } else {
        colors.secondaryContainer
    }
    val ink = if (isDark) colors.onSurface else colors.onPrimaryContainer
    val stripeColor = ink.copy(alpha = if (isDark) 0.06f else 0.08f)
    val officialBg = if (isDark) Color(0xFF1A3A28) else Color(0xFFD8F3E1)
    val officialFg = if (isDark) Color(0xFF6EE7A0) else Color(0xFF15733D)
    val majorVer = remember(data.zeroOneVersion) {
        Regex("^\\d+").find(data.zeroOneVersion)?.value ?: data.androidVersion
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = heroStart,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(heroStart, heroEnd))),
        ) {
            // Subtle architectural diagonal stripes on the right half
            Canvas(modifier = Modifier.matchParentSize()) {
                val stripeWidth = 10.dp.toPx()
                val gap = 22.dp.toPx()
                var x = size.width * 0.45f
                while (x < size.width + size.height) {
                    drawLine(
                        color = stripeColor,
                        start = Offset(x, -20f),
                        end = Offset(x + size.height * 0.85f, size.height + 20f),
                        strokeWidth = stripeWidth,
                    )
                    x += gap
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 166.dp)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top row: ZEROONE OS + Official/Build badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_zeroone_mark),
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "ZEROONE OS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                            color = ink.copy(alpha = 0.82f),
                        )
                    }
                    if (data.releaseType.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = if (isOfficial) officialBg else colors.surfaceContainerHighest,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (isOfficial) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = officialFg,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                                Text(
                                    text = if (isOfficial) {
                                        stringResource(R.string.about_bento_official_badge)
                                    } else {
                                        data.releaseType.replaceFirstChar {
                                            if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOfficial) officialFg else colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(34.dp))

                // Bottom row: Editable Device Name + Model/Codename on left, large OS version numeral on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = data.canEditDeviceName, onClick = onRenameClick)
                                .padding(vertical = 2.dp),
                        ) {
                            Text(
                                text = data.deviceName,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (data.canEditDeviceName) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.about_bento_tap_to_rename),
                                    tint = ink.copy(alpha = 0.60f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Text(
                            text = "${Build.MODEL} · ${Build.DEVICE}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ink.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Text(
                        text = majorVer,
                        fontSize = 46.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.5).sp,
                        color = colors.primary.copy(alpha = if (isDark) 0.90f else 0.85f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutStatPill(
    value: String,
    label: String,
    tone: ExpressiveTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tonePair = rememberTonePair(tone)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = tonePair.container,
        modifier = modifier.expressiveSquish(scaleDown = 0.96f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = tonePair.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tonePair.supporting,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AboutHardwareGrid(
    data: AboutDeviceSnapshot,
    onOpenHardware: () -> Unit,
    onOpenStorage: () -> Unit,
    onCopySpec: (String, String) -> Unit,
) {
    val procTitle = stringResource(R.string.about_bento_spec_processor)
    val memTitle = stringResource(R.string.about_bento_spec_memory)
    val dispTitle = stringResource(R.string.about_bento_spec_display)
    val batTitle = stringResource(R.string.about_bento_spec_battery)

    val memValue = stringResource(R.string.about_bento_ram_value, data.ramGb)
    val memSub = stringResource(R.string.about_bento_rom_value, data.romGb)
    val batValue = if (data.batteryMah > 0) {
        stringResource(R.string.about_bento_battery_value, data.batteryMah)
    } else {
        stringResource(R.string.device_info_default)
    }
    val dispValue = data.displayResolution.ifBlank { stringResource(R.string.device_info_default) }
    val dispSub = data.displayRefreshRate.ifBlank { Build.DEVICE }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HardwareSpecTile(
                title = procTitle,
                value = data.socLabel,
                subtitle = Build.HARDWARE,
                onClick = onOpenHardware,
                onLongClick = { onCopySpec(procTitle, data.socLabel) },
                modifier = Modifier.weight(1f),
            )
            HardwareSpecTile(
                title = memTitle,
                value = memValue,
                subtitle = memSub,
                onClick = onOpenStorage,
                onLongClick = { onCopySpec(memTitle, "$memValue · $memSub") },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HardwareSpecTile(
                title = dispTitle,
                value = dispValue,
                subtitle = dispSub,
                onClick = onOpenHardware,
                onLongClick = { onCopySpec(dispTitle, "$dispValue · $dispSub") },
                modifier = Modifier.weight(1f),
            )
            HardwareSpecTile(
                title = batTitle,
                value = batValue,
                subtitle = stringResource(R.string.about_bento_battery_rated),
                onClick = onOpenHardware,
                onLongClick = { onCopySpec(batTitle, batValue) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HardwareSpecTile(
    title: String,
    value: String,
    subtitle: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val bg = if (isDark) colors.surfaceContainerHigh else colors.surfaceContainerLowest
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = bg,
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .expressiveSquish(scaleDown = 0.96f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HeroActionPill(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .expressiveSquish(scaleDown = 0.96f)
            .semantics { contentDescription = label },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AboutStorageBarCard(
    usedLabel: String,
    totalLabel: String,
    fraction: Float,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val bg = if (isDark) colors.surfaceContainerHigh else colors.surfaceContainerLowest
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .expressiveSquish(scaleDown = 0.97f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = stringResource(R.string.storage_settings),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = usedLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.about_bento_storage_of, totalLabel),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainerHighest),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0.03f, 1f))
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(colors.primary),
                )
            }
        }
    }
}

/** Clean connected row for About phone with optional dedicated circular Copy button. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AboutInfoRow(
    title: String,
    summary: String,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    badge: String? = null,
    monoSummary: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onCopyClick: (() -> Unit)? = null,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val bg = if (isDark) colors.surfaceContainerHigh else colors.surfaceContainerLowest
    val shape = connectedItemShape(index, count)

    Surface(
        shape = shape,
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = {
                    haptic(Haptic.CLICK)
                    onClick()
                },
                onLongClick = onLongClick?.let {
                    {
                        haptic(Haptic.CONFIRM)
                        it()
                    }
                },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!badge.isNullOrBlank()) {
                        Spacer(Modifier.width(8.dp))
                        ExpressiveChip(
                            label = badge,
                            containerColor = colors.primaryContainer,
                            contentColor = colors.onPrimaryContainer,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = if (monoSummary) {
                        MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    } else {
                        MaterialTheme.typography.bodySmall
                    },
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(10.dp))

            if (onCopyClick != null) {
                Surface(
                    onClick = {
                        haptic(Haptic.CONFIRM)
                        onCopyClick()
                    },
                    shape = CircleShape,
                    color = colors.surfaceContainerHighest,
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.zeroone_about_copy_info),
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun RenameDeviceDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val validator = remember { WifiDeviceNameTextValidator() }
    var text by remember(currentName) { mutableStateOf(currentName) }
    val trimmed = text.trim()
    val valid = trimmed.isNotEmpty() && validator.isTextValid(trimmed)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.my_device_info_device_name_preference_title),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    isError = !valid,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!valid) {
                    Text(
                        text = stringResource(R.string.about_bento_rename_error),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onConfirm(trimmed) }) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

private fun formatZeroOneSummary(data: AboutDeviceSnapshot): String = buildString {
    append(data.zeroOneVersion)
    if (data.buildVariant.isNotBlank()) {
        append(" · ")
        append(data.buildVariant)
    }
    if (data.buildDateShort.isNotBlank()) {
        append(" · ")
        append(data.buildDateShort)
    }
}

private fun formatSecurityPatchMonthShort(): String {
    val raw = Build.VERSION.SECURITY_PATCH
    if (raw.isNullOrBlank()) return ""
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(raw)
        if (parsed != null) SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(parsed) else raw
    }.getOrDefault(raw)
}

private fun parseKernelMajorMinor(kernelShort: String): String =
    Regex("^\\d+\\.\\d+").find(kernelShort.trim())?.value
        ?: kernelShort.substringBefore('-').ifBlank { "--" }

private fun readFastPlaceholder(context: Context): AboutDeviceSnapshot {
    val deviceName = Settings.Global.getString(
        context.contentResolver,
        Settings.Global.DEVICE_NAME,
    )?.takeIf { it.isNotBlank() } ?: Build.MODEL
    val romGb = SpecUtils.getTotalInternalMemorySize()
    val maintainer = runCatching {
        context.getString(R.string.zeroone_maintainer).trim()
    }.getOrDefault("").ifEmpty {
        SystemProperties.get(PROP_ZEROONE_MAINTAINER, "").trim()
    }
    val kernelShort = DeviceInfoUtils.getFormattedKernelVersion(context)
    val (dispRes, dispHz) = readDisplayParts(context)
    return AboutDeviceSnapshot(
        deviceName = deviceName,
        zeroOneVersion = SystemProperties.get(PROP_ZEROONE_VERSION, Build.VERSION.RELEASE)
            .ifBlank { Build.VERSION.RELEASE },
        releaseType = SystemProperties.get(PROP_ZEROONE_RELEASE_TYPE, "").trim(),
        buildVariant = SystemProperties.get(PROP_ZEROONE_BUILD_VARIANT, "").trim(),
        buildDateShort = formatBuildDateShort(),
        maintainer = maintainer,
        androidVersion = Build.VERSION.RELEASE,
        securityPatch = DeviceInfoUtils.getSecurityPatch().orEmpty(),
        securityPatchMonthShort = formatSecurityPatchMonthShort(),
        vendorSecurityPatch = formatSecurityPatchProp(
            SystemProperties.get(PROP_VENDOR_SECURITY_PATCH, "").trim(),
        ),
        buildNumber = BidiFormatter.getInstance().unicodeWrap(Build.DISPLAY),
        kernelShort = kernelShort,
        kernelMajorMinor = parseKernelMajorMinor(kernelShort),
        kernelFull = kernelShort,
        socLabel = readSocLabel(),
        ramGb = SpecUtils.getTotalRAM(),
        romGb = romGb,
        batteryMah = runCatching { SpecUtils.getBatteryCapacity(context) }.getOrDefault(0),
        displayResolution = dispRes,
        displayRefreshRate = dispHz,
        usedStorageFormatted = "--",
        totalStorageFormatted = "$romGb GB",
        storageUsedFraction = 0.35f,
        devOptionsEnabled = DevelopmentSettingsEnabler.isDevelopmentSettingsEnabled(context),
        canEditDeviceName = runCatching {
            context.resources.getBoolean(R.bool.config_show_device_name)
        }.getOrDefault(true),
    )
}

private fun readAboutSnapshot(context: Context): AboutDeviceSnapshot {
    val base = readFastPlaceholder(context)
    val (usedText, totalText, usedFraction) = readStorageUsage(context)
    val fullKernel = readFullKernelVersion(base.kernelShort)
    return base.copy(
        kernelFull = fullKernel,
        usedStorageFormatted = usedText,
        totalStorageFormatted = totalText,
        storageUsedFraction = usedFraction,
    )
}

private fun formatBuildDateShort(): String {
    val utcSeconds = SystemProperties.getLong(PROP_BUILD_DATE_UTC, 0L)
    if (utcSeconds <= 0L) return ""
    return runCatching {
        val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "dMMMyyyy")
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(utcSeconds * 1000L))
    }.getOrDefault("")
}

private fun formatSecurityPatchProp(raw: String): String {
    if (raw.isBlank()) return ""
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(raw) ?: return raw
        val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "dMMMyyyy")
        SimpleDateFormat(pattern, Locale.getDefault()).format(parsed)
    }.getOrDefault(raw)
}

private fun readDisplayParts(context: Context): Pair<String, String> = runCatching {
    val wm = context.getSystemService(WindowManager::class.java)
    val bounds = wm?.maximumWindowMetrics?.bounds
    val res = if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
        "${bounds.width()} × ${bounds.height()}"
    } else {
        SpecUtils.getScreenRes(context).replace(" x ", " × ")
    }
    @Suppress("DEPRECATION")
    val display = context.display ?: wm?.defaultDisplay
    val maxHz = display?.supportedModes?.maxOfOrNull { it.refreshRate }?.toInt() ?: 0
    val hz = if (maxHz > 0) "$maxHz Hz" else ""
    res to hz
}.getOrDefault("" to "")

private fun readSocLabel(): String {
    val model = Build.SOC_MODEL
    if (model != Build.UNKNOWN && model.isNotBlank()) {
        val mfg = Build.SOC_MANUFACTURER
        return if (mfg != Build.UNKNOWN && mfg.isNotBlank() && !model.contains(mfg, ignoreCase = true)) {
            "$mfg $model"
        } else {
            model
        }
    }
    return Build.HARDWARE
}

private fun readStorageUsage(context: Context): Triple<String, String, Float> =
    runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes.coerceAtLeast(1L)
        val avail = stat.availableBytes.coerceIn(0L, total)
        val used = total - avail
        Triple(
            Formatter.formatShortFileSize(context, used),
            Formatter.formatShortFileSize(context, total),
            (used.toFloat() / total.toFloat()).coerceIn(0f, 1f),
        )
    }.getOrElse { Triple("--", "--", 0f) }

private fun readFullKernelVersion(fallback: String): String =
    runCatching {
        BufferedReader(FileReader("/proc/version"), 256).use { it.readLine() }
            ?.takeIf { it.isNotBlank() } ?: fallback
    }.getOrDefault(fallback)

private fun launchStorageSettings(context: Context) {
    val launched = runCatching {
        context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
        true
    }.getOrDefault(false)
    if (!launched) {
        launchSubSetting(
            context,
            StorageDashboardFragment::class.java.name,
            R.string.storage_settings,
        )
    }
}

private fun launchSubSetting(context: Context, destination: String, titleRes: Int) {
    SubSettingLauncher(context)
        .setDestination(destination)
        .setTitleRes(titleRes)
        .setArguments(Bundle())
        .setSourceMetricsCategory(MetricsEvent.DEVICEINFO)
        .launch()
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
}
