package com.itsluminous.verysmarttv;

import static com.itsluminous.verysmarttv.support.HomeTestRule.PILL;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.BySelector;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import com.itsluminous.verysmarttv.support.DummyTiles;
import com.itsluminous.verysmarttv.support.HomeTestRule;
import com.itsluminous.verysmarttv.support.Shell;
import com.itsluminous.verysmarttv.support.TestTheme;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The network pill's popup on the TV emulator (ADR-054, DESIGN.md §14.3): OK opens it with the row for the default
 * network that `dumpsys connectivity` reports (the AVD's emulated Ethernet, or Wi-Fi), no address of any kind, then the
 * row to the network page; Back closes it with focus back on the pill, and that row opens a settings package. The
 * other states (Wi-Fi with and without its name, no internet, not connected, Wi-Fi off) are NetworkPopupTest's: the
 * shell cannot join or leave a network on a user build.
 */
@RunWith(AndroidJUnit4.class)
public class NetworkPillTest {
    private static final int UP = KeyEvent.KEYCODE_DPAD_UP, RIGHT = KeyEvent.KEYCODE_DPAD_RIGHT;
    private static final long WAIT_MS = 8_000;
    private static final String PILL_WIFI = PILL + " btnWifi";
    private static final Pattern ADDRESS = Pattern.compile("\\d+\\.\\d+\\.\\d+\\.\\d+|([0-9a-fA-F]{2}:){2,}|::");

    @Rule public final HomeTestRule home = new HomeTestRule();

    private final UiDevice device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());

    /** The default network's transport as dumpsys connectivity names it: ETHERNET, WIFI, or "" with none. */
    private static String defaultTransport() throws Exception {
        String dump = Shell.run("dumpsys connectivity");
        Matcher id = Pattern.compile("Active default network: (\\d+)").matcher(dump);
        if (!id.find()) return "";
        for (String line : dump.split("\n")) {
            if (!line.contains("NetworkAgentInfo{network{" + id.group(1) + "}")) continue;
            Matcher t = Pattern.compile("Transports: (\\w+)").matcher(line);
            if (t.find()) return t.group(1);
        }
        return "";
    }

    private void toWifi() throws Exception {
        DummyTiles.enable(6);
        home.pushTheme(new TestTheme().columns(4));
        home.launchHome();
        home.focusTile(0);
        home.press(UP);
        home.expectFocus(PILL, "UP from the dock");
        for (int i = 0; i < 6 && !home.focus().equals(PILL_WIFI); i++) home.press(RIGHT);
        home.expectFocus(PILL_WIFI, "RIGHT along the bar to the network pill");
    }

    private UiObject2 find(BySelector s, String what) {
        UiObject2 o = device.wait(Until.findObject(s), WAIT_MS);
        assertNotNull(what, o);
        return o;
    }

    private UiObject2 rowTitled(int text) {
        String label = home.target().getString(text);
        return find(By.res(HomeTestRule.PKG, "title").text(label), "the popup shows \"" + label + "\"");
    }

    @Test
    public void okShowsTheDefaultNetwork_noAddress_backReturns_theLastRowOpensSettings() throws Exception {
        String transport = defaultTransport();
        toWifi();
        device.pressDPadCenter();
        int action;
        if (transport.equals("ETHERNET")) {
            UiObject2 row = rowTitled(R.string.ethernet).getParent();
            assertNotNull("Ethernet · Connected", row.findObject(By.text(home.target().getString(R.string.connected))));
            action = R.string.net_settings;
        } else if (transport.equals("WIFI")) {
            find(By.res(HomeTestRule.PKG, "status").textStartsWith(home.target().getString(R.string.connected)), "the Wi-Fi row is connected");
            action = R.string.net_other;
        } else {
            action = R.string.net_choose;   // Wi-Fi on, nothing joined (the AVD's Wi-Fi is on)
        }
        rowTitled(action);
        for (UiObject2 o : device.findObjects(By.pkg(HomeTestRule.PKG))) {
            String t = o.getText();
            assertFalse("no address on screen: " + t, t != null && ADDRESS.matcher(t).find());
        }
        device.pressBack();
        assertTrue("the popup closed", device.wait(Until.gone(By.res(HomeTestRule.PKG, "title").text(home.target().getString(action))), WAIT_MS));
        home.expectFocus(PILL_WIFI, "BACK in the popup");

        device.pressDPadCenter();
        rowTitled(action);
        // The network row is the first focus stop when there is one; the page row is always the last.
        if (!transport.isEmpty()) device.pressDPadDown();
        assertTrue("the page row is focused", device.wait(Until.hasObject(By.focused(true)
                .hasDescendant(By.text(home.target().getString(action)))), WAIT_MS));
        device.pressDPadCenter();
        assertTrue("a settings package comes to the front", device.wait(d -> {
            String pkg = d.getCurrentPackageName();
            return pkg != null && pkg.contains("settings");
        }, WAIT_MS));
        device.pressBack();
        assertTrue("Back returns to Home", device.wait(Until.hasObject(By.pkg(HomeTestRule.PKG).res(HomeTestRule.PKG, "btnWifi")), WAIT_MS));
    }
}
