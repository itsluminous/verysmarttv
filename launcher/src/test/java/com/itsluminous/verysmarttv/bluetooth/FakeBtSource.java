package com.itsluminous.verysmarttv.bluetooth;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

/** A scripted {@link BtSource}: on, permitted, nothing connected, until a test says otherwise. */
final class FakeBtSource implements BtSource {
    boolean hardware = true, on = true, allowed = true;
    final List<Link> connected = new ArrayList<>();
    final List<Link> bonded = new ArrayList<>();
    final List<Input> inputs = new ArrayList<>();

    @Override
    public boolean hasHardware() {
        return hardware;
    }

    @Override
    public boolean enabled() {
        return on;
    }

    @Override
    public boolean permitted() {
        return allowed;
    }

    @NonNull
    @Override
    public List<Link> connected() {
        return connected;
    }

    @NonNull
    @Override
    public List<Link> bonded() {
        return bonded;
    }

    @NonNull
    @Override
    public List<Input> inputs() {
        return inputs;
    }
}
