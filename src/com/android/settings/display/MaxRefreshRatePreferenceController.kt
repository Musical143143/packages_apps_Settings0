/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */
package com.android.settings.display

import android.content.Context
import android.provider.Settings
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.core.BasePreferenceController
import kotlin.math.roundToInt

class MaxRefreshRatePreferenceController(context: Context, key: String) :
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
        val currentPeak = RefreshRateHelper.readPeakRate(mContext, rates)
        RefreshRateHelper.populateList(mContext, list, rates, currentPeak)
        list.onPreferenceChangeListener = this
    }

    override fun onPreferenceChange(preference: Preference, newValue: Any): Boolean {
        val rates = RefreshRateHelper.supportedRates(mContext).takeIf { it.size > 1 } ?: return false
        val targetInt = (newValue as? String)?.toIntOrNull() ?: return false
        val selectedMax = rates.firstOrNull { it.roundToInt() == targetInt } ?: return false
        val resolver = mContext.contentResolver
        if (!Settings.System.putFloat(resolver, Settings.System.PEAK_REFRESH_RATE, selectedMax)) {
            return false
        }
        val currentMin = RefreshRateHelper.readMinRate(mContext, rates)
        if (currentMin.roundToInt() > selectedMax.roundToInt()) {
            Settings.System.putFloat(resolver, Settings.System.MIN_REFRESH_RATE, selectedMax)
            (screenRef?.findPreference<ListPreference>(RefreshRateHelper.KEY_MIN_REFRESH_RATE))
                ?.let { RefreshRateHelper.populateList(mContext, it, rates, selectedMax) }
        }
        (preference as? ListPreference)?.let {
            RefreshRateHelper.populateList(mContext, it, rates, selectedMax)
        }
        return true
    }
}
