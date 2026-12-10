package com.itsluminous.verysmarttv.bluetooth;

import android.content.Context;
import android.provider.Settings;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;

import com.itsluminous.verysmarttv.R;
import com.itsluminous.verysmarttv.home.HomeHost;
import com.itsluminous.verysmarttv.settings.SettingsIntentChooser;
import com.itsluminous.verysmarttv.topbar.StatusPopup;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * The Bluetooth pill's glass dropdown (ADR-053), a {@link StatusPopup}: the connected devices, or the line that says
 * why there are none, a separator, then "Pair or manage devices". OK on any focusable row opens that page. The devices
 * are read when it opens and again on a Bluetooth broadcast while it is open.
 */
public final class BluetoothPopup {
    private final HomeHost host;
    private final AndroidBtSource source;
    private final StatusPopup popup;

    BluetoothPopup(@NonNull HomeHost host, @NonNull FrameLayout root, @NonNull AndroidBtSource source) {
        this.host = host;
        this.source = source;
        popup = new StatusPopup(host, root, () -> rows(host.activity(), BluetoothRows.of(BluetoothConnections.read(source))),
                () -> host.open(SettingsIntentChooser.intent(host.activity(), Settings.ACTION_BLUETOOTH_SETTINGS)), source::close);
    }

    /** Opens under {@code anchor} once the profile proxies are in; {@code stillWanted} is asked again then. */
    void show(@NonNull View anchor, @NonNull BooleanSupplier stillWanted) {
        if (host.popups().isOpen()) return;
        source.open(() -> {
            if (!stillWanted.getAsBoolean() || host.popups().isOpen()) {
                source.close();
                return;
            }
            popup.open(anchor);
        }, this::refresh);
    }

    /** A Bluetooth broadcast, or a profile proxy that connected after the popup showed: the rows read again in place. */
    void refresh() {
        popup.refresh();
    }

    void dismiss() {
        popup.dismiss();
    }

    /** {@link BluetoothRows} as the popup's rows: a device's detail is "Connected", or "Connected · 80%" with a battery. */
    @NonNull
    static List<StatusPopup.Row> rows(@NonNull Context c, @NonNull List<BluetoothRows.Row> rows) {
        List<StatusPopup.Row> out = new ArrayList<>(rows.size());
        for (BluetoothRows.Row r : rows) {
            CharSequence title = r.text != 0 ? c.getString(r.text) : r.name;
            switch (r.type) {
                case DEVICE:
                    String detail = r.battery >= 0 ? c.getString(R.string.bt_connected_battery, r.battery)
                            : c.getString(R.string.connected);
                    out.add(new StatusPopup.Row(StatusPopup.Kind.ITEM, r.icon, title, detail));
                    break;
                case NOTE:
                    out.add(new StatusPopup.Row(StatusPopup.Kind.NOTE, r.icon, title, null));
                    break;
                default:
                    out.add(new StatusPopup.Row(StatusPopup.Kind.ACTION, r.icon, title, null));
                    break;
            }
        }
        return out;
    }
}
