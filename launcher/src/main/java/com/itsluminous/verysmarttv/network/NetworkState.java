package com.itsluminous.verysmarttv.network;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Reads the network the popup shows (ADR-054), from public APIs: the active network's capabilities (or, while a VPN
 * is the active one, the first other network with internet), and for Wi-Fi its WifiInfo (the network's TransportInfo
 * on API 31+, else WifiManager.getConnectionInfo()) for the signal, the frequency and the name. The name is used only
 * where Android gives it, which on Android 10+ takes location access and location turned on; nothing asks for it.
 */
final class NetworkState {
    private NetworkState() {
    }

    @NonNull
    @SuppressWarnings("deprecation")   // getAllNetworks, getConnectionInfo and calculateSignalLevel(int, int) are the public way below API 31
    static NetworkRows.Snapshot read(@NonNull Context context) {
        ConnectivityManager cm = context.getSystemService(ConnectivityManager.class);
        WifiManager wm = context.getApplicationContext().getSystemService(WifiManager.class);
        boolean wifiOn = wm != null && wm.isWifiEnabled();
        try {
            NetworkCapabilities caps = cm == null ? null : link(cm);
            if (caps == null) return new NetworkRows.Snapshot(NetworkRows.Link.NONE, wifiOn, false, null, -1, 0);
            boolean validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                return new NetworkRows.Snapshot(NetworkRows.Link.ETHERNET, wifiOn, validated, null, -1, 0);
            }
            if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                return new NetworkRows.Snapshot(NetworkRows.Link.NONE, wifiOn, false, null, -1, 0);
            }
            WifiInfo info = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && caps.getTransportInfo() instanceof WifiInfo) {
                info = (WifiInfo) caps.getTransportInfo();
            }
            // The capabilities' copy has the name redacted; the connection info keeps it where location access allows.
            WifiInfo legacy = null;
            if ((info == null || NetworkRows.ssid(info.getSSID()) == null) && wm != null) legacy = wm.getConnectionInfo();
            if (info == null) info = legacy;
            String ssid = info == null ? null : info.getSSID();
            if (NetworkRows.ssid(ssid) == null && legacy != null) ssid = legacy.getSSID();
            int bars = -1, frequency = 0;
            if (info != null && wm != null) {
                frequency = info.getFrequency();
                bars = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                        ? NetworkRows.bars(wm.calculateSignalLevel(info.getRssi()), wm.getMaxSignalLevel())
                        : NetworkRows.bars(WifiManager.calculateSignalLevel(info.getRssi(), 5), 4);
            }
            return new NetworkRows.Snapshot(NetworkRows.Link.WIFI, wifiOn, validated, ssid, bars, frequency);
        } catch (RuntimeException e) {
            Log.w("VerySmartTV.Network", "cannot read the network", e);
            return new NetworkRows.Snapshot(NetworkRows.Link.NONE, wifiOn, false, null, -1, 0);
        }
    }

    /** The active network's capabilities, or with a VPN up the first other network that has internet. */
    @Nullable
    @SuppressWarnings("deprecation")
    private static NetworkCapabilities link(@NonNull ConnectivityManager cm) {
        Network active = cm.getActiveNetwork();
        NetworkCapabilities caps = active == null ? null : cm.getNetworkCapabilities(active);
        if (caps != null && !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return caps;
        for (Network net : cm.getAllNetworks()) {
            NetworkCapabilities c = cm.getNetworkCapabilities(net);
            if (c != null && !c.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
                    && c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return c;
        }
        return null;
    }
}
