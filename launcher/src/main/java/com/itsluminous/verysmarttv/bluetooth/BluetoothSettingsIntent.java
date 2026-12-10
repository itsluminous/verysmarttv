package com.itsluminous.verysmarttv.bluetooth;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.itsluminous.verysmarttv.settings.SystemSettings;

/**
 * Which page "Pair or manage devices" opens (ADR-053): the TV's Bluetooth settings where the standard action resolves
 * to a real activity, else the TV's Settings ({@link SystemSettings#intent}, with its vendor and AOSP fallbacks), whose
 * Remotes &amp; accessories row is one press away. {@link #choose} is the pure rule.
 */
public final class BluetoothSettingsIntent {
    private BluetoothSettingsIntent() {
    }

    public enum Page { BLUETOOTH_SETTINGS, SETTINGS }

    /**
     * {@code handler}: the activity class ACTION_BLUETOOTH_SETTINGS resolves to, or null when nothing answers it (the
     * Android TV 14 emulator). Fire OS answers the standard actions with a CTS stub that opens nothing, which counts
     * as nothing, as in SystemSettings.
     */
    @NonNull
    public static Page choose(@Nullable String handler) {
        return handler != null && !handler.contains("CTSDummy") ? Page.BLUETOOTH_SETTINGS : Page.SETTINGS;
    }

    /** The intent for {@link #choose}'s page on this TV. */
    @NonNull
    public static Intent intent(@NonNull Context context) {
        Intent bluetooth = new Intent(Settings.ACTION_BLUETOOTH_SETTINGS);
        ResolveInfo ri = context.getPackageManager().resolveActivity(bluetooth, PackageManager.MATCH_DEFAULT_ONLY);
        String handler = ri == null || ri.activityInfo == null ? null : ri.activityInfo.name;
        return choose(handler) == Page.BLUETOOTH_SETTINGS ? bluetooth : SystemSettings.intent(context, Settings.ACTION_SETTINGS);
    }
}
