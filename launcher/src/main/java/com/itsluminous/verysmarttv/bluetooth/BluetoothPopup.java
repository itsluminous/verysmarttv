package com.itsluminous.verysmarttv.bluetooth;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.itsluminous.verysmarttv.R;
import com.itsluminous.verysmarttv.home.HomeHost;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * The Bluetooth pill's glass dropdown (ADR-053), in the Inputs popup's shell and rows: the connected devices, or the
 * line that says why there are none, a separator, then "Pair or manage devices". OK on any focusable row opens that
 * page. The devices are read when it opens and again on a Bluetooth broadcast while it is open.
 */
public final class BluetoothPopup {
    private final HomeHost host;
    private final FrameLayout root;
    private final AndroidBtSource source;
    @Nullable
    private PopupWindow popup;
    @Nullable
    private LinearLayout rows;

    BluetoothPopup(@NonNull HomeHost host, @NonNull FrameLayout root, @NonNull AndroidBtSource source) {
        this.host = host;
        this.root = root;
        this.source = source;
    }

    boolean isShowing() {
        return popup != null && popup.isShowing();
    }

    /** Opens under {@code anchor} once the profile proxies are in; {@code stillWanted} is asked again then. */
    void show(@NonNull View anchor, @NonNull BooleanSupplier stillWanted) {
        if (host.popups().isOpen()) return;
        source.open(() -> {
            if (!stillWanted.getAsBoolean() || host.popups().isOpen()) {
                source.close();
                return;
            }
            open(anchor);
        }, this::refresh);
    }

    void open(@NonNull View anchor) {
        View panel = host.activity().getLayoutInflater().inflate(R.layout.popup_inputs, root, false);
        LinearLayout list = panel.findViewById(R.id.rows);
        int width = Math.max(anchor.getWidth(), (int) (220 * host.density()));
        PopupWindow window = host.popups().glassPopup(panel, width);
        // Replaces glassPopup's own listener, so it clears the open popup as that one did.
        window.setOnDismissListener(() -> {
            host.popups().track(null);
            source.close();
            popup = null;
            rows = null;
        });
        popup = window;
        rows = list;
        fill(host.activity().getLayoutInflater(), list, BluetoothRows.of(BluetoothConnections.read(source)), this::openSettings,
                r -> host.inputs().addSeparator(r));
        panel.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        window.setWidth(Math.max(width, Math.min(panel.getMeasuredWidth(), (int) (360 * host.density()))));
        host.popups().dropIn(window, panel, anchor, Gravity.END);
        focusRow(list, 0);
    }

    /**
     * A Bluetooth broadcast, or a profile proxy that connected after the popup showed: the rows read again, focus kept
     * on the same row (or the last one).
     */
    void refresh() {
        LinearLayout list = rows;
        if (list == null || !isShowing()) return;
        int at = 0;
        for (int i = 0, f = 0; i < list.getChildCount(); i++) {
            View c = list.getChildAt(i);
            if (!c.isFocusable()) continue;
            if (c.hasFocus()) at = f;
            f++;
        }
        list.removeAllViews();
        fill(host.activity().getLayoutInflater(), list, BluetoothRows.of(BluetoothConnections.read(source)), this::openSettings,
                r -> host.inputs().addSeparator(r));
        focusRow(list, at);
    }

    void dismiss() {
        if (popup != null) popup.dismiss();
    }

    private void openSettings() {
        dismiss();
        host.open(BluetoothSettingsIntent.intent(host.activity()));
    }

    /** Focuses the {@code index}th focusable row, or the last one when there are fewer. */
    private static void focusRow(@NonNull LinearLayout list, int index) {
        View last = null;
        for (int i = 0, f = 0; i < list.getChildCount(); i++) {
            View c = list.getChildAt(i);
            if (!c.isFocusable()) continue;
            if (f++ == index) {
                c.requestFocus();
                return;
            }
            last = c;
        }
        if (last != null) last.requestFocus();
    }

    /**
     * The rows as views, in {@code list}: device and settings rows are the Inputs popup's item_input, focusable, and
     * run {@code open}; a note is item_bt_note, not focusable, wrapping onto a second line when long. Static, so a
     * Robolectric test fills a plain LinearLayout.
     */
    static void fill(@NonNull LayoutInflater inflater, @NonNull LinearLayout list, @NonNull List<BluetoothRows.Row> rows,
                     @NonNull Runnable open, @NonNull Consumer<LinearLayout> separator) {
        for (BluetoothRows.Row r : rows) {
            if (r.type == BluetoothRows.Type.NOTE) {
                TextView note = (TextView) inflater.inflate(R.layout.item_bt_note, list, false);
                note.setText(r.text);
                note.setCompoundDrawablesRelativeWithIntrinsicBounds(r.icon, 0, 0, 0);
                list.addView(note);
                continue;
            }
            if (r.type == BluetoothRows.Type.SETTINGS && list.getChildCount() > 0) separator.accept(list);
            View row = inflater.inflate(R.layout.item_input, list, false);
            ((ImageView) row.findViewById(R.id.icon)).setImageResource(r.icon);
            TextView title = row.findViewById(R.id.title);
            if (r.text != 0) title.setText(r.text);
            else title.setText(r.name);
            TextView status = row.findViewById(R.id.status);
            View dot = row.findViewById(R.id.dot);
            if (r.type == BluetoothRows.Type.DEVICE) {
                if (r.battery >= 0) status.setText(inflater.getContext().getString(R.string.bt_connected_battery, r.battery));
                else status.setText(R.string.connected);
            } else {
                status.setVisibility(View.GONE);
                dot.setVisibility(View.GONE);
            }
            row.setOnClickListener(v -> open.run());
            list.addView(row);
        }
    }
}
