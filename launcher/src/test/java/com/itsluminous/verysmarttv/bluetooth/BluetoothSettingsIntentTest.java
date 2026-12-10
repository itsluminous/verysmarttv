package com.itsluminous.verysmarttv.bluetooth;

import static org.junit.Assert.assertEquals;

import com.itsluminous.verysmarttv.bluetooth.BluetoothSettingsIntent.Page;

import org.junit.Test;

/** Which page "Pair or manage devices" opens (ADR-053). */
public class BluetoothSettingsIntentTest {
    @Test
    public void theBluetoothPageWhereTheActionResolves() {
        assertEquals(Page.BLUETOOTH_SETTINGS, BluetoothSettingsIntent.choose("com.android.tv.settings.accessories.ConnectedDevicesActivity"));
        assertEquals(Page.BLUETOOTH_SETTINGS, BluetoothSettingsIntent.choose("com.android.settings.Settings$BluetoothSettingsActivity"));
    }

    @Test
    public void theTvsSettingsWhereNothingAnswers_asOnTheAndroidTv14Emulator() {
        assertEquals(Page.SETTINGS, BluetoothSettingsIntent.choose(null));
    }

    @Test
    public void fireOsCtsStubCountsAsNothing() {
        assertEquals(Page.SETTINGS, BluetoothSettingsIntent.choose("com.amazon.tv.settings.v2.CTSDummyActivity"));
    }
}
