/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.settings

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.content.res.ThemeEngine
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.drawable.Drawable
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.os.SystemProperties
import android.provider.Settings
import android.telephony.NetworkRegistrationInfo
import android.telephony.TelephonyManager
import android.text.format.Formatter
import android.util.TypedValue
import android.view.Display
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.android.settings.R
import com.android.settings.core.SubSettingLauncher
import com.android.settings.deviceinfo.aboutphone.AboutDevice
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ConnectedNavRow
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.IconBadgeShape
import org.zeroone.support.expressive.KEY_ICON_BADGE_SHAPE
import org.zeroone.support.expressive.LocalAnimationsEnabled
import org.zeroone.support.expressive.LocalIconBadgeShape
import org.zeroone.support.expressive.TonePair
import org.zeroone.support.expressive.ZeroOneExpressiveTheme
import org.zeroone.support.expressive.rememberExpressiveCardShape
import org.zeroone.support.expressive.rememberHaptic
import org.zeroone.support.expressive.rememberTonePair

private const val PROP_ZEROONE_VERSION = "ro.zeroone.version"

private const val KEY_HOME_LAYOUT = "zeroone_settings_home_layout"
private const val KEY_SHOW_HERO = "zeroone_settings_show_hero"
private const val KEY_SHOW_HUB = "zeroone_settings_show_hub"
private const val KEY_BENTO_COLUMNS = "zeroone_settings_bento_columns"
private const val KEY_BENTO_HIDDEN = "zeroone_settings_bento_hidden"
private const val KEY_CARD_SIZE = "zeroone_settings_card_size"
private const val KEY_BENTO_WIDE = "zeroone_settings_bento_wide"
private const val KEY_BENTO_ORDER = "zeroone_settings_bento_order"
private const val KEY_CARD_COLOR_MODE = "zeroone_settings_card_color_mode"
private const val KEY_CARD_CUSTOM_COLORS = "zeroone_settings_card_custom_colors"
private const val KEY_THEME_ENGINE_DATA = "theme_engine_data"

private const val LAYOUT_BENTO_FULL = 0
private const val LAYOUT_BENTO_COMPACT = 1
private const val LAYOUT_LIST = 2

private const val CARD_SIZE_COMPACT = 0
private const val CARD_SIZE_MEDIUM = 1
private const val CARD_SIZE_LARGE = 2

private const val COLOR_MODE_DYNAMIC = 0
private const val COLOR_MODE_MONET = 1
private const val COLOR_MODE_NEUTRAL = 2
private const val COLOR_MODE_CUSTOM = 3

private const val GLOBAL_COLOR_KEY = "__global__"

private val CARD_CUSTOM_SWATCHES = listOf(
    0xFF3959D6, // Cobalt
    0xFF0A84FF, // Ocean
    0xFF00A896, // Teal
    0xFF2E7D32, // Emerald
    0xFF7B4DFF, // Violet
    0xFFD81B60, // Berry
    0xFFE65100, // Coral
    0xFFF9A825, // Amber
    0xFFE53935, // Crimson
    0xFF546E7A, // Slate
).map { it.toInt() }

private data class HomeLayoutConfig(
    val layoutMode: Int = LAYOUT_BENTO_FULL,
    val showHero: Boolean = true,
    val showHub: Boolean = true,
    val columnsOverride: Int = 0,
    val hiddenBentoKeys: Set<String> = emptySet(),
    val cardSize: Int = CARD_SIZE_MEDIUM,
    val wideBentoKeys: Set<String> = emptySet(),
    val bentoOrder: List<String> = emptyList(),
    val colorMode: Int = COLOR_MODE_DYNAMIC,
    val customColors: Map<String, Int> = emptyMap(),
)

private fun parseColorMap(raw: String): Map<String, Int> {
    if (raw.isBlank()) return emptyMap()
    val out = LinkedHashMap<String, Int>()
    raw.split(',').forEach { entry ->
        val eq = entry.indexOf('=')
        if (eq > 0 && eq < entry.length - 1) {
            val k = entry.substring(0, eq).trim()
            val v = entry.substring(eq + 1).trim().removePrefix("#").toLongOrNull(16)
            if (k.isNotEmpty() && v != null) {
                out[k] = (0xFF000000L or (v and 0xFFFFFFL)).toInt()
            }
        }
    }
    return out
}

private fun serializeColorMap(map: Map<String, Int>): String =
    map.entries.joinToString(",") { (k, argb) -> "$k=${String.format(Locale.US, "%06X", argb and 0xFFFFFF)}" }

private fun readHomeLayoutConfig(context: Context): HomeLayoutConfig {
    val cr = context.contentResolver
    val mode = runCatching { Settings.System.getInt(cr, KEY_HOME_LAYOUT, LAYOUT_BENTO_FULL) }
        .getOrDefault(LAYOUT_BENTO_FULL).coerceIn(LAYOUT_BENTO_FULL, LAYOUT_LIST)
    val showHero = runCatching { Settings.System.getInt(cr, KEY_SHOW_HERO, 1) != 0 }.getOrDefault(true)
    val showHub = runCatching { Settings.System.getInt(cr, KEY_SHOW_HUB, 1) != 0 }.getOrDefault(true)
    val cols = runCatching { Settings.System.getInt(cr, KEY_BENTO_COLUMNS, 0) }.getOrDefault(0)
    val hidden = runCatching { Settings.System.getString(cr, KEY_BENTO_HIDDEN).orEmpty() }
        .getOrDefault("")
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()
    val cardSize = runCatching { Settings.System.getInt(cr, KEY_CARD_SIZE, CARD_SIZE_MEDIUM) }
        .getOrDefault(CARD_SIZE_MEDIUM).coerceIn(CARD_SIZE_COMPACT, CARD_SIZE_LARGE)
    val wide = runCatching { Settings.System.getString(cr, KEY_BENTO_WIDE).orEmpty() }
        .getOrDefault("")
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()
    val order = runCatching { Settings.System.getString(cr, KEY_BENTO_ORDER).orEmpty() }
        .getOrDefault("")
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    val colorMode = runCatching { Settings.System.getInt(cr, KEY_CARD_COLOR_MODE, COLOR_MODE_DYNAMIC) }
        .getOrDefault(COLOR_MODE_DYNAMIC).coerceIn(COLOR_MODE_DYNAMIC, COLOR_MODE_CUSTOM)
    val customColors = parseColorMap(
        runCatching { Settings.System.getString(cr, KEY_CARD_CUSTOM_COLORS).orEmpty() }.getOrDefault(""),
    )
    return HomeLayoutConfig(
        layoutMode = mode,
        showHero = showHero,
        showHub = showHub,
        columnsOverride = cols,
        hiddenBentoKeys = hidden,
        cardSize = cardSize,
        wideBentoKeys = wide,
        bentoOrder = order,
        colorMode = colorMode,
        customColors = customColors,
    )
}

private fun saveHomeLayoutConfig(context: Context, cfg: HomeLayoutConfig) {
    val cr = context.contentResolver
    runCatching {
        Settings.System.putInt(cr, KEY_HOME_LAYOUT, cfg.layoutMode)
        Settings.System.putInt(cr, KEY_SHOW_HERO, if (cfg.showHero) 1 else 0)
        Settings.System.putInt(cr, KEY_SHOW_HUB, if (cfg.showHub) 1 else 0)
        Settings.System.putInt(cr, KEY_BENTO_COLUMNS, cfg.columnsOverride)
        Settings.System.putString(cr, KEY_BENTO_HIDDEN, cfg.hiddenBentoKeys.joinToString(","))
        Settings.System.putInt(cr, KEY_CARD_SIZE, cfg.cardSize)
        Settings.System.putString(cr, KEY_BENTO_WIDE, cfg.wideBentoKeys.joinToString(","))
        Settings.System.putString(cr, KEY_BENTO_ORDER, cfg.bentoOrder.joinToString(","))
        Settings.System.putInt(cr, KEY_CARD_COLOR_MODE, cfg.colorMode)
        Settings.System.putString(cr, KEY_CARD_CUSTOM_COLORS, serializeColorMap(cfg.customColors))
    }
}

private data class HomeTelemetry(
    val deviceName: String,
    val zeroOneVersion: String,
    val androidVersion: String,
    val patchLabel: String,
    val networkHeadline: String,
    val networkFallbackSub: String,
    val batteryPct: Int,
    val batteryCharging: Boolean,
    val storageUsedPct: Int,
    val storageFreeLabel: String,
    val storageUsedFraction: Float,
    val refreshRateHz: Int,
    val isDarkMode: Boolean,
)

private data class StatusBentoSpec(
    val prefKeys: List<String>,
    val labelRes: Int,
    val icon: ImageVector,
    val themedDrawables: List<String>,
    val tone: ExpressiveTone,
    val lobes: Int,
)

