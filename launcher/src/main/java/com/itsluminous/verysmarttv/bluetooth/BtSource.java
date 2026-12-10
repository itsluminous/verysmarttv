package com.itsluminous.verysmarttv.bluetooth;

import androidx.annotation.NonNull;

import java.util.List;

/**
 * What the Bluetooth popup reads (ADR-053), behind an interface so {@link BluetoothConnections} is a JVM test:
 * {@link AndroidBtSource} reads the platform, tests give a fake. Every list may hold the same device twice.
 */
public interface BtSource {
    /** The TV has Bluetooth at all (FEATURE_BLUETOOTH). */
    boolean hasHardware();

    /** The adapter is on. */
    boolean enabled();

    /** The device reads below are allowed: BLUETOOTH below API 31 (granted at install), BLUETOOTH_CONNECT from 31. */
    boolean permitted();

    /** Devices the GATT list and the profile proxies report connected. */
    @NonNull
    List<Link> connected();

    /** The bonded (paired) devices. */
    @NonNull
    List<Link> bonded();

    /** External, non-virtual input devices (InputManager). */
    @NonNull
    List<Input> inputs();

    /** A Bluetooth device as the platform reports it. */
    final class Link {
        @NonNull public final String address;
        /** The alias (API 30+) or name: what the row shows; empty when the device has none. */
        @NonNull public final String name;
        /** The device's own name (getName), which its input device carries even after the TV renamed it. */
        @NonNull public final String ownName;
        /** BluetoothClass.getDeviceClass(), the major and minor bits; 0 when unknown. */
        public final int deviceClass;

        public Link(@NonNull String address, @NonNull String name, @NonNull String ownName, int deviceClass) {
            this.address = address;
            this.name = name;
            this.ownName = ownName;
            this.deviceClass = deviceClass;
        }

        /** A device whose alias and own name are the same. */
        public Link(@NonNull String address, @NonNull String name, int deviceClass) {
            this(address, name, name, deviceClass);
        }

        /** Named {@code inputName} by its alias or its own name (trimmed; an empty name matches nothing). */
        boolean named(@NonNull String inputName) {
            String n = inputName.trim();
            return !n.isEmpty() && (n.equals(name.trim()) || n.equals(ownName.trim()));
        }
    }

    /** An input device as InputManager reports it. */
    final class Input {
        @NonNull public final String name;
        /** InputDevice.getSources(). */
        public final int sources;
        /** InputDevice.getKeyboardType() is KEYBOARD_TYPE_ALPHABETIC. */
        public final boolean alphabetic;
        /** InputDevice.getBatteryState() capacity as a percent, API 31+; -1 when none is reported. */
        public final int battery;

        public Input(@NonNull String name, int sources, boolean alphabetic, int battery) {
            this.name = name;
            this.sources = sources;
            this.alphabetic = alphabetic;
            this.battery = battery;
        }
    }
}
