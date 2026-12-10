package com.itsluminous.verysmarttv.topbar;

import android.text.TextUtils;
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
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The glass dropdown a status pill opens (ADR-053, ADR-054), in the Inputs popup's shell and rows: status rows (an
 * icon, a name, a detail with its dot), a non-focusable note where there is nothing to list, then a separator and one
 * action row. OK on any focusable row runs the same {@code open}. {@link #refresh} reads the rows again and rebuilds
 * them in place, focus kept on the same row, only when they changed. Back closes the window and focus returns to the
 * pill that opened it.
 */
public final class StatusPopup {
    public enum Kind { ITEM, NOTE, ACTION }

    /** One row, its texts resolved. */
    public static final class Row {
        @NonNull public final Kind kind;
        public final int icon;
        @NonNull public final CharSequence title;
        /** An item's detail, shown after its dot; null on notes and the action row. */
        @Nullable public final CharSequence detail;
        /** An item whose dot is orange instead of green: connected without internet. */
        public final boolean warn;

        public Row(@NonNull Kind kind, int icon, @NonNull CharSequence title, @Nullable CharSequence detail) {
            this(kind, icon, title, detail, false);
        }

        public Row(@NonNull Kind kind, int icon, @NonNull CharSequence title, @Nullable CharSequence detail, boolean warn) {
            this.kind = kind;
            this.icon = icon;
            this.title = title;
            this.detail = detail;
            this.warn = warn;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Row)) return false;
            Row r = (Row) o;
            return kind == r.kind && icon == r.icon && warn == r.warn && TextUtils.equals(title, r.title)
                    && TextUtils.equals(detail, r.detail);
        }

        @Override
        public int hashCode() {
            return (kind.hashCode() * 31 + icon) * 31 + title.toString().hashCode();
        }
    }

    private final HomeHost host;
    private final FrameLayout root;
    private final Supplier<List<Row>> source;
    private final Runnable open;
    private final Runnable onClose;
    @Nullable
    private PopupWindow popup;
    @Nullable
    private LinearLayout rows;
    @Nullable
    private List<Row> shown;

    /**
     * {@code source} gives the rows each time they are read; {@code open} runs on OK on a focusable row, after the
     * popup closed; {@code onClose} runs whenever it closes.
     */
    public StatusPopup(@NonNull HomeHost host, @NonNull FrameLayout root, @NonNull Supplier<List<Row>> source,
                       @NonNull Runnable open, @NonNull Runnable onClose) {
        this.host = host;
        this.root = root;
        this.source = source;
        this.open = open;
        this.onClose = onClose;
    }

    public boolean isShowing() {
        return popup != null && popup.isShowing();
    }

    public void open(@NonNull View anchor) {
        View panel = host.activity().getLayoutInflater().inflate(R.layout.popup_inputs, root, false);
        LinearLayout list = panel.findViewById(R.id.rows);
        int width = Math.max(anchor.getWidth(), (int) (220 * host.density()));
        PopupWindow window = host.popups().glassPopup(panel, width);
        // Replaces glassPopup's own listener, so it clears the open popup as that one did.
        window.setOnDismissListener(() -> {
            host.popups().track(null);
            popup = null;
            rows = null;
            shown = null;
            onClose.run();
        });
        popup = window;
        rows = list;
        shown = source.get();
        fill(host.activity().getLayoutInflater(), list, shown, this::run, r -> host.inputs().addSeparator(r));
        panel.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        window.setWidth(Math.max(width, Math.min(panel.getMeasuredWidth(), (int) (360 * host.density()))));
        host.popups().dropIn(window, panel, anchor, Gravity.END);
        focusRow(list, 0);
    }

    /** The rows read again while the popup shows; rebuilt only when they changed, focus kept on the same row (or the last). */
    public void refresh() {
        LinearLayout list = rows;
        if (list == null || !isShowing()) return;
        List<Row> now = source.get();
        if (now.equals(shown)) return;
        shown = now;
        int at = 0;
        for (int i = 0, f = 0; i < list.getChildCount(); i++) {
            View c = list.getChildAt(i);
            if (!c.isFocusable()) continue;
            if (c.hasFocus()) at = f;
            f++;
        }
        list.removeAllViews();
        fill(host.activity().getLayoutInflater(), list, now, this::run, r -> host.inputs().addSeparator(r));
        focusRow(list, at);
    }

    public void dismiss() {
        if (popup != null) popup.dismiss();
    }

    private void run() {
        dismiss();
        open.run();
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
     * The rows as views, in {@code list}: items and the action row are the Inputs popup's item_input, focusable, and
     * run {@code open}; a note is item_status_note, not focusable, wrapping onto a second line when long; a separator
     * comes before the action row unless it is the only row. Static, so a Robolectric test fills a plain LinearLayout.
     */
    public static void fill(@NonNull LayoutInflater inflater, @NonNull LinearLayout list, @NonNull List<Row> rows,
                            @NonNull Runnable open, @NonNull Consumer<LinearLayout> separator) {
        for (Row r : rows) {
            if (r.kind == Kind.NOTE) {
                TextView note = (TextView) inflater.inflate(R.layout.item_status_note, list, false);
                note.setText(r.title);
                note.setCompoundDrawablesRelativeWithIntrinsicBounds(r.icon, 0, 0, 0);
                list.addView(note);
                continue;
            }
            if (r.kind == Kind.ACTION && list.getChildCount() > 0) separator.accept(list);
            View row = inflater.inflate(R.layout.item_input, list, false);
            ((ImageView) row.findViewById(R.id.icon)).setImageResource(r.icon);
            ((TextView) row.findViewById(R.id.title)).setText(r.title);
            TextView status = row.findViewById(R.id.status);
            View dot = row.findViewById(R.id.dot);
            if (r.detail != null) {
                status.setText(r.detail);
                if (r.warn) dot.setBackgroundResource(R.drawable.status_dot_warn);
            } else {
                status.setVisibility(View.GONE);
                dot.setVisibility(View.GONE);
            }
            row.setOnClickListener(v -> open.run());
            list.addView(row);
        }
    }
}
