/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.display;

import android.content.Context;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

import org.json.JSONObject;
import org.zeroone.settings.ZeroOneHubLink;

/**
 * Shortcut in Settings -> Display -> Lock screen that opens ZeroOne Lock Studio
 * (Clock Maker & 3D Depth Studio) directly inside ZeroOne Hub.
 */
public class LockStudioPreferenceController extends BasePreferenceController {

    private static final String SECURE_CONFIG = "zeroone_lock_studio_config";

    public LockStudioPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public CharSequence getSummary() {
        try {
            String raw = Settings.Secure.getString(mContext.getContentResolver(), SECURE_CONFIG);
            if (!TextUtils.isEmpty(raw)) {
                JSONObject j = new JSONObject(raw);
                if (j.optBoolean("enabled", false)) {
                    String preset = j.optString("presetName", "Custom");
                    boolean depth = j.optBoolean("depthEnabled", false);
                    return depth ? preset + " · 3D Depth" : preset;
                }
            }
        } catch (Exception ignored) {
            // Fall through to default summary
        }
        return mContext.getString(R.string.zeroone_lock_studio_summary);
    }

    @Override
    public boolean handlePreferenceTreeClick(Preference preference) {
        if (TextUtils.equals(preference.getKey(), getPreferenceKey())) {
            mContext.startActivity(ZeroOneHubLink.intent("lock_studio"));
            return true;
        }
        return super.handlePreferenceTreeClick(preference);
    }
}
