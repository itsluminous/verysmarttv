package com.itsluminous.verysmarttv.settings;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Which settings page a status popup's row opens (ADR-053, ADR-054): the first of its standard actions that resolves
 * to a real activity, else the TV's Settings ({@link SystemSettings#intent}, with its vendor and AOSP fallbacks).
 * Bluetooth asks for ACTION_BLUETOOTH_SETTINGS; the network pill for ACTION_WIFI_SETTINGS, then
 * ACTION_WIRELESS_SETTINGS. {@link #choose} is the pure rule.
 */
public final class SettingsIntentChooser {
    private SettingsIntentChooser() {
    }

    /**
     * {@code handlers}: for each action in order, the activity class it resolves to, or null when nothing answers it
     * (ACTION_BLUETOOTH_SETTINGS on the Android TV 14 emulator). Fire OS answers the standard actions with a CTS stub
     * that opens nothing, which counts as nothing, as in SystemSettings. Returns the first usable index, or -1 for the
     * TV's Settings.
     */
    public static int choose(@NonNull List<String> handlers) {
        for (int i = 0; i < handlers.size(); i++) {
            String h = handlers.get(i);
            if (h != null && !h.contains("CTSDummy")) return i;
        }
        return -1;
    }

    /** The intent for {@link #choose}'s page on this TV. */
    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull String... actions) {
        List<String> handlers = new ArrayList<>(actions.length);
        for (String action : actions) handlers.add(handler(context, action));
        int at = choose(handlers);
        return at >= 0 ? new Intent(actions[at]) : SystemSettings.intent(context, Settings.ACTION_SETTINGS);
    }

    @Nullable
    private static String handler(@NonNull Context context, @NonNull String action) {
        ResolveInfo ri = context.getPackageManager().resolveActivity(new Intent(action), PackageManager.MATCH_DEFAULT_ONLY);
        return ri == null || ri.activityInfo == null ? null : ri.activityInfo.name;
    }
}
