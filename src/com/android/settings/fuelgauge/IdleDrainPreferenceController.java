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
 * Shortcut in Settings -> Battery that opens ZeroOne Idle Drain & Deep Sleep Monitor directly
 * inside ZeroOne Hub, displaying the latest idle session's drain/hr and deep sleep ratio.
 */
public class IdleDrainPreferenceController extends BasePreferenceController {

    private static final String FILE_NAME = "zeroone_idle_drain.json";

    public IdleDrainPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public CharSequence getSummary() {
        try {
            File file = new File(Environment.getDataSystemDirectory(), FILE_NAME);
            if (file.exists()) {
                byte[] bytes = new AtomicFile(file).readFully();
                JSONObject root = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
                JSONArray arr = root.optJSONArray("sessions");
                if (arr != null && arr.length() > 0) {
                    JSONObject s = arr.optJSONObject(0);
                    if (s != null) {
                        double drain = s.optDouble("drainPerHourPct", 0.0);
                        int sleepPct = (int) Math.round(s.optDouble("deepSleepPct", 0.0));
                        return mContext.getString(
                                R.string.zeroone_idle_drain_summary_last,
                                String.format(Locale.US, "%.2f%%/h", drain),
                                sleepPct);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return mContext.getString(R.string.zeroone_idle_drain_summary);
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (TextUtils.equals(preference.getKey(), getPreferenceKey())) {
            mContext.startActivity(ZeroOneHubLink.intent("idle_drain"));
            return true;
        }
        return super.handlePreferenceTreeClick(preference);
    }
}
