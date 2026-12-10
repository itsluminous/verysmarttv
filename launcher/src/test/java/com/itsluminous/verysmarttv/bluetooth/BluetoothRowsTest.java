package com.itsluminous.verysmarttv.bluetooth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.bluetooth.BluetoothClass;

import com.itsluminous.verysmarttv.R;
import com.itsluminous.verysmarttv.bluetooth.BluetoothConnections.Kind;

import org.junit.Test;

import java.util.List;

/** The popup's rows for each state (ADR-053): devices or one line saying why there are none, then the settings row. */
public class BluetoothRowsTest {
    private static List<BluetoothRows.Row> rows(FakeBtSource s) {
        return BluetoothRows.of(BluetoothConnections.read(s));
    }

    private static void endsWithTheSettingsRow(List<BluetoothRows.Row> rows) {
        BluetoothRows.Row last = rows.get(rows.size() - 1);
        assertEquals(BluetoothRows.Type.SETTINGS, last.type);
        assertEquals(R.string.bt_manage, last.text);
        assertEquals(R.drawable.ic_settings, last.icon);
    }

    @Test
    public void noDevices() {
        List<BluetoothRows.Row> r = rows(new FakeBtSource());
        assertEquals(2, r.size());
        assertEquals(BluetoothRows.Type.NOTE, r.get(0).type);
        assertEquals(R.string.bt_none, r.get(0).text);
        endsWithTheSettingsRow(r);
    }

    @Test
    public void off() {
        FakeBtSource s = new FakeBtSource();
        s.on = false;
        List<BluetoothRows.Row> r = rows(s);
        assertEquals(R.string.bt_off, r.get(0).text);
        assertEquals(R.drawable.ic_bluetooth_off, r.get(0).icon);
        endsWithTheSettingsRow(r);
    }

    @Test
    public void denied() {
        FakeBtSource s = new FakeBtSource();
        s.allowed = false;
        List<BluetoothRows.Row> r = rows(s);
        assertEquals(2, r.size());
        assertEquals(R.string.bt_denied, r.get(0).text);
        endsWithTheSettingsRow(r);
    }

    @Test
    public void twoDevicesThenSettings_anUnnamedOneSaysSoAndComesLast() {
        FakeBtSource s = new FakeBtSource();
        s.connected.add(new BtSource.Link("A", "Buds", BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES));
        s.connected.add(new BtSource.Link("B", "", 0));
        List<BluetoothRows.Row> r = rows(s);
        assertEquals(3, r.size());
        assertEquals(0, r.get(0).text);
        assertEquals("Buds", r.get(0).name);
        assertEquals(R.drawable.ic_bt_headphones, r.get(0).icon);
        assertEquals(-1, r.get(0).battery);
        assertEquals("an unnamed device says so, and sorts last", R.string.bt_unnamed, r.get(1).text);
        assertEquals(R.drawable.ic_bt_other, r.get(1).icon);
        endsWithTheSettingsRow(r);
    }

    @Test
    public void noHardwareHasNoPopup() {
        FakeBtSource s = new FakeBtSource();
        s.hardware = false;
        assertTrue(rows(s).isEmpty());
    }

    @Test
    public void anIconForEveryType() {
        assertEquals(R.drawable.ic_bt_remote, BluetoothRows.icon(Kind.REMOTE));
        assertEquals(R.drawable.ic_bt_headphones, BluetoothRows.icon(Kind.AUDIO));
        assertEquals(R.drawable.ic_bt_keyboard, BluetoothRows.icon(Kind.KEYBOARD));
        assertEquals(R.drawable.ic_bt_gamepad, BluetoothRows.icon(Kind.GAMEPAD));
        assertEquals(R.drawable.ic_bt_phone, BluetoothRows.icon(Kind.PHONE));
        assertEquals(R.drawable.ic_bt_other, BluetoothRows.icon(Kind.OTHER));
    }
}
