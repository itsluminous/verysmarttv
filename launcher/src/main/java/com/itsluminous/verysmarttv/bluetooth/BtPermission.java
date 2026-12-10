package com.itsluminous.verysmarttv.bluetooth;

import android.os.Build;

import androidx.annotation.NonNull;

/**
 * Whether the popup reads the devices, asks for BLUETOOTH_CONNECT, or explains that it may not (ADR-053). Below API
 * 31 BLUETOOTH is granted at install, so it reads. From 31 it asks once: never again after the ask's marker is
 * written, nor when the system already saw a denial (shouldShowRequestPermissionRationale).
 */
public final class BtPermission {
    private BtPermission() {
    }

    public enum Verdict { READ, ASK, DENIED }

    @NonNull
    public static Verdict decide(int sdk, boolean granted, boolean askedBefore, boolean rationale) {
        if (sdk < Build.VERSION_CODES.S || granted) return Verdict.READ;
        if (askedBefore || rationale) return Verdict.DENIED;
        return Verdict.ASK;
    }
}
