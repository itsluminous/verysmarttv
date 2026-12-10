package com.itsluminous.verysmarttv.bluetooth;

import android.bluetooth.BluetoothClass;
import android.view.InputDevice;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The connected Bluetooth devices the popup lists (ADR-053): the state first (no hardware, off, denied, on), then the
 * union of the GATT list, the profile proxies and the input devices named like a bonded device, merged by address,
 * each with a type and a battery level where one is reported. Pure; {@link BtSource} is the platform.
 */
public final class BluetoothConnections {
    private BluetoothConnections() {
    }

    public enum State { NO_HARDWARE, OFF, DENIED, ON }

    /** The device's type, which picks its icon. */
    public enum Kind { REMOTE, AUDIO, KEYBOARD, GAMEPAD, PHONE, OTHER }

    /** Bluetooth assigned numbers, peripheral minor class (bits 2 to 5): joystick, gamepad, remote control. */
    static final int PERIPHERAL_MINOR_MASK = 0x3C, PERIPHERAL_JOYSTICK = 0x04, PERIPHERAL_GAMEPAD = 0x08,
            PERIPHERAL_REMOTE = 0x0C;
    /** The major class bits of BluetoothClass.getDeviceClass(). */
    static final int MAJOR_MASK = 0x1F00;
    /** Peripheral, keyboard bit (bit 6). */
    static final int PERIPHERAL_KEYBOARD_BIT = 0x40;

    public static final class Device {
        @NonNull public final String address;
        /** Empty when the device has no name: the row says Unnamed device. */
        @NonNull public final String name;
        @NonNull public final Kind kind;
        /** Percent, or -1 when no public API reports one. */
        public final int battery;

        Device(@NonNull String address, @NonNull String name, @NonNull Kind kind, int battery) {
            this.address = address;
            this.name = name;
            this.kind = kind;
            this.battery = battery;
        }

        @Override
        @NonNull
        public String toString() {
            return name + "(" + kind + (battery >= 0 ? " " + battery + "%" : "") + ")";
        }
    }

    public static final class Result {
        @NonNull public final State state;
        /** Sorted by name, unnamed devices last; empty unless {@link #state} is ON. */
        @NonNull public final List<Device> devices;

        Result(@NonNull State state, @NonNull List<Device> devices) {
            this.state = state;
            this.devices = devices;
        }
    }

    /** The state, and while on and permitted the connected devices. */
    @NonNull
    public static Result read(@NonNull BtSource source) {
        if (!source.hasHardware()) return new Result(State.NO_HARDWARE, Collections.emptyList());
        if (!source.enabled()) return new Result(State.OFF, Collections.emptyList());
        if (!source.permitted()) return new Result(State.DENIED, Collections.emptyList());
        Map<String, Device> byAddress = new LinkedHashMap<>();
        for (BtSource.Link l : source.connected()) {
            if (!byAddress.containsKey(l.address)) byAddress.put(l.address, new Device(l.address, l.name, kindOf(l.deviceClass), -1));
        }
        List<BtSource.Link> bonded = source.bonded();
        for (BtSource.Input in : source.inputs()) {
            BtSource.Link match = null;
            for (BtSource.Link b : bonded) {
                if (b.named(in.name)) {
                    match = b;
                    break;
                }
            }
            if (match == null) continue;   // a USB or built-in input, or a name that matches no paired device
            Device known = byAddress.get(match.address);
            Kind kind = known != null ? known.kind : kindOf(match.deviceClass);
            if (kind == Kind.OTHER) kind = kindOfInput(in.sources, in.alphabetic);
            int battery = known != null && known.battery >= 0 ? known.battery : in.battery;
            byAddress.put(match.address, new Device(match.address, match.name, kind, battery));
        }
        List<Device> out = new ArrayList<>(byAddress.values());
        // By name, an unnamed device last.
        Collections.sort(out, (a, b) -> a.name.isEmpty() != b.name.isEmpty() ? (a.name.isEmpty() ? 1 : -1)
                : a.name.toLowerCase(Locale.ROOT).compareTo(b.name.toLowerCase(Locale.ROOT)));
        return new Result(State.ON, Collections.unmodifiableList(out));
    }

    /** The type from BluetoothClass's device class; OTHER when it says nothing (most LE devices). */
    @NonNull
    static Kind kindOf(int deviceClass) {
        switch (deviceClass & MAJOR_MASK) {
            case BluetoothClass.Device.Major.AUDIO_VIDEO:
                return Kind.AUDIO;
            case BluetoothClass.Device.Major.PHONE:
                return Kind.PHONE;
            case BluetoothClass.Device.Major.PERIPHERAL:
                int minor = deviceClass & PERIPHERAL_MINOR_MASK;
                if (minor == PERIPHERAL_GAMEPAD || minor == PERIPHERAL_JOYSTICK) return Kind.GAMEPAD;
                if (minor == PERIPHERAL_REMOTE) return Kind.REMOTE;
                if ((deviceClass & PERIPHERAL_KEYBOARD_BIT) != 0) return Kind.KEYBOARD;
                return Kind.OTHER;
            default:
                return Kind.OTHER;
        }
    }

    /** The type from an input device's sources: a gamepad, an alphabetic keyboard, or a d-pad (a remote). */
    @NonNull
    static Kind kindOfInput(int sources, boolean alphabetic) {
        if ((sources & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (sources & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) return Kind.GAMEPAD;
        if (alphabetic) return Kind.KEYBOARD;
        if ((sources & InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD) return Kind.REMOTE;
        return Kind.OTHER;
    }
}
