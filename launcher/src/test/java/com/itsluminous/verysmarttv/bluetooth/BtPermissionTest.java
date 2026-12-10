package com.itsluminous.verysmarttv.bluetooth;

import static org.junit.Assert.assertEquals;

import com.itsluminous.verysmarttv.bluetooth.BtPermission.Verdict;

import org.junit.Test;

/** When the popup reads, asks for BLUETOOTH_CONNECT, or says it may not (ADR-053). */
public class BtPermissionTest {
    @Test
    public void belowApi31BluetoothIsGrantedAtInstall_soItReads() {
        for (int sdk = 26; sdk <= 30; sdk++) {
            assertEquals(Verdict.READ, BtPermission.decide(sdk, false, false, false));
            assertEquals(Verdict.READ, BtPermission.decide(sdk, false, true, true));
        }
    }

    @Test
    public void grantedReads() {
        assertEquals(Verdict.READ, BtPermission.decide(31, true, false, false));
        assertEquals(Verdict.READ, BtPermission.decide(34, true, true, true));
    }

    @Test
    public void asksOnlyTheFirstTime() {
        assertEquals(Verdict.ASK, BtPermission.decide(31, false, false, false));
        assertEquals(Verdict.ASK, BtPermission.decide(34, false, false, false));
        assertEquals("asked before: the reason, never the dialog again", Verdict.DENIED, BtPermission.decide(34, false, true, false));
    }

    @Test
    public void aDenialTheSystemSawCountsAsAsked_evenWithoutTheMarker() {
        assertEquals(Verdict.DENIED, BtPermission.decide(34, false, false, true));
        assertEquals(Verdict.DENIED, BtPermission.decide(34, false, true, true));
    }
}
