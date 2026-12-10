package com.itsluminous.verysmarttv.settings;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** Which page a status popup's row opens (ADR-053 for Bluetooth, ADR-054 for the network pill). */
public class SettingsIntentChooserTest {
    @Test
    public void bluetooth_thePageWhereTheActionResolves() {
        assertEquals(0, SettingsIntentChooser.choose(Collections.singletonList("com.android.tv.settings.accessories.ConnectedDevicesActivity")));
        assertEquals(0, SettingsIntentChooser.choose(Collections.singletonList("com.android.settings.Settings$BluetoothSettingsActivity")));
    }

    @Test
    public void bluetooth_theTvsSettingsWhereNothingAnswers_asOnTheAndroidTv14Emulator() {
        assertEquals(-1, SettingsIntentChooser.choose(Collections.singletonList(null)));
    }

    @Test
    public void fireOsCtsStubCountsAsNothing() {
        assertEquals(-1, SettingsIntentChooser.choose(Collections.singletonList("com.amazon.tv.settings.v2.CTSDummyActivity")));
        assertEquals("the next action then", 1, SettingsIntentChooser.choose(Arrays.asList("com.amazon.tv.settings.v2.CTSDummyActivity",
                "com.amazon.tv.settings.v2.WirelessActivity")));
    }

    @Test
    public void network_wifiSettingsFirst_thenWireless_thenTheTvsSettings() {
        assertEquals(0, SettingsIntentChooser.choose(Arrays.asList("com.android.tv.settings.connectivity.NetworkActivity",
                "com.android.tv.settings.connectivity.NetworkActivity")));
        assertEquals(1, SettingsIntentChooser.choose(Arrays.asList(null, "com.android.settings.Settings$WirelessSettingsActivity")));
        assertEquals(-1, SettingsIntentChooser.choose(Arrays.asList(null, null)));
    }
}
