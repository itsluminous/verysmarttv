package com.itsluminous.verysmarttv.bluetooth;

import androidx.annotation.NonNull;

import com.itsluminous.verysmarttv.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The popup's rows for a {@link BluetoothConnections.Result} (ADR-053): one per connected device, or the one line
 * that says why there is none (no devices, Bluetooth off, access denied), then "Pair or manage devices". Pure; the
 * texts are string resources, a device's own name aside.
 */
public final class BluetoothRows {
    private BluetoothRows() {
    }

    public enum Type { DEVICE, NOTE, SETTINGS }

    public static final class Row {
        @NonNull public final Type type;
        public final int icon;
        /** The text's string resource, or 0 for a device's own {@link #name}. */
        public final int text;
        @NonNull public final String name;
        /** A device's battery percent, -1 for none. */
        public final int battery;

        Row(@NonNull Type type, int icon, int text, @NonNull String name, int battery) {
            this.type = type;
            this.icon = icon;
            this.text = text;
            this.name = name;
            this.battery = battery;
        }
    }

    @NonNull
    public static List<Row> of(@NonNull BluetoothConnections.Result result) {
        List<Row> rows = new ArrayList<>();
        switch (result.state) {
            case OFF:
                rows.add(new Row(Type.NOTE, R.drawable.ic_bluetooth_off, R.string.bt_off, "", -1));
                break;
            case DENIED:
                rows.add(new Row(Type.NOTE, R.drawable.ic_bluetooth, R.string.bt_denied, "", -1));
                break;
            case ON:
                for (BluetoothConnections.Device d : result.devices) {
                    rows.add(d.name.isEmpty() ? new Row(Type.DEVICE, icon(d.kind), R.string.bt_unnamed, "", d.battery)
                            : new Row(Type.DEVICE, icon(d.kind), 0, d.name, d.battery));
                }
                if (rows.isEmpty()) rows.add(new Row(Type.NOTE, R.drawable.ic_bluetooth, R.string.bt_none, "", -1));
                break;
            default:
                return Collections.emptyList();   // NO_HARDWARE: the pill is not shown, so no popup either
        }
        rows.add(new Row(Type.SETTINGS, R.drawable.ic_settings, R.string.bt_manage, "", -1));
        return Collections.unmodifiableList(rows);
    }

    /** The row icon for a device type. */
    public static int icon(@NonNull BluetoothConnections.Kind kind) {
        switch (kind) {
            case REMOTE: return R.drawable.ic_bt_remote;
            case AUDIO: return R.drawable.ic_bt_headphones;
            case KEYBOARD: return R.drawable.ic_bt_keyboard;
            case GAMEPAD: return R.drawable.ic_bt_gamepad;
            case PHONE: return R.drawable.ic_bt_phone;
            default: return R.drawable.ic_bt_other;
        }
    }
}
