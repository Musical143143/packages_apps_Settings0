/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.fuelgauge;

import android.content.Context;
import android.os.Environment;
import android.text.TextUtils;
import android.util.AtomicFile;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

import org.json.JSONArray;
import org.json.JSONObject;
import org.zeroone.settings.ZeroOneHubLink;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Shortcut in Settings -> Battery that opens ZeroOne Charging History directly inside ZeroOne Hub,
 * showing the latest session's peak power, peak temperature, and duration as a live summary.
 */
public class ChargingHistoryPreferenceController extends BasePreferenceController {

    private static final String HISTORY_FILE = "zeroone_charging_history.json";

    public ChargingHistoryPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public CharSequence getSummary() {
        try {
            File file = new File(Environment.getDataSystemDirectory(), HISTORY_FILE);
            if (file.exists()) {
                byte[] bytes = new AtomicFile(file).readFully();
                JSONObject root = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
                JSONObject target = root.optJSONObject("active");
                boolean isLive = target != null;
                if (target == null) {
                    JSONArray arr = root.optJSONArray("sessions");
                    if (arr != null && arr.length() > 0) {
                        target = arr.optJSONObject(0);
                    }
                }
                if (target != null) {
                    double maxW = target.optDouble("maxWatts", 0.0);
                    double maxC = target.optDouble("maxTempC", 0.0);
                    int durSec = target.optInt("durationSec", 0);
                    if (maxW > 0.0 || maxC > 0.0) {
                        String power = maxW >= 10.0
                                ? Math.round(maxW) + "W"
                                : String.format(Locale.US, "%.1fW", maxW);
                        String temp = maxC > 0.0
                                ? String.format(Locale.US, "%.1f°C", maxC)
                                : "—";
                        int mins = Math.max(1, durSec / 60);
                        return mContext.getString(
                                isLive ? R.string.zeroone_charging_history_summary_live
                                       : R.string.zeroone_charging_history_summary_last,
                                power, temp, mins);
                    }
                }
            }
        } catch (Exception ignored) {
            // Fall through to default static summary
        }
        return mContext.getString(R.string.zeroone_charging_history_summary);
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (TextUtils.equals(preference.getKey(), getPreferenceKey())) {
            mContext.startActivity(ZeroOneHubLink.intent("charging_history"));
            return true;
        }
        return super.handlePreferenceTreeClick(preference);
    }
}