// The 4 flagship Live Status Bento cards (Network, Battery, Storage, Display)
private val STATUS_BENTO_SPECS = listOf(
    StatusBentoSpec(
        prefKeys = listOf("top_level_network"),
        labelRes = R.string.zeroone_home_bento_network,
        icon = Icons.Rounded.Wifi,
        themedDrawables = listOf("ic_settings_wireless", "ic_network_cell", "ic_wifi_signal_4"),
        tone = ExpressiveTone.PRIMARY,
        lobes = 8,
    ),
    StatusBentoSpec(
        prefKeys = listOf("top_level_battery"),
        labelRes = R.string.zeroone_home_bento_battery,
        icon = Icons.Rounded.BatteryFull,
        themedDrawables = listOf("ic_battery_status_good_24dp", "ic_settings_battery", "ic_battery_charging_full"),
        tone = ExpressiveTone.MINT,
        lobes = 9,
    ),
    StatusBentoSpec(
        prefKeys = listOf("top_level_storage"),
        labelRes = R.string.zeroone_home_bento_storage,
        icon = Icons.Rounded.Storage,
        themedDrawables = listOf("ic_storage", "ic_homepage_storage"),
        tone = ExpressiveTone.AMBER,
        lobes = 7,
    ),
    StatusBentoSpec(
        prefKeys = listOf("top_level_display"),
        labelRes = R.string.zeroone_home_bento_display,
        icon = Icons.Rounded.DarkMode,
        themedDrawables = listOf("ic_settings_display", "ic_homepage_display"),
        tone = ExpressiveTone.TERTIARY,
        lobes = 10,
    ),
)

private fun isCustomIconPackActive(context: Context): Boolean {
    val cr = context.contentResolver
    val rroRaw = runCatching {
        Settings.Secure.getString(cr, Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES)
    }.getOrNull().orEmpty()
    if (rroRaw.contains("icon_pack.settings") || rroRaw.contains("icon_pack.android") ||
        rroRaw.contains("icon_pack.systemui")
    ) {
        return true
    }
    val teRaw = runCatching {
        Settings.Secure.getString(cr, KEY_THEME_ENGINE_DATA)
    }.getOrNull().orEmpty()
    return teRaw.contains("systemThemeIcons") || teRaw.contains("\"android\"") || teRaw.contains("\"systemui\"")
}

private fun resolveThemedIconBitmap(context: Context, names: List<String>, sizePx: Int = 72): ImageBitmap? {
    if (names.isEmpty() || !isCustomIconPackActive(context)) return null
    val engine = runCatching { ThemeEngine.getInstance(context) }.getOrNull()
    for (name in names) {
        val fromEngine = runCatching { engine?.getSystemThemeIconDrawable(name) }.getOrNull()
        if (fromEngine != null) {
            renderIconDrawable(fromEngine, sizePx)?.let { return it }
        }
        val localId = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (localId != 0) {
            val d = runCatching { context.getDrawable(localId) }.getOrNull()
            if (d != null) {
                renderIconDrawable(d, sizePx)?.let { return it }
            }
        }
    }
    return null
}

private fun renderIconDrawable(drawable: Drawable, sizePx: Int): ImageBitmap? =
    runCatching {
        val m = drawable.mutate()
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        m.setBounds(0, 0, sizePx, sizePx)
        m.draw(canvas)
        bmp.asImageBitmap()
    }.getOrNull()

private enum class HomeSectionBucket(val labelRes: Int) {
    DEVICE(R.string.zeroone_home_sec_device),
    PERSONAL(R.string.zeroone_home_sec_personal),
    PRIVACY(R.string.zeroone_home_sec_privacy),
    SYSTEM(R.string.zeroone_home_sec_system),
}

private fun classifyHomepageItem(item: LiveHomepageItem): HomeSectionBucket {
    val k = item.key.lowercase(Locale.US)
    val t = item.title.lowercase(Locale.US)
    return when {
        k in setOf(
            "top_level_network",
            "top_level_connected_devices",
            "top_level_sound",
            "top_level_display",
            "top_level_battery",
            "top_level_storage",
        ) || "bluetooth" in k || "connected" in k || "sound" in k -> HomeSectionBucket.DEVICE

        k in setOf(
            "top_level_notifications",
            "top_level_priority_modes",
            "top_level_wallpaper",
            "top_level_apps",
            "top_level_communal",
        ) || "wallpaper" in k || "notification" in k || "mode" in k || "zen" in k ||
            t == "modes" || "apps" in k -> HomeSectionBucket.PERSONAL

        k in setOf(
            "top_level_safety_center",
            "top_level_security",
            "top_level_privacy",
            "top_level_location",
            "top_level_emergency",
            "top_level_passwords",
        ) || "security" in k || "privacy" in k || "password" in k || "credential" in k ||
            "autofill" in k || "location" in k || "emergency" in k || "safety" in t ->
            HomeSectionBucket.PRIVACY

        else -> HomeSectionBucket.SYSTEM
    }
}

private fun resolveExtraSettingIcon(key: String, title: String, summary: String?): ImageVector {
    val k = key.lowercase(Locale.US)
    val t = title.lowercase(Locale.US)
    val s = summary.orEmpty().lowercase(Locale.US)
    return when {
        "network" in k || "wifi" in k -> Icons.Rounded.Wifi
        "connected" in k || "bluetooth" in k -> Icons.Rounded.DevicesOther
        "wallpaper" in k || "theme" in k || "wallpaper" in t || "style" in t -> Icons.Rounded.Palette
        "notification" in k || "notification" in t -> Icons.Rounded.Notifications
        "apps" in k || t == "apps" -> Icons.Rounded.Apps
        "accessibility" in k || "accessibility" in t -> Icons.Rounded.AccessibilityNew
        "location" in k || "location" in t -> Icons.Rounded.LocationOn
        "password" in k || "credential" in k || "autofill" in k || "password" in t || "passkey" in t -> Icons.Rounded.Key
        "emergency" in k || "safety" in t || "emergency" in t || "sos" in s -> Icons.Rounded.HealthAndSafety
        "wellbeing" in k || "wellbeing" in t || "parental" in t || "screen time" in s -> Icons.Rounded.SelfImprovement
        "mode" in k || "zen" in k || "priority" in k || "do not disturb" in s || t == "modes" -> Icons.Rounded.DoNotDisturbOn
        "backup" in k || "accounts" in k || "backup" in t || "accounts" in t -> Icons.Rounded.ManageAccounts
        "google" in k || "gms" in k || "google" in s || "account" in k -> Icons.Rounded.AccountCircle
        "security" in k || "privacy" in k || "security" in t || "privacy" in t -> Icons.Rounded.Shield
        "display" in k || "brightness" in k -> Icons.Rounded.Brightness6
        "sound" in k || "audio" in k -> Icons.AutoMirrored.Rounded.VolumeUp
        "battery" in k -> Icons.Rounded.BatteryFull
        "storage" in k -> Icons.Rounded.Storage
        "system" in k -> Icons.Rounded.Settings
        "update" in k || "ota" in k || "update" in t -> Icons.Rounded.SystemUpdate
        "help" in k || "support" in k || "tip" in k || "help" in t -> Icons.AutoMirrored.Rounded.HelpOutline
        "about" in k -> Icons.Rounded.Info
        else -> Icons.Rounded.Tune
    }
}

private fun formatSecurityPatchShort(): String {
    val raw = Build.VERSION.SECURITY_PATCH
    if (raw.isNullOrBlank()) return ""
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(raw)
        if (parsed != null) SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(parsed) else raw
    }.getOrDefault(raw)
}

@Suppress("DEPRECATION")
private fun readNetworkStatus(context: Context): Pair<String, String> = runCatching {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
    when {
        caps == null -> context.getString(R.string.zeroone_home_network_offline) to
            context.getString(R.string.zeroone_home_network_tap)

        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
            context.getString(R.string.zeroone_home_network_wifi) to
                context.getString(R.string.zeroone_home_network_tap)

        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
            val tm = context.getSystemService(TelephonyManager::class.java)
            val isNrConnected = runCatching {
                tm?.serviceState?.nrState == NetworkRegistrationInfo.NR_STATE_CONNECTED
            }.getOrDefault(false)
            val dataType = runCatching { tm?.dataNetworkType ?: TelephonyManager.NETWORK_TYPE_UNKNOWN }
                .getOrDefault(TelephonyManager.NETWORK_TYPE_UNKNOWN)
            val label = when {
                isNrConnected || dataType == TelephonyManager.NETWORK_TYPE_NR -> "5G"
                dataType == TelephonyManager.NETWORK_TYPE_LTE ||
                    dataType == TelephonyManager.NETWORK_TYPE_IWLAN -> "4G"
                dataType == TelephonyManager.NETWORK_TYPE_HSPAP ||
                    dataType == TelephonyManager.NETWORK_TYPE_HSPA ||
                    dataType == TelephonyManager.NETWORK_TYPE_HSDPA ||
                    dataType == TelephonyManager.NETWORK_TYPE_HSUPA ||
                    dataType == TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
                else -> "Mobile"
            }
            label to context.getString(R.string.zeroone_home_network_mobile_on)
        }

        else -> context.getString(R.string.zeroone_home_bento_network) to
            context.getString(R.string.zeroone_home_network_tap)
    }
}.getOrElse {
    context.getString(R.string.zeroone_home_bento_network) to
        context.getString(R.string.zeroone_home_network_tap)
}

