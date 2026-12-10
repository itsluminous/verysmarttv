package com.itsluminous.verysmarttv.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.itsluminous.verysmarttv.R;
import com.itsluminous.verysmarttv.topbar.StatusPopup.Kind;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The network popup's rows for a {@link Snapshot} (ADR-054): the connected network (Wi-Fi with its name, signal and
 * band, or Ethernet), or a note (not connected, Wi-Fi off), then the row that opens the TV's network page: "See other
 * networks", "Choose a network" or "Turn on Wi-Fi", or "Network settings" on Ethernet. Never an IP or MAC address. Pure; texts are string resources, the
 * network's own name aside.
 */
public final class NetworkRows {
    private NetworkRows() {
    }

    public enum Link { NONE, WIFI, ETHERNET }

    /** What the TV says about its network, read by {@link NetworkState}. */
    public static final class Snapshot {
        @NonNull public final Link link;
        public final boolean wifiOn;
        /** Android reached the internet through the link (NET_CAPABILITY_VALIDATED). */
        public final boolean validated;
        /** WifiInfo.getSSID() as given: quoted, or "<unknown ssid>" when the launcher may not see it. */
        @Nullable public final String ssid;
        /** Signal bars, 0 to 4; -1 when unknown. */
        public final int bars;
        /** The Wi-Fi frequency in MHz; 0 when unknown. */
        public final int frequency;

        public Snapshot(@NonNull Link link, boolean wifiOn, boolean validated, @Nullable String ssid, int bars, int frequency) {
            this.link = link;
            this.wifiOn = wifiOn;
            this.validated = validated;
            this.ssid = ssid;
            this.bars = bars;
            this.frequency = frequency;
        }
    }

    public static final class Row {
        @NonNull public final Kind kind;
        public final int icon;
        /** The title's string resource, or 0 for the network's own {@link #name}. */
        public final int title;
        @NonNull public final String name;
        /** The status parts' string resources, joined with " · "; empty for a note and the action row. */
        @NonNull public final List<Integer> detail;
        /** Connected without internet: the row's dot is orange. */
        public final boolean warn;

        Row(@NonNull Kind kind, int icon, int title, @NonNull String name, @NonNull List<Integer> detail, boolean warn) {
            this.kind = kind;
            this.icon = icon;
            this.title = title;
            this.name = name;
            this.detail = detail;
            this.warn = warn;
        }
    }

    @NonNull
    public static List<Row> from(@NonNull Snapshot s) {
        List<Row> rows = new ArrayList<>(2);
        List<Integer> detail = new ArrayList<>(3);
        detail.add(R.string.connected);
        switch (s.link) {
            case WIFI: {
                int band = band(s.frequency);
                if (band != 0) detail.add(band);
                if (!s.validated) detail.add(R.string.net_no_internet);
                String name = ssid(s.ssid);
                int icon = s.bars < 0 ? R.drawable.ic_wifi : signalIcon(s.bars);
                rows.add(new Row(Kind.ITEM, icon, name == null ? R.string.net_wifi_unnamed : 0, name == null ? "" : name,
                        Collections.unmodifiableList(detail), !s.validated));
                break;
            }
            case ETHERNET:
                if (!s.validated) detail.add(R.string.net_no_internet);
                rows.add(new Row(Kind.ITEM, R.drawable.ic_ethernet, R.string.ethernet, "", Collections.unmodifiableList(detail),
                        !s.validated));
                break;
            default:
                rows.add(new Row(Kind.NOTE, R.drawable.ic_wifi_signal_0, s.wifiOn ? R.string.net_not_connected : R.string.net_wifi_off,
                        "", Collections.emptyList(), false));
                break;
        }
        rows.add(new Row(Kind.ACTION, R.drawable.ic_settings, action(s), "", Collections.emptyList(), false));
        return Collections.unmodifiableList(rows);
    }

    /**
     * The last row says what the user goes to the page for: another network while on Wi-Fi, a network while none is
     * joined, the Wi-Fi switch while it is off; on Ethernet there is no other network to pick, so it names the page.
     */
    private static int action(@NonNull Snapshot s) {
        switch (s.link) {
            case ETHERNET: return R.string.net_settings;
            case WIFI: return R.string.net_other;
            default: return s.wifiOn ? R.string.net_choose : R.string.net_turn_on;
        }
    }

    /**
     * The network's name from WifiInfo.getSSID(), or null when Android hides it: without location access it is
     * "&lt;unknown ssid&gt;", and some firmware gives "0x" or an empty string.
     */
    @Nullable
    public static String ssid(@Nullable String raw) {
        if (raw == null) return null;
        String s = raw.replace("\"", "").trim();
        return s.isEmpty() || s.contains("unknown") || s.equals("0x") ? null : s;
    }

    /** The band's string resource for a frequency in MHz, or 0 when it is unknown or none of the three. */
    public static int band(int mhz) {
        if (mhz >= 2400 && mhz < 2500) return R.string.net_band_24;
        if (mhz >= 4900 && mhz < 5900) return R.string.net_band_5;
        if (mhz >= 5925 && mhz <= 7125) return R.string.net_band_6;
        return 0;
    }

    /** The platform's signal level, 0 to {@code max}, as 0 to 4 bars; -1 when there is no scale. */
    public static int bars(int level, int max) {
        if (max <= 0) return -1;
        return Math.max(0, Math.min(4, Math.round(level * 4f / max)));
    }

    /** The Wi-Fi row's icon for 0 to 4 bars. */
    public static int signalIcon(int bars) {
        switch (bars) {
            case 0: return R.drawable.ic_wifi_signal_0;
            case 1: return R.drawable.ic_wifi_signal_1;
            case 2: return R.drawable.ic_wifi_signal_2;
            case 3: return R.drawable.ic_wifi_signal_3;
            default: return R.drawable.ic_wifi_signal_4;
        }
    }
}
