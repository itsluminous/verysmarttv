package com.itsluminous.verysmarttv.topbar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.itsluminous.verysmarttv.R;
import com.itsluminous.verysmarttv.topbar.StatusPopup.Kind;
import com.itsluminous.verysmarttv.topbar.StatusPopup.Row;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.util.Arrays;
import java.util.Collections;

/**
 * The shared glass popup's rows as views (ADR-053, ADR-054): an item has its detail and dot, a note is no focus stop,
 * the action row has neither and follows a separator unless it is alone, and every focusable row runs the same open.
 */
@RunWith(RobolectricTestRunner.class)
public class StatusPopupTest {
    private Context ctx;
    private LinearLayout list;
    private int opened, separators;

    @Before
    public void aList() {
        ctx = RuntimeEnvironment.getApplication();
        list = new LinearLayout(ctx);
    }

    private void fill(Row... rows) {
        StatusPopup.fill(LayoutInflater.from(ctx), list, Arrays.asList(rows), () -> opened++, l -> {
            separators++;
            l.addView(new View(ctx));
        });
    }

    @Test
    public void anItemANoteAndTheAction() {
        fill(new Row(Kind.ITEM, R.drawable.ic_wifi, "Home", "Connected"),
                new Row(Kind.NOTE, R.drawable.ic_wifi, "A note", null),
                new Row(Kind.ACTION, R.drawable.ic_settings, "Act", null));
        assertEquals("item, note, separator, action", 4, list.getChildCount());
        View item = list.getChildAt(0);
        assertEquals("Home", ((TextView) item.findViewById(R.id.title)).getText().toString());
        assertEquals("Connected", ((TextView) item.findViewById(R.id.status)).getText().toString());
        assertEquals(View.VISIBLE, item.findViewById(R.id.dot).getVisibility());
        assertFalse("a note is no focus stop", list.getChildAt(1).isFocusable());
        assertEquals(1, separators);
        View action = list.getChildAt(3);
        assertTrue(action.isFocusable());
        assertEquals(View.GONE, action.findViewById(R.id.status).getVisibility());
        assertEquals(View.GONE, action.findViewById(R.id.dot).getVisibility());
        item.performClick();
        action.performClick();
        assertEquals("item and action run the same open", 2, opened);
    }

    @Test
    public void anActionAloneHasNoSeparator() {
        fill(new Row(Kind.ACTION, R.drawable.ic_settings, "Act", null));
        assertEquals(1, list.getChildCount());
        assertEquals(0, separators);
    }

    @Test
    public void rowsCompareByContent_soARefreshThatChangesNothingRebuildsNothing() {
        Row a = new Row(Kind.ITEM, R.drawable.ic_wifi, "Home", "Connected");
        assertEquals(Collections.singletonList(a), Collections.singletonList(new Row(Kind.ITEM, R.drawable.ic_wifi, "Home", "Connected")));
        assertNotEquals(a, new Row(Kind.ITEM, R.drawable.ic_wifi, "Home", "Connected · 5 GHz"));
        assertNotEquals(a, new Row(Kind.ITEM, R.drawable.ic_ethernet, "Home", "Connected"));
    }
}