private fun readFastHomeTelemetry(context: Context): HomeTelemetry {
    val deviceName = Settings.Global.getString(
        context.contentResolver,
        Settings.Global.DEVICE_NAME,
    )?.takeIf { it.isNotBlank() } ?: Build.MODEL

    val zoVersion = SystemProperties.get(PROP_ZEROONE_VERSION, Build.VERSION.RELEASE)
        .ifBlank { Build.VERSION.RELEASE }

    val dm = context.getSystemService(DisplayManager::class.java)
    val rate = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.mode?.refreshRate?.roundToInt() ?: 60
    val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES

    return HomeTelemetry(
        deviceName = deviceName,
        zeroOneVersion = zoVersion,
        androidVersion = Build.VERSION.RELEASE,
        patchLabel = formatSecurityPatchShort(),
        networkHeadline = context.getString(R.string.zeroone_home_bento_network),
        networkFallbackSub = context.getString(R.string.zeroone_home_network_tap),
        batteryPct = 100,
        batteryCharging = false,
        storageUsedPct = 0,
        storageFreeLabel = "--",
        storageUsedFraction = 0f,
        refreshRateHz = rate,
        isDarkMode = isDark,
    )
}

private fun readHomeTelemetry(context: Context): HomeTelemetry {
    val base = readFastHomeTelemetry(context)
    val (netHead, netSub) = readNetworkStatus(context)

    val battIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = battIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = battIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val batteryPct = if (level >= 0 && scale > 0) {
        ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
    } else {
        100
    }
    val status = battIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL

    var usedPct = 0
    var freeLabel = "--"
    var usedFraction = 0f
    runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes.coerceAtLeast(1L)
        val avail = stat.availableBytes.coerceIn(0L, total)
        val used = total - avail
        usedFraction = (used.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        usedPct = (usedFraction * 100f).roundToInt().coerceIn(0, 100)
        freeLabel = context.getString(
            R.string.zeroone_home_storage_free,
            Formatter.formatShortFileSize(context, avail),
        )
    }

    return base.copy(
        networkHeadline = netHead,
        networkFallbackSub = netSub,
        batteryPct = batteryPct,
        batteryCharging = charging,
        storageUsedPct = usedPct,
        storageFreeLabel = freeLabel,
        storageUsedFraction = usedFraction,
    )
}

private fun cleanBatterySubtitle(liveSummary: String?, telemetry: HomeTelemetry, context: Context): String {
    if (!liveSummary.isNullOrBlank()) {
        // Strip leading "92% - " or "92% · " since the card headline already shows "92%".
        val cleaned = liveSummary
            .replace(Regex("^\\d+%\\s*[-·•–—:]\\s*"), "")
            .trim()
        if (cleaned.isNotEmpty() && !cleaned.matches(Regex("^\\d+%$"))) {
            return cleaned
        }
    }
    return context.getString(
        if (telemetry.batteryCharging) R.string.zeroone_home_battery_charging
        else R.string.zeroone_home_battery_discharging,
    )
}

