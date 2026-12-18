/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.display;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.view.Display;

import androidx.annotation.NonNull;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Universal toggle for Dolby Vision HDR playback capability.
 *
 * Automatically shown on any device whose default display hardware reports
 * {@link Display.HdrCapabilities#HDR_TYPE_DOLBY_VISION} and hidden on devices without it.
 * Uses Android's native {@link DisplayManager#setUserDisabledHdrTypes(int[])} API so toggling
 * takes effect immediately without a reboot while preserving all other HDR formats.
 */
public class DolbyVisionPreferenceController extends TogglePreferenceController {

    private final DisplayManager mDisplayManager;

    public DolbyVisionPreferenceController(@NonNull Context context, @NonNull String key) {
        super(context, key);
        mDisplayManager = context.getSystemService(DisplayManager.class);
    }

    @Override
    public int getAvailabilityStatus() {
        return isDolbyVisionSupportedByHardware() ? AVAILABLE : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public boolean isChecked() {
        if (mDisplayManager == null) {
            return true;
        }
        if (mDisplayManager.areUserDisabledHdrTypesAllowed()) {
            return true;
        }
        for (int type : mDisplayManager.getUserDisabledHdrTypes()) {
            if (type == Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        if (mDisplayManager == null) {
            return false;
        }
        final Set<Integer> disabled = new LinkedHashSet<>();
        if (!mDisplayManager.areUserDisabledHdrTypesAllowed()) {
            for (int type : mDisplayManager.getUserDisabledHdrTypes()) {
                disabled.add(type);
            }
        }
        if (isChecked) {
            disabled.remove(Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION);
        } else {
            disabled.add(Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION);
        }

        final int[] updated = new int[disabled.size()];
        int i = 0;
        for (int type : disabled) {
            updated[i++] = type;
        }

        // Update the disabled list first so DisplayManagerService broadcasts the change
        // immediately both when disabling (list becomes non-empty) and when re-enabling
        // (list becomes empty while areUserDisabledHdrTypesAllowed is still false).
        mDisplayManager.setUserDisabledHdrTypes(updated);
        mDisplayManager.setAreUserDisabledHdrTypesAllowed(updated.length == 0);
        return true;
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_display;
    }

    private boolean isDolbyVisionSupportedByHardware() {
        if (mDisplayManager == null) {
            return false;
        }
        final Display display = mDisplayManager.getDisplay(Display.DEFAULT_DISPLAY);
        if (display == null) {
            return false;
        }
        final int[] reportedHdrTypes = display.getReportedHdrTypes();
        for (int type : reportedHdrTypes) {
            if (type == Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION) {
                return true;
            }
        }
        return false;
    }
}
