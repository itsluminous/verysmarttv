package com.itsluminous.verysmarttv;

import static com.itsluminous.verysmarttv.support.HomeTestRule.PILL;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import com.itsluminous.verysmarttv.home.HomeActivity;
import com.itsluminous.verysmarttv.settings.SettingsChoices;
import com.itsluminous.verysmarttv.support.DummyTiles;
import com.itsluminous.verysmarttv.support.HomeTestRule;
import com.itsluminous.verysmarttv.support.Shell;
import com.itsluminous.verysmarttv.support.TestTheme;

import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * The Bluetooth pill on the TV emulator (ADR-053, DESIGN.md §14.3): it sits right after the network pill, Left and
 * Right walk through it, OK opens its glass popup with "Pair or manage devices" last, Back closes it with focus back on
 * the pill, that row opens a settings package, and with Bluetooth off the popup says so and the pill's icon is the
 * crossed-out mark. The emulator has Bluetooth and no bonded device, so the list says no devices are connected; the
 * device rows are BluetoothPopupTest's. BLUETOOTH_CONNECT is granted with pm grant (a revoke would kill this process),
 * so no permission dialog comes up; the denied popup is BluetoothPopupTest's too.
 */
@RunWith(AndroidJUnit4.class)
public class BluetoothPillTest {
    private static final int LEFT = KeyEvent.KEYCODE_DPAD_LEFT, RIGHT = KeyEvent.KEYCODE_DPAD_RIGHT, UP = KeyEvent.KEYCODE_DPAD_UP;
    private static final long WAIT_MS = 8_000;
    private static final String PILL_BT = PILL + " btnBluetooth", PILL_WIFI = PILL + " btnWifi";

    @Rule public final HomeTestRule home = new HomeTestRule();