@Composable
fun ZeroOneHomepageDashboard(
    state: HomepageBentoState,
    modifier: Modifier = Modifier,
) {
    ZeroOneExpressiveTheme {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val haptic = rememberHaptic()
        var resumeTick by remember { mutableIntStateOf(0) }
        var telemetry by remember { mutableStateOf(readFastHomeTelemetry(context)) }
        var layoutConfig by remember { mutableStateOf(readHomeLayoutConfig(context)) }
        var themeTick by remember { mutableIntStateOf(0) }
        var showLayoutSheet by remember { mutableStateOf(false) }
        var showAdvancedDialog by remember { mutableStateOf(false) }
        val liveItems by state.items
        val sheetTrigger by state.layoutSheetTrigger

        LaunchedEffect(sheetTrigger) {
            if (sheetTrigger > 0) {
                showLayoutSheet = true
            }
        }

        LaunchedEffect(context, resumeTick) {
            telemetry = withContext(Dispatchers.IO) { readHomeTelemetry(context) }
        }

        DisposableEffect(lifecycleOwner, context) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    layoutConfig = readHomeLayoutConfig(context)
                    resumeTick++
                    themeTick++
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    layoutConfig = readHomeLayoutConfig(context)
                }
            }
            val themeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    themeTick++
                }
            }
            listOf(
                KEY_HOME_LAYOUT,
                KEY_SHOW_HERO,
                KEY_SHOW_HUB,
                KEY_BENTO_COLUMNS,
                KEY_BENTO_HIDDEN,
                KEY_CARD_SIZE,
                KEY_BENTO_WIDE,
                KEY_BENTO_ORDER,
                KEY_CARD_COLOR_MODE,
                KEY_CARD_CUSTOM_COLORS,
            ).forEach { key ->
                runCatching {
                    context.contentResolver.registerContentObserver(
                        Settings.System.getUriFor(key),
                        false,
                        settingsObserver,
                    )
                }
            }
            listOf(Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES, KEY_THEME_ENGINE_DATA).forEach { key ->
                runCatching {
                    context.contentResolver.registerContentObserver(
                        Settings.Secure.getUriFor(key),
                        false,
                        themeObserver,
                    )
                }
            }
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                runCatching { context.contentResolver.unregisterContentObserver(settingsObserver) }
                runCatching { context.contentResolver.unregisterContentObserver(themeObserver) }
            }
        }

        // Build the 4 Live Status Bento candidates from live preferences + lightweight telemetry
        val byKey = remember(liveItems) { liveItems.associateBy { it.key } }
        val unorderedCandidates = remember(liveItems, telemetry, themeTick) {
            STATUS_BENTO_SPECS.mapNotNull { spec ->
                val live = spec.prefKeys.firstNotNullOfOrNull { k -> byKey[k] } ?: return@mapNotNull null
                val label = context.getString(spec.labelRes)
                val themedBitmap = resolveThemedIconBitmap(context, spec.themedDrawables)
                when (live.key) {
                    "top_level_network" -> StatusBentoModel(
                        key = live.key,
                        label = label,
                        headline = telemetry.networkHeadline,
                        subtext = live.summary?.takeIf { it.isNotBlank() } ?: telemetry.networkFallbackSub,
                        icon = spec.icon,
                        themedIcon = themedBitmap,
                        tone = spec.tone,
                        lobes = spec.lobes,
                    )
                    "top_level_battery" -> StatusBentoModel(
                        key = live.key,
                        label = label,
                        headline = "${telemetry.batteryPct}%",
                        subtext = cleanBatterySubtitle(live.summary, telemetry, context),
                        icon = if (telemetry.batteryCharging) Icons.Rounded.BatteryChargingFull else spec.icon,
                        themedIcon = themedBitmap,
                        tone = spec.tone,
                        lobes = spec.lobes,
                        progressFraction = (telemetry.batteryPct / 100f).coerceIn(0.03f, 1f),
                    )
                    "top_level_storage" -> StatusBentoModel(
                        key = live.key,
                        label = label,
                        headline = context.getString(R.string.zeroone_home_storage_pct_used, telemetry.storageUsedPct),
                        subtext = telemetry.storageFreeLabel,
                        icon = spec.icon,
                        themedIcon = themedBitmap,
                        tone = spec.tone,
                        lobes = spec.lobes,
                        progressFraction = telemetry.storageUsedFraction.coerceIn(0.03f, 1f),
                    )
                    else -> StatusBentoModel(
                        key = live.key,
                        label = label,
                        headline = context.getString(
                            if (telemetry.isDarkMode) R.string.zeroone_home_display_dark
                            else R.string.zeroone_home_display_light,
                        ),
                        subtext = context.getString(R.string.zeroone_home_display_sub, telemetry.refreshRateHz),
                        icon = if (telemetry.isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        // Keep crisp DarkMode/LightMode moon/sun icon on the Display status tile
                        themedIcon = null,
                        tone = spec.tone,
                        lobes = spec.lobes,
                    )
                }
            }
        }

        val allBentoCandidates = remember(unorderedCandidates, layoutConfig.bentoOrder) {
            val validKeys = unorderedCandidates.mapTo(HashSet()) { it.key }
            val isLegacyOrder = layoutConfig.bentoOrder.any { it !in validKeys }
            if (layoutConfig.bentoOrder.isEmpty() || isLegacyOrder) {
                unorderedCandidates
            } else {
                val orderIndex = layoutConfig.bentoOrder.withIndex().associate { it.value to it.index }
                unorderedCandidates.sortedWith(
                    compareBy<StatusBentoModel> { orderIndex[it.key] ?: Int.MAX_VALUE },
                )
            }
        }

        val bentoCards = remember(allBentoCandidates, layoutConfig) {
            when (layoutConfig.layoutMode) {
                LAYOUT_LIST -> emptyList()
                else -> allBentoCandidates.filter { it.key !in layoutConfig.hiddenBentoKeys }
            }
        }

        val hubTitle = stringResource(R.string.zeroone_home_hub_title)
        val remainingItems = remember(liveItems, bentoCards, hubTitle, layoutConfig) {
            val used = bentoCards.mapTo(HashSet()) { it.key }
            val promoted = buildSet {
                if (layoutConfig.showHero) add("top_level_about_device")
                if (layoutConfig.showHub) add("top_level_zeroone_hub")
            }
            liveItems.filter { item ->
                item.key !in used &&
                    item.key !in promoted &&
                    (!layoutConfig.showHub || !item.key.contains("zeroone.hub", ignoreCase = true)) &&
                    (!layoutConfig.showHub || !item.title.equals(hubTitle, ignoreCase = true))
            }
        }

        val groupedSections = remember(remainingItems) {
            val buckets = linkedMapOf<HomeSectionBucket, MutableList<LiveHomepageItem>>(
                HomeSectionBucket.DEVICE to mutableListOf(),
                HomeSectionBucket.PERSONAL to mutableListOf(),
                HomeSectionBucket.PRIVACY to mutableListOf(),
                HomeSectionBucket.SYSTEM to mutableListOf(),
            )
            remainingItems.forEach { item ->
                buckets[classifyHomepageItem(item)]?.add(item)
            }
            buckets.entries.filter { it.value.isNotEmpty() }.map { it.key to it.value.toList() }
        }

        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Joined Hero Device Card + ZeroOne Hub Sub-Row
            if (layoutConfig.showHero || layoutConfig.showHub) {
                val joined = layoutConfig.showHero && layoutConfig.showHub
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (layoutConfig.showHero) {
                        DeviceHeroCard(
                            telemetry = telemetry,
                            joinedBottom = joined,
                            onClick = {
                                haptic(Haptic.CLICK)
                                SubSettingLauncher(context)
                                    .setDestination(AboutDevice::class.java.name)
                                    .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
                                    .setIsSecondLayerPage(true)
                                    .launch()
                            },
                        )
                    }
                    if (layoutConfig.showHub) {
                        ZeroOneHubJoinedCard(
                            joinedTop = joined,
                            onClick = {
                                haptic(Haptic.CLICK)
                                runCatching { context.startActivity(ZeroOneHubLink.intent(null)) }
                            },
                        )
                    }
                }
            }

            // 2. 2x2 Live Status Bento Grid (Network, Battery, Storage, Display)
            if (bentoCards.isNotEmpty()) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val autoColumns = when {
                        maxWidth >= 760.dp -> 4
                        else -> 2
                    }
                    val columns = when (layoutConfig.columnsOverride) {
                        2 -> 2
                        3 -> 3
                        else -> autoColumns
                    }
                    val compactTile = layoutConfig.layoutMode == LAYOUT_BENTO_COMPACT ||
                        layoutConfig.cardSize == CARD_SIZE_COMPACT ||
                        columns >= 3
                    val rows = remember(bentoCards, columns, layoutConfig.wideBentoKeys) {
                        packBentoRows(bentoCards, columns, layoutConfig.wideBentoKeys)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { row ->
                            if (row.isWide) {
                                val card = row.cards.first()
                                StatusBentoWideCard(
                                    model = card,
                                    config = layoutConfig,
                                    onClick = {
                                        haptic(Haptic.CLICK)
                                        state.onItemClick(card.key)
                                    },
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    row.cards.forEach { card ->
                                        StatusBentoCard(
                                            model = card,
                                            config = layoutConfig,
                                            compact = compactTile,
                                            onClick = {
                                                haptic(Haptic.CLICK)
                                                state.onItemClick(card.key)
                                            },
                                            modifier = Modifier.weight(1f).fillMaxHeight(),
                                        )
                                    }
                                    repeat(columns - row.cards.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Semantic Categorized Grouped Lists (DEVICE, PERSONAL, PRIVACY & SECURITY, SYSTEM)
            groupedSections.forEach { (bucket, items) ->
                ConnectedGroup(label = stringResource(bucket.labelRes)) {
                    items.forEachIndexed { index, item ->
                        ConnectedNavRow(
                            title = item.title,
                            summary = item.summary,
                            icon = resolveExtraSettingIcon(item.key, item.title, item.summary),
                            tone = ExpressiveTone.PRIMARY,
                            index = index,
                            count = items.size,
                            onClick = { state.onItemClick(item.key) },
                        )
                    }
                }
            }
        }

        if (showLayoutSheet) {
            SettingsLayoutBottomSheet(
                config = layoutConfig,
                onConfigChange = { updated ->
                    layoutConfig = updated
                    saveHomeLayoutConfig(context, updated)
                },
                onIconShapeChange = { shape ->
                    runCatching {
                        Settings.System.putInt(context.contentResolver, KEY_ICON_BADGE_SHAPE, shape.id)
                    }
                },
                onOpenAdvanced = {
                    showLayoutSheet = false
                    showAdvancedDialog = true
                },
                onReset = {
                    val defaults = HomeLayoutConfig()
                    layoutConfig = defaults
                    saveHomeLayoutConfig(context, defaults)
                    runCatching {
                        Settings.System.putInt(
                            context.contentResolver,
                            KEY_ICON_BADGE_SHAPE,
                            IconBadgeShape.SCALLOP.id,
                        )
                    }
                },
                onDismiss = { showLayoutSheet = false },
            )
        }

        if (showAdvancedDialog) {
            SettingsLayoutAdvancedDialog(
                config = layoutConfig,
                candidates = allBentoCandidates,
                onConfigChange = { updated ->
                    layoutConfig = updated
                    saveHomeLayoutConfig(context, updated)
                },
                onIconShapeChange = { shape ->
                    runCatching {
                        Settings.System.putInt(context.contentResolver, KEY_ICON_BADGE_SHAPE, shape.id)
                    }
                },
                onOpenIconPacks = {
                    showAdvancedDialog = false
                    runCatching { context.startActivity(ZeroOneHubLink.intent("icon_packs")) }
                },
                onReset = {
                    val defaults = HomeLayoutConfig()
                    layoutConfig = defaults
                    saveHomeLayoutConfig(context, defaults)
                    runCatching {
                        Settings.System.putInt(
                            context.contentResolver,
                            KEY_ICON_BADGE_SHAPE,
                            IconBadgeShape.SCALLOP.id,
                        )
                    }
                },
                onDismiss = { showAdvancedDialog = false },
            )
        }
    }
}

private data class StatusBentoModel(
    val key: String,
    val label: String,
    val headline: String,
    val subtext: String,
    val icon: ImageVector,
    val themedIcon: ImageBitmap? = null,
    val tone: ExpressiveTone,
    val lobes: Int,
    val progressFraction: Float? = null,
)

private data class PackedBentoRow(
    val isWide: Boolean,
    val cards: List<StatusBentoModel>,
)

private fun packBentoRows(
    cards: List<StatusBentoModel>,
    columns: Int,
    wideKeys: Set<String>,
): List<PackedBentoRow> {
    val rows = mutableListOf<PackedBentoRow>()
    val pending = mutableListOf<StatusBentoModel>()
    for (card in cards) {
        if (card.key in wideKeys) {
            if (pending.isNotEmpty()) {
                rows += PackedBentoRow(isWide = false, cards = pending.toList())
                pending.clear()
            }
            rows += PackedBentoRow(isWide = true, cards = listOf(card))
        } else {
            pending += card
            if (pending.size >= columns) {
                rows += PackedBentoRow(isWide = false, cards = pending.toList())
                pending.clear()
            }
        }
    }
    if (pending.isNotEmpty()) {
        rows += PackedBentoRow(isWide = false, cards = pending.toList())
    }
    return rows
}

@Composable
private fun DeviceHeroCard(
    telemetry: HomeTelemetry,
    joinedBottom: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val heroStart = if (isDark) {
        lerp(colors.primaryContainer, lerp(Color(0xFF0A0C0E), colors.surface, 0.25f), 0.18f)
    } else {
        lerp(colors.primaryContainer, Color.White, 0.08f)
    }
    val heroEnd = if (isDark) {
        lerp(colors.primaryContainer, lerp(Color(0xFF0A0C0E), colors.surface, 0.25f), 0.56f)
    } else {
        lerp(colors.primaryContainer, colors.surfaceContainerLow, 0.28f)
    }
    val ink = if (isDark) Color(0xFFF0F4F5) else colors.onPrimaryContainer
    val subInk = ink.copy(alpha = 0.72f)
    val greenOk = if (isDark) Color(0xFF6EE7A0) else Color(0xFF15803D)
    val shape = if (joinedBottom) {
        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    } else {
        RoundedCornerShape(28.dp)
    }
    val subtitle = stringResource(
        R.string.zeroone_home_os_subtitle,
        telemetry.zeroOneVersion,
        telemetry.androidVersion,
    )
    val animationsEnabled = LocalAnimationsEnabled.current
    val phase = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "home_silk_waves")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "home_silk_phase",
        ).value
    } else {
        0f
    }

    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "${telemetry.deviceName}, $subtitle" },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(heroStart, heroEnd))),
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val drift1 = sin(phase) * h * 0.05f
                val drift2 = sin(phase + 2.1f) * h * 0.06f
                val drift3 = sin(phase + 4.2f) * h * 0.04f

                val strokeAlpha1 = if (isDark) 0.30f else 0.22f
                val strokeAlpha2 = if (isDark) 0.20f else 0.14f
                val veilColor = if (isDark) colors.primary else Color.White
                val veilAlpha = if (isDark) 0.14f else 0.36f

                val strokeBrush1 = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.5f to colors.primary.copy(alpha = strokeAlpha1),
                    1f to Color.Transparent,
                )
                val strokeBrush2 = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.5f to colors.primary.copy(alpha = strokeAlpha2),
                    1f to Color.Transparent,
                )
                val veilBrush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.5f to veilColor.copy(alpha = veilAlpha),
                    1f to Color.Transparent,
                )

                val p1 = Path().apply {
                    moveTo(-w * 0.06f, h * 0.50f + drift1)
                    cubicTo(
                        w * 0.18f, h * 0.24f - drift1,
                        w * 0.38f, h * 0.72f + drift2,
                        w * 0.58f, h * 0.45f - drift1 * 0.6f,
                    )
                    cubicTo(
                        w * 0.75f, h * 0.22f + drift2,
                        w * 0.89f, h * 0.62f - drift1,
                        w * 1.06f, h * 0.42f + drift1,
                    )
                }
                val p2 = Path().apply {
                    moveTo(-w * 0.06f, h * 0.58f + drift2)
                    cubicTo(
                        w * 0.22f, h * 0.76f - drift2,
                        w * 0.42f, h * 0.24f + drift1,
                        w * 0.64f, h * 0.55f - drift2 * 0.7f,
                    )
                    cubicTo(
                        w * 0.80f, h * 0.72f + drift1,
                        w * 0.92f, h * 0.36f - drift2,
                        w * 1.06f, h * 0.52f + drift2,
                    )
                }
                val veil = Path().apply {
                    moveTo(-w * 0.06f, h * 0.44f + drift3)
                    cubicTo(
                        w * 0.26f, h * 0.64f - drift3,
                        w * 0.48f, h * 0.35f + drift1 * 0.7f,
                        w * 0.70f, h * 0.58f - drift3,
                    )
                    cubicTo(
                        w * 0.85f, h * 0.72f + drift3,
                        w * 0.95f, h * 0.46f - drift1 * 0.5f,
                        w * 1.06f, h * 0.55f + drift3,
                    )
                    lineTo(w * 1.06f, h)
                    lineTo(-w * 0.06f, h)
                    close()
                }
                drawPath(veil, brush = veilBrush)
                drawPath(p2, brush = strokeBrush2, style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
                drawPath(p1, brush = strokeBrush1, style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = telemetry.deviceName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = subInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = greenOk,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.zeroone_home_status_up_to_date),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = greenOk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (telemetry.patchLabel.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = subInk,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = stringResource(R.string.zeroone_home_status_patch, telemetry.patchLabel),
                                style = MaterialTheme.typography.labelSmall,
                                color = subInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Standalone slashed-'0' ZeroOne brand mark (matching the '0ne' identity)
                ZeroOneHeroSlashedZeroMark(
                    ringColor = ink.copy(alpha = 0.90f),
                    slashColor = colors.primary,
                    modifier = Modifier.size(width = 66.dp, height = 84.dp),
                )
            }
        }
    }
}

