package com.itsluminous.verysmarttv.network;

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

/**
 * The network pill's glass dropdown (ADR-054), a {@link StatusPopup}: the connected network, or why there is none,
 * then the row to the TV's network page (ACTION_WIFI_SETTINGS, then ACTION_WIRELESS_SETTINGS, then the TV's Settings).
 * OK on the network row opens the same page. Read when it opens, and again from the top bar's network callback while
 * it is open.
 */
public final class NetworkPopup {
    private final HomeHost host;
    private final StatusPopup popup;

    public NetworkPopup(@NonNull HomeHost host, @NonNull FrameLayout root) {
        this.host = host;
        popup = new StatusPopup(host, root, () -> rows(host.activity(), NetworkRows.from(NetworkState.read(host.activity()))),
                () -> host.open(SettingsIntentChooser.intent(host.activity(), Settings.ACTION_WIFI_SETTINGS,
                        Settings.ACTION_WIRELESS_SETTINGS)), () -> { });
    }

    public void show(@NonNull View anchor) {
        if (!host.popups().isOpen()) popup.open(anchor);
    }

    /** The network changed: the rows read again in place while the popup shows. */
    public void refresh() {
        popup.refresh();
    }

    /** {@link NetworkRows} as the popup's rows, the status parts joined as "Connected · 5 GHz". */
    @NonNull
    static List<StatusPopup.Row> rows(@NonNull Context c, @NonNull List<NetworkRows.Row> rows) {
        List<StatusPopup.Row> out = new ArrayList<>(rows.size());
        for (NetworkRows.Row r : rows) {
            CharSequence title = r.title != 0 ? c.getString(r.title) : r.name;
            String detail = null;
            for (int part : r.detail) detail = detail == null ? c.getString(part) : c.getString(R.string.status_join, detail, c.getString(part));
            out.add(new StatusPopup.Row(r.kind, r.icon, title, detail, r.warn));
        }
        return out;
    }
}
