package com.itsluminous.verysmarttv.bluetooth;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.util.Log;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.itsluminous.verysmarttv.R;
import com.itsluminous.verysmarttv.home.HomeHost;

import java.io.File;
import java.io.IOException;

/**
 * The Bluetooth pill after the network pill (ADR-053): its on/off icon, kept current on resume and by a receiver
 * registered only while Home is resumed, and OK, which asks for BLUETOOTH_CONNECT once ({@link BtPermission}) and
 * opens {@link BluetoothPopup}. Built only when the theme shows the pill and the TV has Bluetooth.
 */
public final class BluetoothPill {
    /** requestPermissions' code; HomeActivity hands the result back through TopBarController. */
    public static final int PERMISSION_REQUEST = 53;
    private static final String ASKED_MARKER = "bluetooth_connect_asked";

    // Not private: the receiver below reads them (lint's SyntheticAccessor).
    final HomeHost host;
    final TextView pill;
    final AndroidBtSource source;
    final BluetoothPopup popup;
    boolean resumed;
    private int icon;

    final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateIcon();
            popup.refresh();
        }
    };

    public BluetoothPill(@NonNull HomeHost host, @NonNull FrameLayout root, @NonNull TextView pill) {
        this.host = host;
        this.pill = pill;
        source = new AndroidBtSource(host.activity(), host.handler());
        popup = new BluetoothPopup(host, root, source);
    }

    /** The TV has Bluetooth: without it the pill is not shown. */
    public boolean available() {
        return source.hasHardware();
    }

    /** OK on the pill. */
    public void onClick() {
        if (source.enabled()) {
            boolean rationale = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    && host.activity().shouldShowRequestPermissionRationale(Manifest.permission.BLUETOOTH_CONNECT);
            File asked = askedMarker();
            BtPermission.Verdict verdict = BtPermission.decide(Build.VERSION.SDK_INT, source.permitted(), asked.exists(), rationale);
            if (verdict == BtPermission.Verdict.ASK && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    if (!asked.createNewFile()) Log.w("VerySmartTV.Bluetooth", "the ask marker was already there");
                } catch (IOException e) {
                    Log.w("VerySmartTV.Bluetooth", "cannot write the ask marker", e);
                }
                host.activity().requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, PERMISSION_REQUEST);
                return;   // the popup opens from onPermissionResult, granted or not
            }
        }
        popup.show(pill, () -> resumed);
    }

    /** The TV's permission dialog closed: the popup opens once Home is resumed again, with the devices or the reason. */
    public void onPermissionResult() {
        host.handler().post(() -> {
            if (resumed) popup.show(pill, () -> resumed);
        });
    }

    /** In noBackupFilesDir: a Backup &amp; restore does not carry it; a reinstall or Clear data forgets it with the grant. */
    @NonNull
    private File askedMarker() {
        return new File(host.activity().getNoBackupFilesDir(), ASKED_MARKER);
    }

    public void onResume() {
        resumed = true;
        IntentFilter filter = new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED);
        filter.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
        filter.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
        // Exported: the Bluetooth stack's process (uid bluetooth, not system) sends these, and a not-exported receiver
        // would not hear it. They are protected broadcasts, so no app can send them.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            host.activity().registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            host.activity().registerReceiver(receiver, filter);
        }
        updateIcon();
    }

    /**
     * Also reached without a matching onResume: HomeActivity.onResume returns early before topBar.onResume when it
     * recreates for a settings change or opens Live TV after boot, and the pause that follows lands here.
     */
    public void onPause() {
        if (resumed) host.activity().unregisterReceiver(receiver);
        resumed = false;
        popup.dismiss();
        source.close();
    }

    /** The Bluetooth mark, crossed out while the adapter is off; set only when it changes, and tagged with its name. */
    void updateIcon() {
        int want = source.enabled() ? R.drawable.ic_bluetooth : R.drawable.ic_bluetooth_off;
        if (want == icon) return;
        icon = want;
        pill.setCompoundDrawablesRelativeWithIntrinsicBounds(want, 0, 0, 0);
        pill.setTag(pill.getResources().getResourceEntryName(want));   // the mark's name, as ScoreLineView tags its icon
    }
}