@Composable
private fun ZeroOneHeroSlashedZeroMark(
    ringColor: Color,
    slashColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.50f
            val cy = h * 0.50f
            val rx = w * 0.28f
            val hh = h * 0.37f
            val ringStroke = (w * 0.135f).coerceAtLeast(6.dp.toPx())

            // Upper-left half-arc + left vertical stem of '0' (stops cleanly before slash)
            val pathUl = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx + rx * 0.56f, cy - hh + rx * 0.12f)
                cubicTo(
                    cx + rx * 0.12f, cy - hh - rx * 0.08f,
                    cx - rx, cy - hh + rx * 0.18f,
                    cx - rx, cy - hh + rx,
                )
                lineTo(cx - rx, cy + hh * 0.16f)
            }
            // Lower-right vertical stem + bottom half-arc of '0' (starts cleanly after slash)
            val pathLr = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx + rx, cy - hh * 0.16f)
                lineTo(cx + rx, cy + hh - rx)
                cubicTo(
                    cx + rx, cy + hh - rx * 0.18f,
                    cx - rx * 0.12f, cy + hh + rx * 0.08f,
                    cx - rx * 0.56f, cy + hh - rx * 0.12f,
                )
            }
            drawPath(pathUl, color = ringColor, style = Stroke(width = ringStroke, cap = StrokeCap.Butt))
            drawPath(pathLr, color = ringColor, style = Stroke(width = ringStroke, cap = StrokeCap.Butt))

            // Iconic 45-degree vertical-beveled diagonal Monet slash
            val halfV = w * 0.105f
            val sx0 = cx - rx * 1.48f
            val sx1 = cx + rx * 1.48f
            val sy0 = cy + rx * 1.48f
            val sy1 = cy - rx * 1.48f
            val slashPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(sx0, sy0 + halfV)
                lineTo(sx0, sy0 - halfV)
                lineTo(sx1, sy1 - halfV)
                lineTo(sx1, sy1 + halfV)
                close()
            }
            drawPath(slashPath, color = slashColor)
        }
    }
}

@Composable
internal fun ZeroOneHubJoinedCard(
    joinedTop: Boolean,
    onClick: () -> Unit,
    iconSlot: (@Composable () -> Unit)? = null,
    rgbBorder: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val rgbPhase = rememberInfiniteTransition(label = "zeroOneHubRgb").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "zeroOneHubRgbPhase",
    )
    val container = if (isDark) colors.surfaceContainerHigh else colors.surfaceContainerLowest
    val shape = if (joinedTop) {
        RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 28.dp, bottomEnd = 28.dp)
    } else {
        RoundedCornerShape(28.dp)
    }
    val title = stringResource(R.string.zeroone_home_hub_title)
    val summary = stringResource(R.string.zeroone_home_hub_summary)

    Surface(
        onClick = onClick,
        shape = shape,
        color = container,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (rgbBorder) Modifier.zeroOneHubRgbBorder(shape, isDark) { rgbPhase.value } else Modifier)
            .semantics { contentDescription = "$title, $summary" },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (iconSlot != null) {
                iconSlot()
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_zeroone_mark),
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private val ZeroOneHubRgbPalette = listOf(
    Color(0xFFFF5F6D),
    Color(0xFFFFC371),
    Color(0xFF47E891),
    Color(0xFF3FA9FF),
    Color(0xFFB36BFF),
    Color(0xFFFF5F6D),
)

/**
 * Animated RGB outline for the ZeroOne Hub card. Colours are slightly deepened in light mode so
 * the outline keeps contrast against the light card; dark mode uses the bright palette.
 */
private fun Modifier.zeroOneHubRgbBorder(
    shape: Shape,
    isDark: Boolean,
    phase: () -> Float,
): Modifier = this.drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val strokeWidth = 2.dp.toPx()
    val palette = if (isDark) {
        ZeroOneHubRgbPalette
    } else {
        ZeroOneHubRgbPalette.map { lerp(it, Color.Black, 0.12f) }
    }
    onDrawWithContent {
        drawContent()
        val width = size.width
        val shift = phase() * width
        drawOutline(
            outline = outline,
            brush = Brush.linearGradient(
                colors = palette,
                start = Offset(shift, 0f),
                end = Offset(shift + width, 0f),
                tileMode = TileMode.Repeated,
            ),
            style = Stroke(width = strokeWidth),
        )
    }
}

/**
 * Material 3 style color harmonization: shifts [anchorHue] gently toward [seedHue] along the
 * shortest wheel arc (capped at +/-15 deg, matching M3 Blend.harmonize) and scales chroma down
 * gracefully when the user's wallpaper is monochrome/neutral so cards stay cohesive with any
 * Monet palette without ever inverting or losing their semantic identity.
 */
private fun harmonizeHue(anchorHue: Float, seedHue: Float, seedSat: Float): Float {
    if (seedSat < 0.06f) return anchorHue
    val diff = ((seedHue - anchorHue + 540f) % 360f) - 180f
    val shift = (diff * 0.35f).coerceIn(-15f, 15f)
    return ((anchorHue + shift) % 360f + 360f) % 360f
}

/**
 * Calm, editorial tonal card palette for the 4 Live Status Bento cards.
 * Keeps recognizable semantic hues (Blue/Network, Emerald/Battery, Amber/Storage, Violet/Display)
 * harmonized gently toward the active Monet primary color at WCAG-safe contrast in both themes.
 */
private fun semanticStatusTone(
    hue: Float,
    background: Color,
    isDark: Boolean,
    chromaScale: Float = 1.0f,
): TonePair {
    val darkPage = isDark || background.luminance() < 0.18f
    val sat = (if (darkPage) 0.36f else 0.42f) * chromaScale.coerceIn(0.42f, 1.08f)
    val lightness = if (darkPage) 0.165f else 0.90f
    var container = hsl(hue, sat, lightness)
    val minContrast = if (darkPage) 1.32f else 1.15f
    var l = lightness
    while (contrast(container, background) < minContrast) {
        val next = (l + if (darkPage) 0.01f else -0.01f).coerceIn(if (darkPage) 0.14f else 0.78f, if (darkPage) 0.24f else 0.92f)
        if (next == l) break
        l = next
        container = hsl(hue, sat, l)
    }
    val badge = if (darkPage) {
        hsl(hue, (sat + 0.08f * chromaScale).coerceAtMost(0.55f), (l + 0.11f).coerceAtMost(0.32f))
    } else {
        lerp(container, Color.White, 0.70f)
    }
    val onContainer = readableOn(
        if (darkPage) hsl(hue, 0.25f * chromaScale, 0.93f) else hsl(hue, 0.55f * chromaScale, 0.16f),
        container,
        minRatio = 7.0f,
    )
    val accent = readableOn(
        if (darkPage) hsl(hue, (0.78f * chromaScale).coerceIn(0.24f, 0.82f), 0.78f)
        else hsl(hue, (0.72f * chromaScale).coerceIn(0.24f, 0.78f), 0.34f),
        container,
        minRatio = 4.8f,
    )
    val onBadge = readableOn(
        if (darkPage) accent else hsl(hue, (0.72f * chromaScale).coerceIn(0.24f, 0.78f), 0.32f),
        badge,
        minRatio = 4.5f,
    )
    return TonePair(
        container = container,
        onContainer = onContainer,
        supporting = readableOn(onContainer.copy(alpha = 0.74f), container, minRatio = 4.5f),
        badge = badge,
        onBadge = onBadge,
        accent = accent,
    )
}

