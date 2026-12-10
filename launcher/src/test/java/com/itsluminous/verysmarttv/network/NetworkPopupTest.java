package com.itsluminous.verysmarttv.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.itsluminous.verysmarttv.R;
import com.itsluminous.verysmarttv.network.NetworkRows.Link;
import com.itsluminous.verysmarttv.network.NetworkRows.Snapshot;
import com.itsluminous.verysmarttv.topbar.StatusPopup;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The network popup's rows as views (ADR-054, DESIGN.md §9.2b) for each state, each ending in a separator and the row to
 * the network page, which every focusable row opens; no address of any kind is ever shown.
 */
@RunWith(RobolectricTestRunner.class)
public class NetworkPopupTest {
    private static final Pattern ADDRESS = Pattern.compile("\\d+\\.\\d+\\.\\d+\\.\\d+|([0-9a-fA-F]{2}:){2,}|::");
    private Context ctx;
    private LinearLayout list;
    private int opened;

    @Before
    public void aList() {
        ctx = RuntimeEnvironment.getApplication();
        list = new LinearLayout(ctx);
        opened = 0;
    }

    private List<String> fill(Snapshot s) {
        StatusPopup.fill(LayoutInflater.from(ctx), list, NetworkPopup.rows(ctx, NetworkRows.from(s)), () -> opened++,
                l -> l.addView(new View(ctx)));
        List<String> out = new ArrayList<>();
        for (int i = 0; i < list.getChildCount(); i++) {
            View c = list.getChildAt(i);
            if (c instanceof TextView) out.add("note:" + ((TextView) c).getText());
            else if (c.findViewById(R.id.title) == null) out.add("---");
            else {
                TextView status = c.findViewById(R.id.status);
                out.add(((TextView) c.findViewById(R.id.title)).getText()
                        + (status.getVisibility() == View.VISIBLE ? " | " + status.getText() : ""));
            }
        }
        for (String t : out) assertFalse("no address in \"" + t + "\"", ADDRESS.matcher(t).find());
        View last = list.getChildAt(list.getChildCount() - 1);
        assertTrue(last.isFocusable());
        last.performClick();
        return out;
    }

    @Test
    public void wifiWithItsName() {
        assertEquals("[Home | Connected · 5 GHz, ---, See other networks]",
                fill(new Snapshot(Link.WIFI, true, true, "\"Home\"", 4, 5200)).toString());
        assertEquals("green", 0xFF34C759, dotColour());
        list.getChildAt(0).performClick();
        assertEquals("the network row opens the same page", 2, opened);
    }

    @Test
    public void wifiWithoutItsName_noInternet_andAnOrangeDot() {
        assertEquals("[Wi-Fi network | Connected · 2.4 GHz · No internet, ---, See other networks]",
                fill(new Snapshot(Link.WIFI, true, false, "<unknown ssid>", 1, 2437)).toString());
        assertEquals("orange", 0xFFFF9F0A, dotColour());
    }

    private int dotColour() {
        GradientDrawable dot = (GradientDrawable) list.getChildAt(0).findViewById(R.id.dot).getBackground();
        return dot.getColor().getDefaultColor();
    }

    @Test
    public void ethernet() {
        assertEquals("[Ethernet | Connected, ---, Network settings]",
                fill(new Snapshot(Link.ETHERNET, true, true, null, -1, 0)).toString());
    }

    @Test
    public void notConnected_andWifiOff() {
        assertEquals("[note:Not connected, ---, See other networks]", fill(new Snapshot(Link.NONE, true, false, null, -1, 0)).toString());
        assertFalse("the note is no focus stop", list.getChildAt(0).isFocusable());
        list.removeAllViews();
        assertEquals("[note:Wi-Fi is off, ---, See other networks]", fill(new Snapshot(Link.NONE, false, false, null, -1, 0)).toString());
    }
}
