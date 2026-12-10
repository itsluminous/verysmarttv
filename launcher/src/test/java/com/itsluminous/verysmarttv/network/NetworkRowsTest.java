package com.itsluminous.verysmarttv.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.itsluminous.verysmarttv.R;
import com.itsluminous.verysmarttv.network.NetworkRows.Link;
import com.itsluminous.verysmarttv.network.NetworkRows.Row;
import com.itsluminous.verysmarttv.network.NetworkRows.Snapshot;
import com.itsluminous.verysmarttv.topbar.StatusPopup.Kind;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The network popup's rows per state (ADR-054): Wi-Fi with and without its name, signal, band, no internet, Ethernet, none, off. */
public class NetworkRowsTest {
    private static List<Row> wifi(String ssid, int bars, int mhz, boolean validated) {
        return NetworkRows.from(new Snapshot(Link.WIFI, true, validated, ssid, bars, mhz));
    }

    private static void actionIs(List<Row> rows, int text) {
        Row last = rows.get(rows.size() - 1);
        assertEquals(Kind.ACTION, last.kind);
        assertEquals(text, last.title);
        assertEquals(2, rows.size());
    }

    @Test
    public void wifiWithItsName_signalAndBand() {
        List<Row> rows = wifi("\"Home 5G\"", 3, 5180, true);
        Row r = rows.get(0);
        assertEquals(Kind.ITEM, r.kind);
        assertEquals(0, r.title);
        assertEquals("Home 5G", r.name);
        assertEquals(R.drawable.ic_wifi_signal_3, r.icon);
        assertEquals(Arrays.asList(R.string.connected, R.string.net_band_5), r.detail);
        assertFalse(r.warn);
        actionIs(rows, R.string.net_other);
    }

    @Test
    public void wifiWithoutItsName_asWithLocationOff() {
        Row r = wifi("<unknown ssid>", 4, 2437, true).get(0);
        assertEquals(R.string.net_wifi_unnamed, r.title);
        assertEquals("", r.name);
        assertEquals(Arrays.asList(R.string.connected, R.string.net_band_24), r.detail);
    }

    @Test
    public void wifiWithoutInternet_saysSoAndWarns() {
        Row r = wifi("\"Cafe\"", 2, 5955, false).get(0);
        assertEquals(Arrays.asList(R.string.connected, R.string.net_band_6, R.string.net_no_internet), r.detail);
        assertTrue(r.warn);
    }

    @Test
    public void unknownBandAndSignal_leaveThemOut() {
        Row r = wifi(null, -1, 0, true).get(0);
        assertEquals(Collections.singletonList(R.string.connected), r.detail);
        assertEquals(R.drawable.ic_wifi, r.icon);
    }

    @Test
    public void signalIconsPerBar() {
        int[] want = {R.drawable.ic_wifi_signal_0, R.drawable.ic_wifi_signal_1, R.drawable.ic_wifi_signal_2,
                R.drawable.ic_wifi_signal_3, R.drawable.ic_wifi_signal_4};
        for (int b = 0; b <= 4; b++) assertEquals(want[b], wifi("\"N\"", b, 2412, true).get(0).icon);
    }

    @Test
    public void ethernet_andItsActionRowNamesThePage() {
        List<Row> rows = NetworkRows.from(new Snapshot(Link.ETHERNET, false, true, null, -1, 0));
        assertEquals(R.string.ethernet, rows.get(0).title);
        assertEquals(R.drawable.ic_ethernet, rows.get(0).icon);
        assertEquals(Collections.singletonList(R.string.connected), rows.get(0).detail);
        actionIs(rows, R.string.net_settings);
        assertEquals(Arrays.asList(R.string.connected, R.string.net_no_internet),
                NetworkRows.from(new Snapshot(Link.ETHERNET, true, false, null, -1, 0)).get(0).detail);
    }

    @Test
    public void none_andWifiOff_areNotes() {
        List<Row> none = NetworkRows.from(new Snapshot(Link.NONE, true, false, null, -1, 0));
        assertEquals(Kind.NOTE, none.get(0).kind);
        assertEquals(R.string.net_not_connected, none.get(0).title);
        actionIs(none, R.string.net_choose);
        List<Row> off = NetworkRows.from(new Snapshot(Link.NONE, false, false, null, -1, 0));
        assertEquals(R.string.net_wifi_off, off.get(0).title);
        actionIs(off, R.string.net_turn_on);
    }

    @Test
    public void ssid_hiddenNames() {
        assertEquals("Home", NetworkRows.ssid("\"Home\""));
        assertNull(NetworkRows.ssid("<unknown ssid>"));
        assertNull(NetworkRows.ssid("0x"));
        assertNull(NetworkRows.ssid("\"\""));
        assertNull(NetworkRows.ssid(null));
    }

    @Test
    public void bands() {
        assertEquals(R.string.net_band_24, NetworkRows.band(2412));
        assertEquals(R.string.net_band_5, NetworkRows.band(5745));
        assertEquals(R.string.net_band_6, NetworkRows.band(6115));
        assertEquals(0, NetworkRows.band(0));
        assertEquals("60 GHz and other bands are left out", 0, NetworkRows.band(60480));
    }

    @Test
    public void barsFromThePlatformsScale() {
        assertEquals(4, NetworkRows.bars(4, 4));
        assertEquals(0, NetworkRows.bars(0, 4));
        assertEquals(2, NetworkRows.bars(2, 4));
        assertEquals("a 0-to-3 scale", 3, NetworkRows.bars(2, 3));
        assertEquals(4, NetworkRows.bars(3, 3));
        assertEquals(-1, NetworkRows.bars(2, 0));
    }
}
