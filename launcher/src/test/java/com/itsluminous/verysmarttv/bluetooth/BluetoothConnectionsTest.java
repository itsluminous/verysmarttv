package com.itsluminous.verysmarttv.bluetooth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.bluetooth.BluetoothClass;
import android.view.InputDevice;

import com.itsluminous.verysmarttv.bluetooth.BluetoothConnections.Kind;
import com.itsluminous.verysmarttv.bluetooth.BluetoothConnections.State;

import org.junit.Test;

/**
 * The connected devices from fake sources (ADR-053): the states before any list, the union of the GATT list, the
 * profile proxies and the input devices named like a bonded device, merged by address, each with its type and battery.
 */
public class BluetoothConnectionsTest {
    private static final int HEADPHONES = BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES;
    private static final int KEYBOARD = BluetoothClass.Device.PERIPHERAL_KEYBOARD;
    /** Peripheral, gamepad (assigned numbers minor 0x08). */
    private static final int GAMEPAD = BluetoothClass.Device.Major.PERIPHERAL | 0x08;
    /** Peripheral, remote control (minor 0x0C). */
    private static final int REMOTE = BluetoothClass.Device.Major.PERIPHERAL | 0x0C;
    /** What most LE devices report. */
    private static final int UNCATEGORIZED = BluetoothClass.Device.Major.UNCATEGORIZED;

    private static String devices(FakeBtSource s) {
        return BluetoothConnections.read(s).devices.toString();
    }

    @Test
    public void noHardwareComesFirst() {
        FakeBtSource s = new FakeBtSource();
        s.hardware = false;
        s.on = false;
        s.allowed = false;
        assertEquals(State.NO_HARDWARE, BluetoothConnections.read(s).state);
    }

    @Test
    public void offBeforeDenied_soAnOffAdapterNeverAsksForTheGrant() {
        FakeBtSource s = new FakeBtSource();
        s.on = false;
        s.allowed = false;
        s.connected.add(new BtSource.Link("A", "Buds", HEADPHONES));
        BluetoothConnections.Result r = BluetoothConnections.read(s);
        assertEquals(State.OFF, r.state);
        assertTrue(r.devices.isEmpty());
    }

    @Test
    public void deniedListsNothing() {
        FakeBtSource s = new FakeBtSource();
        s.allowed = false;
        s.connected.add(new BtSource.Link("A", "Buds", HEADPHONES));
        BluetoothConnections.Result r = BluetoothConnections.read(s);
        assertEquals(State.DENIED, r.state);
        assertTrue(r.devices.isEmpty());
    }

    @Test
    public void onWithNothingConnected() {
        BluetoothConnections.Result r = BluetoothConnections.read(new FakeBtSource());
        assertEquals(State.ON, r.state);
        assertTrue(r.devices.isEmpty());
    }

    @Test
    public void theGattListAndTwoProfilesNamingOneDevice_listItOnce_sortedByName() {
        FakeBtSource s = new FakeBtSource();
        s.connected.add(new BtSource.Link("B", "Soundbar", HEADPHONES));     // A2DP
        s.connected.add(new BtSource.Link("A", "Keys", KEYBOARD));           // GATT
        s.connected.add(new BtSource.Link("B", "Soundbar", HEADPHONES));     // HEADSET, same address
        assertEquals("[Keys(KEYBOARD), Soundbar(AUDIO)]", devices(s));
    }

    @Test
    public void anInputDeviceNamedLikeABondedDeviceAddsIt_withTheInputsTypeAndBattery() {
        FakeBtSource s = new FakeBtSource();
        s.bonded.add(new BtSource.Link("R", "TV Remote", UNCATEGORIZED));
        s.bonded.add(new BtSource.Link("P", "Pad", UNCATEGORIZED));
        s.inputs.add(new BtSource.Input("TV Remote", InputDevice.SOURCE_DPAD | InputDevice.SOURCE_KEYBOARD, false, 64));
        s.inputs.add(new BtSource.Input(" Pad ", InputDevice.SOURCE_GAMEPAD | InputDevice.SOURCE_JOYSTICK, false, -1));
        s.inputs.add(new BtSource.Input("USB Keyboard", InputDevice.SOURCE_KEYBOARD, true, -1));   // no bonded match: not Bluetooth
        assertEquals("[Pad(GAMEPAD), TV Remote(REMOTE 64%)]", devices(s));
    }

