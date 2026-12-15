/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */
package com.android.settings.display

import android.content.Context
import android.hardware.display.DisplayManager
import android.provider.Settings
import android.view.Display
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.BasePreferenceController
import kotlin.math.abs
import kotlin.math.roundToInt

internal object RefreshRateHelper {
    const val KEY_MIN_REFRESH_RATE = "min_refresh_rate"
    const val KEY_MAX_REFRESH_RATE = "max_refresh_rate"

    fun supportedRates(context: Context): List<Float> {
        val display =
            context.getSystemService(DisplayManager::class.java)
                ?.getDisplay(Display.DEFAULT_DISPLAY)
                ?: return emptyList()
        val activeMode = display.mode
        return display.supportedModes
            .filter {
                it.physicalWidth == activeMode.physicalWidth &&
                    it.physicalHeight == activeMode.physicalHeight
            }
            .map { it.refreshRate }
            .distinctBy { it.roundToInt() }
            .sorted()
    }

    fun nearestRate(rates: List<Float>, target: Float): Float {
        return rates.minByOrNull { abs(it - target) } ?: rates.first()
    }

    fun readMinRate(context: Context, rates: List<Float>): Float {
        val raw =
            Settings.System.getFloat(
                context.contentResolver,
                Settings.System.MIN_REFRESH_RATE,
                0f,
            )
        return when {
            raw == Float.POSITIVE_INFINITY -> rates.last()
            !raw.isFinite() || raw <= 0f -> rates.first()
            else -> nearestRate(rates, raw)
        }
    }

    fun readPeakRate(context: Context, rates: List<Float>): Float {
        val raw =
            Settings.System.getFloat(
                context.contentResolver,
                Settings.System.PEAK_REFRESH_RATE,
                0f,
            )
        return when {
            !raw.isFinite() || raw <= 0f -> rates.last()
            else -> nearestRate(rates, raw)
        }
    }

    fun populateList(context: Context, list: ListPreference, rates: List<Float>, selected: Float) {
        list.entries =
            rates
                .map { context.getString(R.string.zo_app_refresh_rate_value, it.roundToInt()) }
                .toTypedArray()
        list.entryValues = rates.map { it.roundToInt().toString() }.toTypedArray()
        list.value = selected.roundToInt().toString()
        list.summary = context.getString(R.string.zo_app_refresh_rate_value, selected.roundToInt())
    }
}

class MinRefreshRatePreferenceController(context: Context, key: String) :
    BasePreferenceController(context, key), Preference.OnPreferenceChangeListener {

    private var screenRef: PreferenceScreen? = null

    override fun getAvailabilityStatus(): Int =
        if (RefreshRateHelper.supportedRates(mContext).size > 1) AVAILABLE
        else UNSUPPORTED_ON_DEVICE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        screenRef = screen
    }

    override fun updateState(preference: Preference) {
        val list = preference as? ListPreference ?: return
        val rates = RefreshRateHelper.supportedRates(mContext).takeIf { it.size > 1 } ?: return
        val currentMin = RefreshRateHelper.readMinRate(mContext, rates)
        RefreshRateHelper.populateList(mContext, list, rates, currentMin)
        list.onPreferenceChangeListener = this
    }

    override fun onPreferenceChange(preference: Preference, newValue: Any): Boolean {
        val rates = RefreshRateHelper.supportedRates(mContext).takeIf { it.size > 1 } ?: return false
        val targetInt = (newValue as? String)?.toIntOrNull() ?: return false
        val selectedMin = rates.firstOrNull { it.roundToInt() == targetInt } ?: return false
        val resolver = mContext.contentResolver
        if (!Settings.System.putFloat(resolver, Settings.System.MIN_REFRESH_RATE, selectedMin)) {
            return false
        }
        val currentPeak = RefreshRateHelper.readPeakRate(mContext, rates)
        if (currentPeak.roundToInt() < selectedMin.roundToInt()) {
            Settings.System.putFloat(resolver, Settings.System.PEAK_REFRESH_RATE, selectedMin)
            (screenRef?.findPreference<ListPreference>(RefreshRateHelper.KEY_MAX_REFRESH_RATE))
                ?.let { RefreshRateHelper.populateList(mContext, it, rates, selectedMin) }
        }
        (preference as? ListPreference)?.let {
            RefreshRateHelper.populateList(mContext, it, rates, selectedMin)
        }
        return true
    }
}
