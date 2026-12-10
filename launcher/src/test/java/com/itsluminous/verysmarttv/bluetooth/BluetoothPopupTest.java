package com.itsluminous.verysmarttv.bluetooth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.bluetooth.BluetoothClass;
import android.content.Context;
import android.view.InputDevice;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.itsluminous.verysmarttv.R;
import com.itsluminous.verysmarttv.topbar.StatusPopup;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.util.ArrayList;
import java.util.List;

/**
 * The Bluetooth popup's rows as views (ADR-053, DESIGN.md §14.2): none, two devices, off and denied, each ending in a
 * separator and "Pair or manage devices"; device and settings rows are focusable and open the settings page, a note is not.
 */
@RunWith(RobolectricTestRunner.class)
public class BluetoothPopupTest {
    private Context ctx;
    private LinearLayout list;
    private int opened;

    @Before
    public void aList() {
        ctx = RuntimeEnvironment.getApplication();
        list = new LinearLayout(ctx);
        opened = 0;
    }

    private void fill(FakeBtSource s) {
        StatusPopup.fill(LayoutInflater.from(ctx), list, BluetoothPopup.rows(ctx, BluetoothRows.of(BluetoothConnections.read(s))),
                () -> opened++, l -> l.addView(new View(ctx)));
    }

    /** Each child's text: a row's title and status, a note's text, a separator as "---". */
    private List<String> texts() {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < list.getChildCount(); i++) {
            View c = list.getChildAt(i);
            if (c instanceof TextView) out.add("note:" + ((TextView) c).getText());
            else if (c.findViewById(R.id.title) == null) out.add("---");
            else {
                TextView status = c.findViewById(R.id.status);
                String s = status.getVisibility() == View.VISIBLE ? " | " + status.getText() : "";
                out.add(((TextView) c.findViewById(R.id.title)).getText() + s);
            }
        }
        return out;
    }

    private View settingsRow() {
        return list.getChildAt(list.getChildCount() - 1);
    }

    private void theLastRowOpensTheSettingsPage() {
        View row = settingsRow();
        assertTrue(row.isFocusable());
        row.performClick();
        assertEquals(1, opened);
    }

    @Test
    public void noDevices() {
        fill(new FakeBtSource());
        assertEquals("[note:No devices connected, ---, Pair or manage devices]", texts().toString());
        assertFalse("the note is no focus stop", list.getChildAt(0).isFocusable());
        theLastRowOpensTheSettingsPage();
    }

    @Test
    public void twoDevices_eachConnected_oneWithItsBattery_andOkOpensTheSamePage() {
        FakeBtSource s = new FakeBtSource();
        s.connected.add(new BtSource.Link("A", "Soundbar", BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER));
        s.bonded.add(new BtSource.Link("R", "Remote", BluetoothClass.Device.Major.UNCATEGORIZED));
        s.inputs.add(new BtSource.Input("Remote", InputDevice.SOURCE_DPAD, false, 80));
        fill(s);
        assertEquals("[Remote | Connected · 80%, Soundbar | Connected, ---, Pair or manage devices]", texts().toString());
        assertEquals(View.VISIBLE, list.getChildAt(0).findViewById(R.id.dot).getVisibility());
        assertEquals("the settings row has no dot", View.GONE, settingsRow().findViewById(R.id.dot).getVisibility());
        list.getChildAt(1).performClick();
        assertEquals("a device row opens the same page", 1, opened);
        settingsRow().performClick();
        assertEquals(2, opened);
    }

    @Test
    public void off() {
        FakeBtSource s = new FakeBtSource();
        s.on = false;
        fill(s);
        assertEquals("[note:Bluetooth is off, ---, Pair or manage devices]", texts().toString());
        theLastRowOpensTheSettingsPage();
    }

    @Test
    public void denied() {
        FakeBtSource s = new FakeBtSource();
        s.allowed = false;
        s.connected.add(new BtSource.Link("A", "Soundbar", BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER));
        fill(s);
        assertEquals("[note:Allow Bluetooth access to see connected devices, ---, Pair or manage devices]", texts().toString());
        TextView note = (TextView) list.getChildAt(0);
        assertTrue("the reason wraps rather than being cut", note.getMaxLines() > 1);
        theLastRowOpensTheSettingsPage();
    }
}