@Composable
private fun resolveCardTone(
    cardKey: String,
    defaultTone: ExpressiveTone,
    config: HomeLayoutConfig,
): TonePair {
    val background = rememberPageBackground()
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val perCardArgb = config.customColors[cardKey]
    if (perCardArgb != null) {
        return remember(perCardArgb, background, isDark) {
            customToneForColor(Color(perCardArgb), background, isDark)
        }
    }
    val seedHsl = remember(colors.primary) { colors.primary.toHsl() }
    val chromaScale = if (seedHsl.saturation < 0.20f) {
        0.46f + (seedHsl.saturation / 0.20f).coerceIn(0f, 1f) * 0.54f
    } else {
        1.0f
    }
    return when (config.colorMode) {
        COLOR_MODE_MONET -> {
            remember(seedHsl.hue, chromaScale, background, isDark) {
                semanticStatusTone(seedHsl.hue, background, isDark, chromaScale = chromaScale)
            }
        }
        COLOR_MODE_NEUTRAL -> remember(colors, isDark) {
            TonePair(
                container = if (isDark) colors.surfaceContainerHigh else colors.surfaceContainerLowest,
                onContainer = colors.onSurface,
                supporting = colors.onSurfaceVariant,
                badge = colors.primaryContainer,
                onBadge = colors.onPrimaryContainer,
                accent = colors.primary,
            )
        }
        COLOR_MODE_CUSTOM -> {
            val globalArgb = config.customColors[GLOBAL_COLOR_KEY] ?: CARD_CUSTOM_SWATCHES.first()
            remember(globalArgb, background, isDark) {
                customToneForColor(Color(globalArgb), background, isDark)
            }
        }
        else -> {
            val anchorHue = when (cardKey) {
                "top_level_network" -> 218f // Cobalt Blue
                "top_level_battery" -> 148f // Emerald Green
                "top_level_storage" -> 38f  // Warm Amber
                "top_level_display" -> 274f // Soft Violet
                else -> when (defaultTone) {
                    ExpressiveTone.MINT -> 148f
                    ExpressiveTone.AMBER -> 38f
                    ExpressiveTone.TERTIARY -> 274f
                    else -> 218f
                }
            }
            val harmonizedHue = remember(anchorHue, seedHsl.hue, seedHsl.saturation) {
                harmonizeHue(anchorHue, seedHsl.hue, seedHsl.saturation)
            }
            remember(harmonizedHue, chromaScale, background, isDark) {
                semanticStatusTone(harmonizedHue, background, isDark, chromaScale = chromaScale)
            }
        }
    }
}

private fun customToneForColor(seed: Color, background: Color, isDark: Boolean): TonePair {
    val h = seed.toHsl()
    val sat = h.saturation.coerceIn(if (isDark) 0.34f else 0.38f, 0.68f)
    val darkPage = background.luminance() < 0.18f || isDark
    val (minLight, maxLight) = if (darkPage) 0.14f to 0.34f else 0.72f to 0.91f
    val targetContrast = if (darkPage) CARD_CONTRAST_DARK else CARD_CONTRAST_LIGHT
    val direction = if (darkPage) 1f else -1f
    var lightness = if (darkPage) 0.19f else 0.86f
    var container = hsl(h.hue, sat, lightness)
    while (contrast(container, background) < targetContrast) {
        val next = (lightness + direction * 0.015f).coerceIn(minLight, maxLight)
        if (next == lightness) break
        lightness = next
        container = hsl(h.hue, sat, lightness)
    }
    val lightCard = container.luminance() > 0.35f
    val badge = if (lightCard) {
        lerp(container, Color.White, 0.68f)
    } else {
        hsl(h.hue, (sat + 0.06f).coerceAtMost(0.75f), (lightness + 0.11f).coerceAtMost(0.48f))
    }
    val onContainer = readableOn(
        if (lightCard) hsl(h.hue, 0.50f, 0.16f) else hsl(h.hue, 0.30f, 0.95f),
        container,
        minRatio = 7.0f,
    )
    val onBadge = readableOn(
        if (badge.luminance() > 0.35f) hsl(h.hue, 0.62f, 0.30f) else hsl(h.hue, 0.36f, 0.96f),
        badge,
        minRatio = 4.5f,
    )
    return TonePair(
        container = container,
        onContainer = onContainer,
        supporting = readableOn(onContainer.copy(alpha = 0.78f), container, minRatio = 4.5f),
        badge = badge,
        onBadge = onBadge,
        accent = hsl(h.hue, (sat + 0.18f).coerceAtMost(0.85f), if (lightCard) 0.36f else 0.78f),
    )
}

@Composable
private fun rememberPageBackground(): Color {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val fallback = MaterialTheme.colorScheme.surfaceContainerLow
    return remember(context, configuration, fallback) {
        val value = TypedValue()
        val resolved = context.theme.resolveAttribute(android.R.attr.colorBackground, value, true)
        if (resolved && value.type in TypedValue.TYPE_FIRST_COLOR_INT..TypedValue.TYPE_LAST_COLOR_INT) {
            Color(value.data).copy(alpha = 1f)
        } else {
            fallback
        }
    }
}

private const val MIN_HUE_GAP = 45f
private const val CARD_CONTRAST_DARK = 1.45f
private const val CARD_CONTRAST_LIGHT = 1.25f

private class Hsl(val hue: Float, val saturation: Float, val lightness: Float)

private fun Color.toHsl(): Hsl {
    val max = maxOf(red, green, blue)
    val min = minOf(red, green, blue)
    val lightness = (max + min) / 2f
    val delta = max - min
    if (delta < 1e-4f) return Hsl(0f, 0f, lightness)
    val saturation = delta / (1f - abs(2f * lightness - 1f))
    val hue = when (max) {
        red -> 60f * (((green - blue) / delta) % 6f)
        green -> 60f * ((blue - red) / delta + 2f)
        else -> 60f * ((red - green) / delta + 4f)
    }
    return Hsl((hue + 360f) % 360f, saturation.coerceIn(0f, 1f), lightness)
}

private fun hsl(hue: Float, saturation: Float, lightness: Float): Color = Color.hsl(
    hue = ((hue % 360f) + 360f) % 360f,
    saturation = saturation.coerceIn(0f, 1f),
    lightness = lightness.coerceIn(0f, 1f),
)

private fun hueGap(a: Float, b: Float): Float {
    val d = abs(a - b) % 360f
    return if (d > 180f) 360f - d else d
}

private fun contrast(a: Color, b: Color): Float {
    val la = a.compositeOver(b).luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return maxOf(la, lb) / minOf(la, lb)
}

private fun readableOn(ink: Color, surface: Color, minRatio: Float): Color {
    if (contrast(ink, surface) >= minRatio) return ink
    val target = if (surface.luminance() > 0.35f) Color(0xFF0E1118) else Color(0xFFF6F7FB)
    for (step in 1..20) {
        val candidate = lerp(ink, target, step / 20f)
        if (contrast(candidate, surface) >= minRatio) return candidate
    }
    return target
}

private fun separateFromBackground(base: TonePair, background: Color): TonePair {
    val bg = background.toHsl()
    val card = base.container.toHsl()
    val bgLuminance = background.luminance()
    val darkPage = bgLuminance < 0.18f

    val tintedPage = bg.saturation > 0.12f && bg.lightness in 0.05f..0.97f
    val hue = if (tintedPage && hueGap(card.hue, bg.hue) < MIN_HUE_GAP) card.hue + 180f else card.hue
    val saturation = card.saturation.coerceIn(if (darkPage) 0.28f else 0.32f, 0.58f)

    val (minLight, maxLight) = if (darkPage) 0.13f to 0.34f else 0.66f to 0.92f
    val direction = when {
        darkPage -> 1f
        bgLuminance > 0.5f -> -1f
        base.container.luminance() >= bgLuminance -> 1f
        else -> -1f
    }
    val target = if (darkPage) CARD_CONTRAST_DARK else CARD_CONTRAST_LIGHT
    var lightness = card.lightness.coerceIn(minLight, maxLight)
    var container = hsl(hue, saturation, lightness)
    while (contrast(container, background) < target) {
        val next = (lightness + direction * 0.01f).coerceIn(minLight, maxLight)
        if (next == lightness) break
        lightness = next
        container = hsl(hue, saturation, lightness)
    }

    val lightCard = container.luminance() > 0.35f
    val badge = if (lightCard) {
        lerp(container, Color.White, 0.72f)
    } else {
        hsl(hue, saturation + 0.05f, (lightness + 0.10f).coerceAtMost(0.46f))
    }
    val onContainer = readableOn(
        if (lightCard) hsl(hue, 0.50f, 0.17f) else hsl(hue, 0.32f, 0.94f),
        container,
        minRatio = 7.0f,
    )
    val onBadge = readableOn(
        if (badge.luminance() > 0.35f) hsl(hue, 0.60f, 0.32f) else hsl(hue, 0.38f, 0.96f),
        badge,
        minRatio = 4.5f,
    )
    return TonePair(
        container = container,
        onContainer = onContainer,
        supporting = readableOn(onContainer.copy(alpha = 0.78f), container, minRatio = 4.5f),
        badge = badge,
        onBadge = onBadge,
        accent = hsl(hue, (saturation + 0.20f).coerceAtMost(0.85f), if (lightCard) 0.34f else 0.76f),
    )
}