    @Test
    public void anInputDeviceRefinesADeviceAlreadyListed_neverDuplicatesIt() {
        FakeBtSource s = new FakeBtSource();
        s.connected.add(new BtSource.Link("R", "Remote", UNCATEGORIZED));    // a BLE remote on the GATT list
        s.bonded.add(new BtSource.Link("R", "Remote", UNCATEGORIZED));
        s.inputs.add(new BtSource.Input("Remote", InputDevice.SOURCE_DPAD, false, 80));
        assertEquals("[Remote(REMOTE 80%)]", devices(s));
    }

    @Test
    public void aClassThatSaysSomethingWinsOverTheInputsSources() {
        FakeBtSource s = new FakeBtSource();
        s.bonded.add(new BtSource.Link("K", "K380", KEYBOARD));
        s.inputs.add(new BtSource.Input("K380", InputDevice.SOURCE_KEYBOARD | InputDevice.SOURCE_DPAD, false, -1));
        assertEquals("[K380(KEYBOARD)]", devices(s));
    }

    @Test
    public void aBondedDeviceWithNoNameMatchesNoInput() {
        FakeBtSource s = new FakeBtSource();
        s.bonded.add(new BtSource.Link("X", "", UNCATEGORIZED));
        s.inputs.add(new BtSource.Input("", InputDevice.SOURCE_DPAD, false, -1));
        assertEquals("[]", devices(s));
    }

    @Test
    public void typeFromTheDeviceClass() {
        assertEquals(Kind.AUDIO, BluetoothConnections.kindOf(HEADPHONES));
        assertEquals(Kind.AUDIO, BluetoothConnections.kindOf(BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER));
        assertEquals(Kind.PHONE, BluetoothConnections.kindOf(BluetoothClass.Device.PHONE_SMART));
        assertEquals(Kind.KEYBOARD, BluetoothConnections.kindOf(KEYBOARD));
        assertEquals(Kind.KEYBOARD, BluetoothConnections.kindOf(BluetoothClass.Device.PERIPHERAL_KEYBOARD_POINTING));
        assertEquals(Kind.GAMEPAD, BluetoothConnections.kindOf(GAMEPAD));
        assertEquals("joystick", Kind.GAMEPAD, BluetoothConnections.kindOf(BluetoothClass.Device.Major.PERIPHERAL | 0x04));
        assertEquals(Kind.REMOTE, BluetoothConnections.kindOf(REMOTE));
        assertEquals("a mouse", Kind.OTHER, BluetoothConnections.kindOf(BluetoothClass.Device.PERIPHERAL_POINTING));
        assertEquals(Kind.OTHER, BluetoothConnections.kindOf(UNCATEGORIZED));
        assertEquals(Kind.OTHER, BluetoothConnections.kindOf(BluetoothClass.Device.Major.COMPUTER));
        assertEquals("unknown", Kind.OTHER, BluetoothConnections.kindOf(0));
    }

    @Test
    public void typeFromAnInputDevicesSources() {
        assertEquals(Kind.GAMEPAD, BluetoothConnections.kindOfInput(InputDevice.SOURCE_GAMEPAD, false));
        assertEquals(Kind.GAMEPAD, BluetoothConnections.kindOfInput(InputDevice.SOURCE_JOYSTICK, false));
        assertEquals(Kind.KEYBOARD, BluetoothConnections.kindOfInput(InputDevice.SOURCE_KEYBOARD | InputDevice.SOURCE_DPAD, true));
        assertEquals(Kind.REMOTE, BluetoothConnections.kindOfInput(InputDevice.SOURCE_KEYBOARD | InputDevice.SOURCE_DPAD, false));
        assertEquals("a mouse", Kind.OTHER, BluetoothConnections.kindOfInput(InputDevice.SOURCE_MOUSE, false));
        assertEquals("keys alone, no d-pad", Kind.OTHER, BluetoothConnections.kindOfInput(InputDevice.SOURCE_KEYBOARD, false));
    }

    @Test
    public void aRenamedDeviceStillMatchesItsInputDeviceByItsOwnName_andShowsTheAlias() {
        FakeBtSource s = new FakeBtSource();
        s.bonded.add(new BtSource.Link("R", "Living room remote", "G10 Remote", UNCATEGORIZED));
        s.inputs.add(new BtSource.Input("G10 Remote", InputDevice.SOURCE_DPAD, false, -1));
        assertEquals("[Living room remote(REMOTE)]", devices(s));
    }
}
