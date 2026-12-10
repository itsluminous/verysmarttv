package com.itsluminous.verysmarttv.bluetooth;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.BatteryState;
import android.hardware.input.InputManager;
import android.os.Build;
import android.os.Handler;
import android.util.SparseArray;
import android.view.InputDevice;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * The platform's {@link BtSource} (ADR-053): the adapter's state, the GATT list, the A2DP, HEADSET, HEARING_AID (29+)
 * and LE_AUDIO (33+) profile proxies, the bonded devices and InputManager's external input devices. Public APIs only.
 * The proxies are asked for by {@link #open} while the popup is open and given back by {@link #close}.
 *
 * <p>Every device read is behind {@link #permitted()}: BLUETOOTH is granted at install below API 31 and
 * BLUETOOTH_CONNECT is checked from 31, which lint cannot follow through the gate, hence the suppressions.
 */
public final class AndroidBtSource implements BtSource {
    /** The popup waits this long for the profile proxies; a profile the TV's stack lacks never connects. */
    static final long PROXY_WAIT_MS = 300L;

    private final Context context;
    private final Handler handler;
    @Nullable
    private final BluetoothManager manager;
    @Nullable
    final BluetoothAdapter adapter;
    /** The connected proxies by profile, while open. Not private: the listener below reads it. */
    final SparseArray<BluetoothProfile> proxies = new SparseArray<>();
    /** Profiles asked for and not yet connected; {@link #ready} runs when it reaches 0 or the wait ends. */
    int pending;
    @Nullable
    Runnable ready;
    /** Between {@link #open} and {@link #close}: a proxy that connects after close is given straight back. */
    boolean opened;
    /** A proxy that connects after {@link #ready} ran: the open popup reads its rows again. */
    @Nullable
    Runnable late;

    final BluetoothProfile.ServiceListener listener = new BluetoothProfile.ServiceListener() {
        @Override
        public void onServiceConnected(int profile, BluetoothProfile proxy) {
            if (!opened) {
                if (adapter != null) adapter.closeProfileProxy(profile, proxy);
                return;
            }
            // A proxy asked for by an earlier open can land after a reopen: give back the one it replaces.
            BluetoothProfile old = proxies.get(profile);
            if (old != null && old != proxy && adapter != null) adapter.closeProfileProxy(profile, old);
            proxies.put(profile, proxy);
            boolean waiting = ready != null;
            if (--pending <= 0) fireReady();
            if (!waiting && late != null) late.run();
        }

        @Override
        public void onServiceDisconnected(int profile) {
            proxies.remove(profile);
        }
    };

    private final Runnable waited = this::fireReady;

    public AndroidBtSource(@NonNull Context context, @NonNull Handler handler) {
        this.context = context;
        this.handler = handler;
        manager = context.getSystemService(BluetoothManager.class);
        adapter = manager == null ? null : manager.getAdapter();
    }

    @Override
    public boolean hasHardware() {
        return adapter != null && context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH);
    }

    @Override
    @SuppressLint("MissingPermission")   // isEnabled needs only BLUETOOTH below 31 (granted at install), nothing from 31
    public boolean enabled() {
        return adapter != null && adapter.isEnabled();
    }

    @Override
    public boolean permitted() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true;
        return context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Asks for the profile proxies and runs {@code onReady} once all are connected or {@link #PROXY_WAIT_MS} passed;
     * {@code onLate} runs for each proxy that connects after that, while still open.
     */
    public void open(@NonNull Runnable onReady, @NonNull Runnable onLate) {
        close();
        opened = true;
        ready = onReady;
        late = onLate;
        if (adapter == null || !enabled() || !permitted()) {
            fireReady();
            return;
        }
        List<Integer> profiles = new ArrayList<>();
        profiles.add(BluetoothProfile.A2DP);
        profiles.add(BluetoothProfile.HEADSET);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) profiles.add(BluetoothProfile.HEARING_AID);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) profiles.add(BluetoothProfile.LE_AUDIO);
        pending = 0;
        for (int p : profiles) {
            if (adapter.getProfileProxy(context, listener, p)) pending++;
        }
        if (pending == 0) fireReady();
        else handler.postDelayed(waited, PROXY_WAIT_MS);
    }

    /** Gives every proxy back; a pending {@link #open} callback no longer runs. */
    public void close() {
        handler.removeCallbacks(waited);
        opened = false;
        ready = null;
        late = null;
        if (adapter != null) {
            for (int i = 0; i < proxies.size(); i++) adapter.closeProfileProxy(proxies.keyAt(i), proxies.valueAt(i));
        }
        proxies.clear();
        pending = 0;
    }

    void fireReady() {
        handler.removeCallbacks(waited);
        Runnable r = ready;
        ready = null;
        if (r != null) r.run();
    }

    @Override
    @NonNull
    @SuppressLint("MissingPermission")   // behind permitted(), see the class comment
    public List<Link> connected() {
        if (manager == null || !permitted()) return Collections.emptyList();
        List<Link> out = new ArrayList<>();
        try {
            for (BluetoothDevice d : manager.getConnectedDevices(BluetoothProfile.GATT)) out.add(link(d));
            for (int i = 0; i < proxies.size(); i++) {
                for (BluetoothDevice d : proxies.valueAt(i).getConnectedDevices()) out.add(link(d));
            }
        } catch (SecurityException e) {
            // The grant was taken back while the popup was open: list what was read; the next open says denied.
        }
        return out;
    }

    @Override
    @NonNull
    @SuppressLint("MissingPermission")   // behind permitted(), see the class comment
    public List<Link> bonded() {
        if (adapter == null || !permitted()) return Collections.emptyList();
        List<Link> out = new ArrayList<>();
        try {
            Set<BluetoothDevice> devices = adapter.getBondedDevices();
            if (devices != null) for (BluetoothDevice d : devices) out.add(link(d));
        } catch (SecurityException e) {
            // As in connected().
        }
        return out;
    }

    @Override
    @NonNull
    public List<Input> inputs() {
        InputManager im = context.getSystemService(InputManager.class);
        if (im == null) return Collections.emptyList();
        List<Input> out = new ArrayList<>();
        for (int id : im.getInputDeviceIds()) {
            InputDevice d = im.getInputDevice(id);
            if (d == null || d.isVirtual()) continue;
            // isExternal is public from API 29; before it, the name match against a bonded device keeps built-ins out.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !d.isExternal()) continue;
            out.add(new Input(d.getName(), d.getSources(),
                    d.getKeyboardType() == InputDevice.KEYBOARD_TYPE_ALPHABETIC, battery(d)));
        }
        return out;
    }

    private static int battery(@NonNull InputDevice d) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return -1;
        BatteryState state = d.getBatteryState();
        if (!state.isPresent()) return -1;
        float capacity = state.getCapacity();
        return Float.isNaN(capacity) || capacity < 0f ? -1 : Math.round(capacity * 100f);
    }

    @SuppressLint("MissingPermission")   // reached only from connected() and bonded(), behind permitted()
    @NonNull
    private static Link link(@NonNull BluetoothDevice d) {
        String own = d.getName();
        if (own == null) own = "";
        String alias = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ? d.getAlias() : null;
        BluetoothClass cls = d.getBluetoothClass();
        return new Link(d.getAddress(), alias == null ? own : alias, own, cls == null ? 0 : cls.getDeviceClass());
    }
}