@Composable
private fun StatusCardIcon(
    model: StatusBentoModel,
    tone: TonePair,
    sizeDp: Int = 36,
) {
    val bmp = model.themedIcon
    if (bmp != null) {
        CookieIconBadge(
            painter = BitmapPainter(bmp),
            containerColor = tone.badge,
            iconTint = tone.onBadge,
            lobes = model.lobes,
            size = sizeDp.dp,
            iconSize = (sizeDp * 0.52f).dp,
        )
    } else {
        CookieIconBadge(
            icon = model.icon,
            containerColor = tone.badge,
            iconTint = tone.onBadge,
            lobes = model.lobes,
            size = sizeDp.dp,
            iconSize = (sizeDp * 0.52f).dp,
        )
    }
}

@Composable
private fun StatusBentoCard(
    model: StatusBentoModel,
    config: HomeLayoutConfig,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tone = resolveCardTone(model.key, model.tone, config)
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(
        interactionSource,
        baseRadius = if (compact) 22.dp else 26.dp,
    )
    val minHeight = when {
        compact -> 120.dp
        config.cardSize == CARD_SIZE_LARGE -> 162.dp
        else -> 142.dp
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = tone.container,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                contentDescription = "${model.label}, ${model.headline}, ${model.subtext}"
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .defaultMinSize(minHeight = minHeight)
                .padding(horizontal = if (compact) 14.dp else 16.dp, vertical = if (compact) 12.dp else 15.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = model.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = tone.supporting,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                StatusCardIcon(model = model, tone = tone, sizeDp = if (compact) 32 else 36)
            }

            Spacer(Modifier.height(if (compact) 8.dp else 12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = model.headline,
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = tone.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = model.subtext,
                    style = MaterialTheme.typography.bodySmall,
                    color = tone.supporting,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (model.progressFraction != null) {
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(tone.onContainer.copy(alpha = 0.16f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(model.progressFraction.coerceIn(0.03f, 1f))
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(tone.accent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBentoWideCard(
    model: StatusBentoModel,
    config: HomeLayoutConfig,
    onClick: () -> Unit,
) {
    val tone = resolveCardTone(model.key, model.tone, config)
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(interactionSource, baseRadius = 26.dp)

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = tone.container,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusCardIcon(model = model, tone = tone, sizeDp = 40)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = model.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = tone.supporting,
                    )
                    Text(
                        text = "${model.headline} · ${model.subtext}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tone.onContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = tone.supporting,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (model.progressFraction != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(tone.onContainer.copy(alpha = 0.16f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(model.progressFraction.coerceIn(0.03f, 1f))
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(tone.accent),
                    )
                }
            }
        }
    }
}

/** Page 5: Clean ModalBottomSheet for Settings layout with live mini-preview & segmented pills. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SettingsLayoutBottomSheet(
    config: HomeLayoutConfig,
    onConfigChange: (HomeLayoutConfig) -> Unit,
    onIconShapeChange: (IconBadgeShape) -> Unit,
    onOpenAdvanced: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptic = rememberHaptic()
    val currentIconShape = LocalIconBadgeShape.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.zeroone_home_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = colors.onSurface,
            )

            // Live mini-wireframe preview reflecting layoutMode, columns, colorMode & iconShape
            SettingsLayoutLivePreview(
                config = config,
                iconShape = currentIconShape,
            )

            // 1. Homepage style: Bento | Compact | List
            SheetSegmentedSection(
                label = stringResource(R.string.zeroone_home_layout_section),
                options = listOf(
                    LAYOUT_BENTO_FULL to stringResource(R.string.zeroone_home_layout_bento_full),
                    LAYOUT_BENTO_COMPACT to stringResource(R.string.zeroone_home_layout_bento_compact),
                    LAYOUT_LIST to stringResource(R.string.zeroone_home_layout_list),
                ),
                selected = config.layoutMode,
                onSelect = { mode ->
                    haptic(Haptic.TICK)
                    onConfigChange(config.copy(layoutMode = mode))
                },
            )

            // 2. Columns: Auto | 2 | 3 (smoothly hidden in List mode)
            AnimatedVisibility(visible = config.layoutMode != LAYOUT_LIST) {
                SheetSegmentedSection(
                    label = stringResource(R.string.zeroone_home_sheet_columns),
                    options = listOf(
                        0 to stringResource(R.string.zeroone_home_columns_auto),
                        2 to "2",
                        3 to "3",
                    ),
                    selected = config.columnsOverride,
                    onSelect = { cols ->
                        haptic(Haptic.TICK)
                        onConfigChange(config.copy(columnsOverride = cols))
                    },
                )
            }

            // 3. Card colour: Dynamic | Monet | Neutral | Custom
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SheetSegmentedSection(
                    label = stringResource(R.string.zeroone_home_sheet_card_color),
                    options = listOf(
                        COLOR_MODE_DYNAMIC to stringResource(R.string.zeroone_home_color_dynamic),
                        COLOR_MODE_MONET to stringResource(R.string.zeroone_home_color_monet),
                        COLOR_MODE_NEUTRAL to stringResource(R.string.zeroone_home_color_neutral),
                        COLOR_MODE_CUSTOM to stringResource(R.string.zeroone_home_color_custom),
                    ),
                    selected = config.colorMode,
                    onSelect = { mode ->
                        haptic(Haptic.TICK)
                        onConfigChange(config.copy(colorMode = mode))
                    },
                )
                AnimatedVisibility(visible = config.colorMode == COLOR_MODE_CUSTOM) {
                    val activeGlobal = config.customColors[GLOBAL_COLOR_KEY] ?: CARD_CUSTOM_SWATCHES.first()
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CARD_CUSTOM_SWATCHES.forEach { argb ->
                            val selected = activeGlobal == argb
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .clickable {
                                        haptic(Haptic.TICK)
                                        val nextMap = config.customColors.toMutableMap()
                                        nextMap[GLOBAL_COLOR_KEY] = argb
                                        onConfigChange(config.copy(customColors = nextMap))
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Icon shape: Cookie | Circle | Squircle
            SheetSegmentedSection(
                label = stringResource(R.string.zeroone_home_sheet_icon_shape),
                options = listOf(
                    IconBadgeShape.SCALLOP to stringResource(R.string.zeroone_home_icon_cookie),
                    IconBadgeShape.CIRCLE to stringResource(R.string.zeroone_icon_shape_circle),
                    IconBadgeShape.SQUIRCLE to stringResource(R.string.zeroone_icon_shape_squircle),
                ),
                selected = currentIconShape,
                onSelect = { shapeOpt ->
                    haptic(Haptic.TICK)
                    onIconShapeChange(shapeOpt)
                },
            )

            // Door to full power-user options (card size, 5 icon shapes, header toggles, reorder, icon packs)
            Surface(
                onClick = {
                    haptic(Haptic.CLICK)
                    onOpenAdvanced()
                },
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.zeroone_home_sheet_advanced),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.zeroone_home_sheet_advanced_sub),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Bottom action buttons: Reset | Done
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    onClick = {
                        haptic(Haptic.CLICK)
                        onReset()
                    },
                    shape = CircleShape,
                    color = colors.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.zeroone_home_reset_layout),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                        )
                    }
                }
                Surface(
                    onClick = {
                        haptic(Haptic.CLICK)
                        onDismiss()
                    },
                    shape = CircleShape,
                    color = colors.primary,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.zeroone_home_done),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsLayoutLivePreview(
    config: HomeLayoutConfig,
    iconShape: IconBadgeShape,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val frameBg = if (isDark) colors.surfaceContainerLowest else colors.surfaceContainer
    val heroTint = colors.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.85f)
    val customSeed = Color(config.customColors[GLOBAL_COLOR_KEY] ?: CARD_CUSTOM_SWATCHES.first())

    val seedHsl = remember(colors.primary) { colors.primary.toHsl() }
    val chromaScale = if (seedHsl.saturation < 0.20f) {
        0.46f + (seedHsl.saturation / 0.20f).coerceIn(0f, 1f) * 0.54f
    } else {
        1.0f
    }
    fun previewTileColor(idx: Int): Color = when (config.colorMode) {
        COLOR_MODE_NEUTRAL -> colors.surfaceContainerHigh
        COLOR_MODE_MONET -> hsl(seedHsl.hue, (if (isDark) 0.36f else 0.42f) * chromaScale, if (isDark) 0.20f else 0.88f)
        COLOR_MODE_CUSTOM -> customSeed.copy(alpha = if (isDark) 0.34f else 0.22f)
        else -> {
            val anchor = when (idx % 4) {
                0 -> 218f
                1 -> 148f
                2 -> 38f
                else -> 274f
            }
            val h = harmonizeHue(anchor, seedHsl.hue, seedHsl.saturation)
            hsl(h, (if (isDark) 0.36f else 0.42f) * chromaScale, if (isDark) 0.20f else 0.88f)
        }
    }

    val dotShape = when (iconShape) {
        IconBadgeShape.CIRCLE -> CircleShape
        IconBadgeShape.SQUIRCLE -> RoundedCornerShape(4.dp)
        IconBadgeShape.ROUNDED_SQUARE -> RoundedCornerShape(3.dp)
        else -> RoundedCornerShape(5.dp)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = frameBg,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Search bar stub
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.40f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(colors.onSurfaceVariant.copy(alpha = 0.24f)),
            )
            // Hero bar stub
            if (config.showHero) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(heroTint),
                )
            }
            if (config.layoutMode == LAYOUT_LIST) {
                repeat(3) { idx ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.surfaceContainerHigh)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(dotShape)
                                .background(colors.primary),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colors.onSurfaceVariant.copy(alpha = 0.35f)),
                        )
                    }
                }
            } else {
                val cols = if (config.columnsOverride == 3) 3 else 2
                val tileHeight = if (config.layoutMode == LAYOUT_BENTO_COMPACT) 24.dp else 32.dp
                val rows = if (cols == 3) 2 else 2
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (c in 0 until cols) {
                            val idx = r * cols + c
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(tileHeight)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(previewTileColor(idx))
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(dotShape)
                                        .background(colors.primary),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.55f)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(colors.onSurfaceVariant.copy(alpha = 0.36f)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> SheetSegmentedSection(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
        )
        Surface(
            shape = CircleShape,
            color = colors.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                options.forEach { (value, text) ->
                    val isSelected = value == selected
                    Surface(
                        onClick = { onSelect(value) },
                        shape = CircleShape,
                        color = if (isSelected) colors.primary else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 38.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = text,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Power-user dialog preserving card size, all 5 icon shapes, hero/hub toggles, per-card arrange/color & Icon packs. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsLayoutAdvancedDialog(
    config: HomeLayoutConfig,
    candidates: List<StatusBentoModel>,
    onConfigChange: (HomeLayoutConfig) -> Unit,
    onIconShapeChange: (IconBadgeShape) -> Unit,
    onOpenIconPacks: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptic = rememberHaptic()
    val currentIconShape = LocalIconBadgeShape.current
    var colorPickerCard by remember { mutableStateOf<StatusBentoModel?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = colors.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(R.string.zeroone_home_sheet_advanced),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. Card size
                if (config.layoutMode != LAYOUT_LIST) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.zeroone_home_card_size_section),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                CARD_SIZE_COMPACT to R.string.zeroone_home_size_compact,
                                CARD_SIZE_MEDIUM to R.string.zeroone_home_size_balanced,
                                CARD_SIZE_LARGE to R.string.zeroone_home_size_large,
                            ).forEach { (sizeMode, labelRes) ->
                                val selected = config.cardSize == sizeMode
                                Surface(
                                    onClick = {
                                        haptic(Haptic.TICK)
                                        onConfigChange(config.copy(cardSize = sizeMode))
                                    },
                                    shape = CircleShape,
                                    color = if (selected) colors.secondaryContainer else colors.surfaceContainerHighest,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. All 5 Icon badge shapes + Icon packs shortcut
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.zeroone_home_icon_shape_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    val shapeItems = listOf(
                        IconBadgeShape.SCALLOP to R.string.zeroone_home_icon_cookie,
                        IconBadgeShape.CIRCLE to R.string.zeroone_icon_shape_circle,
                        IconBadgeShape.SQUIRCLE to R.string.zeroone_icon_shape_squircle,
                        IconBadgeShape.ROUNDED_SQUARE to R.string.zeroone_icon_shape_rounded,
                        IconBadgeShape.NONE to R.string.zeroone_icon_shape_none,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        shapeItems.forEach { (shapeOpt, labelRes) ->
                            val selected = currentIconShape == shapeOpt
                            Surface(
                                onClick = {
                                    haptic(Haptic.TICK)
                                    onIconShapeChange(shapeOpt)
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) colors.primaryContainer else colors.surfaceContainerHighest,
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    CookieIconBadge(
                                        icon = Icons.Rounded.Palette,
                                        containerColor = if (selected) colors.primary else colors.surfaceContainerLow,
                                        iconTint = if (selected) colors.onPrimary else colors.onSurface,
                                        badgeStyle = shapeOpt,
                                        size = 34.dp,
                                        iconSize = 18.dp,
                                    )
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            haptic(Haptic.CLICK)
                            onOpenIconPacks()
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = colors.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.zeroone_home_open_icon_packs),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onPrimaryContainer,
                                )
                                Text(
                                    text = stringResource(R.string.zeroone_home_open_icon_packs_summary),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // 3. Header cards visibility
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.zeroone_home_cards_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceContainerHighest,
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.zeroone_home_show_hero),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface,
                                )
                                ExpressiveSwitch(
                                    checked = config.showHero,
                                    onCheckedChange = { checked ->
                                        onConfigChange(config.copy(showHero = checked))
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.zeroone_home_show_hub),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface,
                                )
                                ExpressiveSwitch(
                                    checked = config.showHub,
                                    onCheckedChange = { checked ->
                                        onConfigChange(config.copy(showHub = checked))
                                    },
                                )
                            }
                        }
                    }
                }

                // 4. Per-card arrange, hide, wide & custom color
                if (config.layoutMode != LAYOUT_LIST && candidates.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.zeroone_home_bento_tiles_section),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            candidates.forEachIndexed { idx, card ->
                                val shownInBento = card.key !in config.hiddenBentoKeys
                                val isWide = card.key in config.wideBentoKeys
                                val cardCustomArgb = config.customColors[card.key]

                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = colors.surfaceContainerHighest,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        IconButton(
                                            onClick = {
                                                haptic(Haptic.TICK)
                                                val next = config.hiddenBentoKeys.toMutableSet()
                                                if (shownInBento) next.add(card.key) else next.remove(card.key)
                                                onConfigChange(config.copy(hiddenBentoKeys = next))
                                            },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (shownInBento) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                contentDescription = null,
                                                tint = if (shownInBento) colors.primary else colors.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Text(
                                            text = card.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = if (shownInBento) colors.onSurface else colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (shownInBento) {
                                            Surface(
                                                onClick = {
                                                    haptic(Haptic.TICK)
                                                    val nextWide = config.wideBentoKeys.toMutableSet()
                                                    if (isWide) nextWide.remove(card.key) else nextWide.add(card.key)
                                                    onConfigChange(config.copy(wideBentoKeys = nextWide))
                                                },
                                                shape = CircleShape,
                                                color = if (isWide) colors.primary else colors.surfaceContainerLow,
                                            ) {
                                                Text(
                                                    text = stringResource(
                                                        if (isWide) R.string.zeroone_home_card_width_wide
                                                        else R.string.zeroone_home_card_width_tile,
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isWide) colors.onPrimary else colors.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }
                                            Surface(
                                                onClick = {
                                                    haptic(Haptic.TICK)
                                                    colorPickerCard = card
                                                },
                                                shape = CircleShape,
                                                color = if (cardCustomArgb != null) Color(cardCustomArgb) else colors.primaryContainer,
                                                border = BorderStroke(1.dp, colors.outlineVariant),
                                                modifier = Modifier.size(24.dp),
                                            ) {
                                                if (cardCustomArgb == null) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.AutoAwesome,
                                                            contentDescription = null,
                                                            tint = colors.onPrimaryContainer,
                                                            modifier = Modifier.size(13.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        IconButton(
                                            enabled = idx > 0,
                                            onClick = {
                                                haptic(Haptic.TICK)
                                                val list = candidates.map { it.key }.toMutableList()
                                                val prev = list[idx - 1]
                                                list[idx - 1] = list[idx]
                                                list[idx] = prev
                                                onConfigChange(config.copy(bentoOrder = list))
                                            },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowUpward,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        IconButton(
                                            enabled = idx < candidates.lastIndex,
                                            onClick = {
                                                haptic(Haptic.TICK)
                                                val list = candidates.map { it.key }.toMutableList()
                                                val next = list[idx + 1]
                                                list[idx + 1] = list[idx]
                                                list[idx] = next
                                                onConfigChange(config.copy(bentoOrder = list))
                                            },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDownward,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    haptic(Haptic.CLICK)
                    onReset()
                },
            ) {
                Text(stringResource(R.string.zeroone_home_reset_layout))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.zeroone_home_done))
            }
        },
    )

    val cardForColor = colorPickerCard
    if (cardForColor != null) {
        val currentArgb = config.customColors[cardForColor.key]
        AlertDialog(
            onDismissRequest = { colorPickerCard = null },
            shape = RoundedCornerShape(26.dp),
            title = { Text(cardForColor.label, fontWeight = FontWeight.Bold) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = {
                            haptic(Haptic.TICK)
                            val nextMap = config.customColors.toMutableMap()
                            nextMap.remove(cardForColor.key)
                            onConfigChange(config.copy(customColors = nextMap))
                            colorPickerCard = null
                        },
                        shape = CircleShape,
                        color = if (currentArgb == null) colors.primary else colors.surfaceContainerHighest,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (currentArgb == null) colors.onPrimary else colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.zeroone_home_card_color_auto),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (currentArgb == null) colors.onPrimary else colors.onSurfaceVariant,
                            )
                        }
                    }
                    CARD_CUSTOM_SWATCHES.forEach { argb ->
                        val selected = currentArgb == argb
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .clickable {
                                    haptic(Haptic.TICK)
                                    val nextMap = config.customColors.toMutableMap()
                                    nextMap[cardForColor.key] = argb
                                    onConfigChange(config.copy(customColors = nextMap))
                                    colorPickerCard = null
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { colorPickerCard = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}
