/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.settings.display;
package com.android.settings.display;

import android.content.Context;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settings.core.PreferenceControllerMixin;
import com.android.settings.homepage.ComposeHomepageController;
import com.android.settingslib.core.AbstractPreferenceController;

/**
 * Opt-in switch for the customizable (Lunaris-style) settings homepage. Off by default, so the
 * default homepage is unchanged unless the user turns this on.
 */
public class LunarisHomepagePreferenceController extends AbstractPreferenceController implements
        PreferenceControllerMixin, Preference.OnPreferenceChangeListener {

    public static final String KEY_LUNARIS_HOMEPAGE = "lunaris_homepage_toggle";
    private static final String SETTING_LUNARIS_HOMEPAGE = "lunaris_homepage_enabled";

    public LunarisHomepagePreferenceController(Context context) {
        super(context);
    }

    @Override
    public String getPreferenceKey() {
        return KEY_LUNARIS_HOMEPAGE;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public void updateState(Preference preference) {
        ((SwitchPreferenceCompat) preference).setChecked(
                ComposeHomepageController.isComposeHomepageEnabled(mContext));
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        final boolean enabled = (Boolean) newValue;
        Settings.System.putInt(mContext.getContentResolver(), SETTING_LUNARIS_HOMEPAGE,
                enabled ? 1 : 0);
        return true;
    }
}
