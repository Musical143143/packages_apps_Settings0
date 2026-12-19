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
import android.os.UserManager
import android.provider.Settings
import android.text.BidiFormatter
import android.text.format.DateFormat
import android.text.format.Formatter
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.android.settings.system.SystemUpdateRepository
import com.android.settings.wifi.tether.WifiDeviceNameTextValidator
import com.android.settingslib.DeviceInfoUtils
import com.android.settingslib.development.DevelopmentSettingsEnabler
import java.io.BufferedReader
import java.io.FileReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.settings.ZeroOneHubLink
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.LocalAnimationsEnabled
import org.zeroone.support.expressive.ZeroOneExpressiveTheme
import org.zeroone.support.expressive.expressiveSquish
import org.zeroone.support.expressive.rememberHaptic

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

@Immutable
private data class AboutSerenePalette(
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val well: Color,
    val wellElevated: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroOnContent: Color,
    val heroPillBg: Color,
    val tonalOrb: Color,
    val okDot: Color,
)

private fun buildAboutSerenePalette(scheme: ColorScheme, dark: Boolean): AboutSerenePalette {
    return if (dark) {
        val canvas = lerp(Color(0xFF0A0C0E), scheme.surface, 0.25f)
        val card = lerp(Color(0xFF121619), scheme.surfaceContainerLow, 0.45f)
        val well = lerp(Color(0xFF181D21), scheme.surfaceContainerHigh, 0.45f)
        val wellElevated = lerp(Color(0xFF1F262B), scheme.surfaceContainerHighest, 0.45f)
        val heroStart = lerp(scheme.primaryContainer, canvas, 0.18f)
        val heroEnd = lerp(scheme.primaryContainer, canvas, 0.56f)
        val tonalOrb = lerp(scheme.primaryContainer, card, 0.45f)
        AboutSerenePalette(
            isDark = true,
            canvas = canvas,
            card = card,
            well = well,
            wellElevated = wellElevated,
            heroStart = heroStart,
            heroEnd = heroEnd,
            heroOnContent = Color(0xFFF0F4F5),
            heroPillBg = Color.Black.copy(alpha = 0.34f),
            tonalOrb = tonalOrb,
            okDot = Color(0xFF6EE7A0),
        )
    } else {
        val canvas = scheme.surfaceContainer
        val card = scheme.surfaceContainerLowest
        val well = scheme.surfaceContainerLow
        val wellElevated = scheme.surfaceContainerHigh
        val heroStart = lerp(scheme.primaryContainer, Color.White, 0.08f)
        val heroEnd = lerp(scheme.primaryContainer, scheme.surfaceContainerLow, 0.28f)
        val tonalOrb = scheme.primaryContainer.copy(alpha = 0.58f)
        AboutSerenePalette(
            isDark = false,
            canvas = canvas,
            card = card,
            well = well,
            wellElevated = wellElevated,
            heroStart = heroStart,
            heroEnd = heroEnd,
            heroOnContent = scheme.onPrimaryContainer,
            heroPillBg = Color.White.copy(alpha = 0.66f),
            tonalOrb = tonalOrb,
            okDot = Color(0xFF15803D),
        )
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
    val serene = remember(colors, isDark) { buildAboutSerenePalette(colors, isDark) }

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

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = serene.canvas,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollInterop)
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Serene Silk-Wave Hero Banner with integrated Android / Patch / Kernel frosted glass stats
            AboutSilkWaveHero(
                data = data,
                serene = serene,
                onRenameClick = {
                    if (data.canEditDeviceName) {
                        haptic(Haptic.CLICK)
                        showRenameDialog = true
                    }
                },
                onAndroidClick = {
                    haptic(Haptic.CLICK)
                    launchSubSetting(
                        context,
                        FirmwareVersionSettings::class.java.name,
                        R.string.firmware_version,
                    )
                },
                onPatchClick = {
                    haptic(Haptic.CLICK)
                    actions.onSecurityPatchClick()
                },
                onKernelClick = {
                    haptic(Haptic.CLICK)
                    showFullKernel = !showFullKernel
                },
            )

            // 2. Borderless Action Pills Row: Copy info & ZeroOne Hub
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HeroActionPill(
                    label = stringResource(R.string.zeroone_about_copy_info),
                    icon = Icons.Rounded.ContentCopy,
                    containerColor = serene.card,
                    contentColor = colors.onSurface,
                    onClick = {
                        haptic(Haptic.CONFIRM)
                        val summaryText = buildString {
                            appendLine("Device: ${data.deviceName} (${Build.MODEL} / ${Build.DEVICE})")
                            appendLine("ZeroOne OS: $zeroOneSummary")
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
                                } else {
                                    data.displayResolution
                                }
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

            // 3. Hardware & Internal Storage unified inside one Serene 28dp card
            AboutSereneSectionCard(
                title = stringResource(R.string.about_bento_section_hardware),
                icon = Icons.Rounded.Memory,
                badge = Build.DEVICE,
                serene = serene,
            ) {
                AboutHardwareGrid(
                    data = data,
                    serene = serene,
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
                Spacer(Modifier.height(10.dp))
                AboutStorageBarWell(
                    usedLabel = data.usedStorageFormatted,
                    totalLabel = data.totalStorageFormatted,
                    fraction = data.storageUsedFraction,
                    serene = serene,
                    onClick = {
                        haptic(Haptic.CLICK)
                        launchStorageSettings(context)
                    },
                )
            }

            // 4. Software card with borderless tonal well rows & dedicated circular copy orbs
            AboutSereneSectionCard(
                title = stringResource(R.string.about_bento_section_software_short),
                icon = Icons.Rounded.Code,
                badge = data.releaseType.takeIf { it.isNotBlank() }?.let { raw ->
                    if (raw.equals("OFFICIAL", ignoreCase = true)) {
                        stringResource(R.string.about_bento_official_badge)
                    } else {
                        raw.replaceFirstChar {
                            if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
                        }
                    }
                },
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    AboutWellRow(
                        title = stringResource(R.string.zeroone_about_zeroone_version),
                        summary = zeroOneSummary,
                        serene = serene,
                        onClick = { runCatching { context.startActivity(ZeroOneHubLink.intent("about")) } },
                        onLongClick = {
                            copyToClipboard(
                                context,
                                context.getString(R.string.zeroone_about_zeroone_version),
                                zeroOneSummary,
                            )
                        },
                    )
                    // The Updater, as System > System updates opens it (only for the admin user)
                    val updaterIntent = remember {
                        if (context.getSystemService(UserManager::class.java)?.isAdminUser == true) {
                            SystemUpdateRepository(context).getSystemUpdateIntent()
                        } else {
                            null
                        }
                    }
                    if (updaterIntent != null) {
                        AboutWellRow(
                            title = stringResource(R.string.system_update_settings_list_item_title),
                            summary = stringResource(R.string.zeroone_about_updates_summary),
                            serene = serene,
                            onClick = { runCatching { context.startActivity(updaterIntent) } },
                        )
                    }
                    AboutWellRow(
                        title = stringResource(R.string.firmware_version),
                        summary = data.androidVersion,
                        serene = serene,
                        onClick = {
                            launchSubSetting(
                                context,
                                FirmwareVersionSettings::class.java.name,
                                R.string.firmware_version,
                            )
                        },
                    )
                    if (data.securityPatch.isNotBlank()) {
                        AboutWellRow(
                            title = stringResource(R.string.security_patch),
                            summary = patchSummary,
                            serene = serene,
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
                    AboutWellRow(
                        title = stringResource(R.string.kernel_version),
                        summary = if (showFullKernel) data.kernelFull else data.kernelShort,
                        monoSummary = true,
                        maxLines = if (showFullKernel) 5 else 2,
                        serene = serene,
                        onClick = { showFullKernel = !showFullKernel },
                        onCopyClick = {
                            copyToClipboard(
                                context,
                                context.getString(R.string.kernel_version),
                                data.kernelFull,
                            )
                        },
                    )
                    AboutWellRow(
                        title = stringResource(R.string.build_number),
                        summary = data.buildNumber,
                        badge = if (data.devOptionsEnabled) {
                            stringResource(R.string.about_bento_dev_enabled_badge)
                        } else {
                            null
                        },
                        monoSummary = true,
                        serene = serene,
                        // Preserves 7-tap Developer Options unlock on the row itself!
                        onClick = {
                            actions.onBuildNumberClick()
                            resumeTick += 1
                        },
                        // Dedicated circular Copy orb so copying never interferes with 7-tap.
                        onCopyClick = {
                            copyToClipboard(
                                context,
                                context.getString(R.string.build_number),
                                data.buildNumber,
                            )
                        },
                    )
                    if (data.maintainer.isNotBlank()) {
                        AboutWellRow(
                            title = stringResource(R.string.about_bento_maintainer_title),
                            summary = data.maintainer,
                            serene = serene,
                            onClick = {
                                haptic(Haptic.CONFIRM)
                                copyToClipboard(
                                    context,
                                    context.getString(R.string.about_bento_maintainer_title),
                                    data.maintainer,
                                )
                            },
                            onCopyClick = {
                                copyToClipboard(
                                    context,
                                    context.getString(R.string.about_bento_maintainer_title),
                                    data.maintainer,
                                )
                            },
                        )
                    }
                }
            }

            // 5. More card (Status & Legal)
            AboutSereneSectionCard(
                title = stringResource(R.string.about_bento_section_more),
                icon = Icons.Rounded.Shield,
                serene = serene,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    AboutWellRow(
                        title = stringResource(R.string.about_bento_status_title),
                        summary = stringResource(R.string.about_bento_status_summary),
                        serene = serene,
                        onClick = {
                            launchSubSetting(
                                context,
                                MyDeviceInfoFragment::class.java.name,
                                R.string.about_bento_status_title,
                            )
                        },
                    )
                    AboutWellRow(
                        title = stringResource(R.string.legal_information),
                        summary = stringResource(R.string.about_bento_legal_summary),
                        serene = serene,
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
private fun AboutSilkWaveBackdrop(
    isDark: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    val phase = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "about_silk_waves")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "about_silk_phase",
        ).value
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val drift1 = sin(phase) * h * 0.045f
        val drift2 = sin(phase + 2.1f) * h * 0.055f
        val drift3 = sin(phase + 4.2f) * h * 0.035f

        val strokeAlpha1 = if (isDark) 0.34f else 0.24f
        val strokeAlpha2 = if (isDark) 0.24f else 0.16f
        val veilColor = if (isDark) accentColor else Color.White
        val veilAlpha = if (isDark) 0.15f else 0.38f

        val strokeBrush1 = Brush.horizontalGradient(
            0f to Color.Transparent,
            0.5f to accentColor.copy(alpha = strokeAlpha1),
            1f to Color.Transparent,
        )
        val strokeBrush2 = Brush.horizontalGradient(
            0f to Color.Transparent,
            0.5f to accentColor.copy(alpha = strokeAlpha2),
            1f to Color.Transparent,
        )
        val veilBrush = Brush.horizontalGradient(
            0f to Color.Transparent,
            0.5f to veilColor.copy(alpha = veilAlpha),
            1f to Color.Transparent,
        )

        val p1 = Path().apply {
            moveTo(-w * 0.06f, h * 0.47f + drift1)
            cubicTo(
                w * 0.17f, h * 0.23f - drift1,
                w * 0.37f, h * 0.66f + drift2,
                w * 0.57f, h * 0.43f - drift1 * 0.6f,
            )
            cubicTo(
                w * 0.74f, h * 0.23f + drift2,
                w * 0.88f, h * 0.58f - drift1,
                w * 1.06f, h * 0.40f + drift1,
            )
        }
        val p2 = Path().apply {
            moveTo(-w * 0.06f, h * 0.53f + drift2)
            cubicTo(
                w * 0.22f, h * 0.70f - drift2,
                w * 0.41f, h * 0.23f + drift1,
                w * 0.63f, h * 0.51f - drift2 * 0.7f,
            )
            cubicTo(
                w * 0.80f, h * 0.68f + drift1,
                w * 0.92f, h * 0.34f - drift2,
                w * 1.06f, h * 0.48f + drift2,
            )
        }
        val veil = Path().apply {
            moveTo(-w * 0.06f, h * 0.42f + drift3)
            cubicTo(
                w * 0.25f, h * 0.61f - drift3,
                w * 0.46f, h * 0.33f + drift1 * 0.7f,
                w * 0.68f, h * 0.56f - drift3,
            )
            cubicTo(
                w * 0.84f, h * 0.69f + drift3,
                w * 0.95f, h * 0.43f - drift1 * 0.5f,
                w * 1.06f, h * 0.52f + drift3,
            )
            lineTo(w * 1.06f, h)
            lineTo(-w * 0.06f, h)
            close()
        }

        drawPath(veil, brush = veilBrush)
        drawPath(p2, brush = strokeBrush2, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
        drawPath(p1, brush = strokeBrush1, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun AboutSilkWaveHero(
    data: AboutDeviceSnapshot,
    serene: AboutSerenePalette,
    onRenameClick: () -> Unit,
    onAndroidClick: () -> Unit,
    onPatchClick: () -> Unit,
    onKernelClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isOfficial = data.releaseType.equals("OFFICIAL", ignoreCase = true)
    val ink = serene.heroOnContent
    val majorVer = remember(data.zeroOneVersion) {
        Regex("^\\d+").find(data.zeroOneVersion)?.value ?: data.androidVersion
    }
    val deviceMeta = remember(data.maintainer) {
        buildString {
            append(Build.MODEL)
            append(" · ")
            append(Build.DEVICE)
            if (data.maintainer.isNotBlank()) {
                append(" · ")
                append(data.maintainer)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(serene.heroStart, serene.heroEnd))),
        ) {
            AboutSilkWaveBackdrop(
                isDark = serene.isDark,
                accentColor = colors.primary,
                modifier = Modifier.matchParentSize(),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                // Top row: ZEROONE OS brand tag + frosted Official glass chip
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
                            letterSpacing = 1.4.sp,
                            color = ink.copy(alpha = 0.88f),
                        )
                    }

                    if (data.releaseType.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = serene.heroPillBg,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (isOfficial) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(serene.okDot),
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
                                    fontWeight = FontWeight.SemiBold,
                                    color = ink,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(28.dp))

                // Main row: Editable Device Name + Model/Codename/Maintainer on left, large OS numeral on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = data.canEditDeviceName, onClick = onRenameClick)
                                .padding(vertical = 2.dp),
                        ) {
                            Text(
                                text = data.deviceName,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (data.canEditDeviceName) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.about_bento_tap_to_rename),
                                    tint = ink.copy(alpha = 0.58f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Text(
                            text = deviceMeta,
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
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.8).sp,
                        color = colors.primary,
                    )
                }

                Spacer(Modifier.height(18.dp))

                // 3 Frosted Glass Stat Tiles integrated inside the Hero (Android / Patch / Kernel)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HeroStatTile(
                        value = data.androidVersion,
                        label = stringResource(R.string.about_bento_metric_android),
                        serene = serene,
                        onClick = onAndroidClick,
                        modifier = Modifier.weight(1f),
                    )
                    HeroStatTile(
                        value = data.securityPatchMonthShort.ifBlank { "--" },
                        label = stringResource(R.string.about_bento_metric_patch),
                        serene = serene,
                        onClick = onPatchClick,
                        modifier = Modifier.weight(1f),
                    )
                    HeroStatTile(
                        value = data.kernelMajorMinor,
                        label = stringResource(R.string.about_bento_metric_kernel),
                        serene = serene,
                        onClick = onKernelClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatTile(
    value: String,
    label: String,
    serene: AboutSerenePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = serene.heroPillBg,
        modifier = modifier.expressiveSquish(scaleDown = 0.95f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = serene.heroOnContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = serene.heroOnContent.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AboutSereneSectionCard(
    title: String,
    icon: ImageVector,
    serene: AboutSerenePalette,
    badge: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = serene.card,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(serene.tonalOrb),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!badge.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = serene.tonalOrb,
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun AboutHardwareGrid(
    data: AboutDeviceSnapshot,
    serene: AboutSerenePalette,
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
            HardwareSpecWell(
                title = procTitle,
                value = data.socLabel,
                subtitle = Build.HARDWARE,
                serene = serene,
                onClick = onOpenHardware,
                onLongClick = { onCopySpec(procTitle, data.socLabel) },
                modifier = Modifier.weight(1f),
            )
            HardwareSpecWell(
                title = memTitle,
                value = memValue,
                subtitle = memSub,
                serene = serene,
                onClick = onOpenStorage,
                onLongClick = { onCopySpec(memTitle, "$memValue · $memSub") },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HardwareSpecWell(
                title = dispTitle,
                value = dispValue,
                subtitle = dispSub,
                serene = serene,
                onClick = onOpenHardware,
                onLongClick = { onCopySpec(dispTitle, "$dispValue · $dispSub") },
                modifier = Modifier.weight(1f),
            )
            HardwareSpecWell(
                title = batTitle,
                value = batValue,
                subtitle = stringResource(R.string.about_bento_battery_rated),
                serene = serene,
                onClick = onOpenHardware,
                onLongClick = { onCopySpec(batTitle, batValue) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HardwareSpecWell(
    title: String,
    value: String,
    subtitle: String,
    serene: AboutSerenePalette,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = serene.well,
        modifier = modifier
            .clip(shape)
            .expressiveSquish(scaleDown = 0.96f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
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
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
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
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AboutStorageBarWell(
    usedLabel: String,
    totalLabel: String,
    fraction: Float,
    serene: AboutSerenePalette,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = serene.well,
        modifier = Modifier
            .fillMaxWidth()
            .expressiveSquish(scaleDown = 0.98f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = stringResource(R.string.storage_settings),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = usedLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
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
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(serene.wellElevated),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0.03f, 1f))
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(colors.primary),
                )
            }
        }
    }
}

/** Borderless serene well row for About phone with optional dedicated circular Copy orb. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AboutWellRow(
    title: String,
    summary: String,
    serene: AboutSerenePalette,
    onClick: () -> Unit,
    badge: String? = null,
    monoSummary: Boolean = false,
    maxLines: Int = 2,
    onLongClick: (() -> Unit)? = null,
    onCopyClick: (() -> Unit)? = null,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)

    Surface(
        shape = shape,
        color = serene.well,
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
                .defaultMinSize(minHeight = 60.dp)
                .padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!badge.isNullOrBlank()) {
                        Spacer(Modifier.width(7.dp))
                        Surface(
                            shape = CircleShape,
                            color = serene.tonalOrb,
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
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
                    maxLines = maxLines,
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
                    color = serene.wellElevated,
                    modifier = Modifier
                        .size(34.dp)
                        .expressiveSquish(scaleDown = 0.90f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.zeroone_about_copy_info),
                            tint = colors.primary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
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
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    isError = !valid,
                    shape = RoundedCornerShape(16.dp),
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