    private final UiDevice device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());

    @Before
    public void bluetoothOnAndGranted() throws Exception {
        Assume.assumeTrue("an emulator without Bluetooth shows no pill to test", hasBluetooth());
        Shell.run("pm grant " + HomeTestRule.PKG + " android.permission.BLUETOOTH_CONNECT");
        setBluetooth(true);
    }

    @After
    public void bluetoothOnAgain() throws Exception {
        if (hasBluetooth()) setBluetooth(true);
    }

    private static boolean hasBluetooth() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext().getPackageManager()
                .hasSystemFeature(PackageManager.FEATURE_BLUETOOTH);
    }

    private void setBluetooth(boolean on) throws Exception {
        Shell.run("cmd bluetooth_manager " + (on ? "enable" : "disable"));
        BluetoothManager bm = home.target().getSystemService(BluetoothManager.class);
        long end = System.currentTimeMillis() + 15_000;
        while (bm.getAdapter().isEnabled() != on) {
            if (System.currentTimeMillis() > end) fail("Bluetooth did not turn " + (on ? "on" : "off"));
            Thread.sleep(200);
        }
    }

    private void start() throws Exception {
        DummyTiles.enable(6);
        home.pushTheme(new TestTheme().columns(4));
        home.launchHome();
        home.focusTile(0);
    }

    /** Up to the bar, then Right until the network pill. */
    private void toWifi() {
        home.press(UP);
        home.expectFocus(PILL, "UP from the dock");
        for (int i = 0; i < 6 && !home.focus().equals(PILL_WIFI); i++) home.press(RIGHT);
        home.expectFocus(PILL_WIFI, "RIGHT along the bar to the network pill");
    }

    private UiObject2 popupRow(int text) {
        String label = home.target().getString(text);
        UiObject2 row = device.wait(Until.findObject(By.text(label)), WAIT_MS);
        assertNotNull("the popup shows \"" + label + "\"", row);
        return row;
    }

    private void popupGone(int text) {
        String label = home.target().getString(text);
        assertTrue("the popup closed", device.wait(Until.gone(By.text(label)), WAIT_MS));
    }

    @Test
    public void thePillSitsRightAfterTheNetworkPill_andLeftRightWalkThroughIt() throws Exception {
        start();
        home.onHome(a -> {
            ViewGroup bar = a.findViewById(R.id.topButtons);
            View bt = a.findViewById(R.id.btnBluetooth);
            assertEquals("shown on an emulator with Bluetooth", View.VISIBLE, bt.getVisibility());
            assertEquals("right after the network pill", bar.indexOfChild(a.findViewById(R.id.btnWifi)) + 1, bar.indexOfChild(bt));
            return null;
        });
        toWifi();
        home.press(RIGHT);
        home.expectFocus(PILL_BT, "RIGHT from the network pill");
        home.press(LEFT);
        home.expectFocus(PILL_WIFI, "LEFT from the Bluetooth pill");
        home.press(RIGHT);
        home.expectFocus(PILL_BT, "RIGHT again");
        home.press(RIGHT);
        home.expectFocus(PILL, "RIGHT from the Bluetooth pill");
        assertNotEquals("RIGHT left the Bluetooth pill for the next one", PILL_BT, home.focus());
        home.press(UP);
        home.expectFocusStays(home.focus(), "UP on a round pill");
    }

    @Test
    public void okOpensThePopup_backClosesItOnThePill_theLastRowOpensSettings() throws Exception {
        start();
        toWifi();
        home.press(RIGHT);
        home.expectFocus(PILL_BT, "RIGHT from the network pill");
        device.pressDPadCenter();
        popupRow(R.string.bt_none);
        popupRow(R.string.bt_manage);
        device.pressBack();
        popupGone(R.string.bt_manage);
        home.expectFocus(PILL_BT, "BACK in the popup");

        device.pressDPadCenter();
        UiObject2 manage = popupRow(R.string.bt_manage);
        assertTrue("with no device listed the settings row is the first focus stop", device.wait(Until.hasObject(By.focused(true).hasDescendant(By.text(manage.getText()))), WAIT_MS));
        device.pressDPadCenter();
        assertTrue("a settings package comes to the front", device.wait(d -> {
            String pkg = d.getCurrentPackageName();
            return pkg != null && pkg.contains("settings");
        }, WAIT_MS));
        device.pressBack();
        assertTrue("Back returns to Home", device.wait(Until.hasObject(By.pkg(HomeTestRule.PKG).res(HomeTestRule.PKG, "btnBluetooth")), WAIT_MS));
    }

    @Test
    public void withBluetoothOffThePopupSaysSo_andThePillShowsTheOffMark() throws Exception {
        setBluetooth(false);
        start();
        toWifi();
        home.press(RIGHT);
        home.expectFocus(PILL_BT, "RIGHT from the network pill");
        assertEquals("the crossed-out mark", "ic_bluetooth_off", home.onHome(a -> a.findViewById(R.id.btnBluetooth).getTag()));
        device.pressDPadCenter();
        popupRow(R.string.bt_off);
        popupRow(R.string.bt_manage);
        device.pressBack();
        popupGone(R.string.bt_off);
        setBluetooth(true);
        home.waitFor("the pill's mark to follow Bluetooth on, from the state broadcast", a -> "ic_bluetooth".equals(a.findViewById(R.id.btnBluetooth).getTag()));
    }

    /**
     * A Launcher settings change makes HomeActivity.onResume recreate before topBar.onResume, so the pause that follows
     * reaches the pill with no receiver registered: it must not unregister one (it crashed Home, review of ADR-053).
     */
    @Test
    public void aSettingsChangeRebuildsHome_withoutUnregisteringAReceiverItNeverRegistered() throws Exception {
        DummyTiles.enable(6);
        home.pushTheme(new TestTheme().columns(4));
        ActivityScenario<HomeActivity> scenario = home.launchHome();
        scenario.moveToState(Lifecycle.State.STARTED);
        android.content.SharedPreferences choices = home.target().getSharedPreferences(SettingsChoices.SETTINGS_NAME, Context.MODE_PRIVATE);
        choices.edit().putLong(SettingsChoices.SETTINGS_REVISION_KEY, choices.getLong(SettingsChoices.SETTINGS_REVISION_KEY, 0) + 1).commit();
        scenario.moveToState(Lifecycle.State.RESUMED);
        home.waitFor("Home rebuilt with the pill", a -> a.findViewById(R.id.btnBluetooth).getVisibility() == View.VISIBLE);
    }
}
