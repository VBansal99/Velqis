package com.velqis.launcher.terminal;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.velqis.launcher.R;
import com.velqis.launcher.model.data.AppInfo;

import java.util.List;
import java.util.Locale;

/**
 * Terminal home: command output on top, then telemetry bars, quick scripts, recent processes and
 * the installed binaries as text. Shown under the prompt while it is empty.
 */
public final class TerminalConsoleView extends ScrollView {

    /** What the dashboard can ask the launcher to do. */
    public interface Host {
        void run(String command);

        void launch(AppInfo app);

        List<AppInfo> recent();
    }

    private final float mD;
    private final Typeface mMono;
    private final TextView mText;
    private final LinearLayout mDash;
    private final SpannableStringBuilder mLog = new SpannableStringBuilder();

    public TerminalConsoleView(Context context) {
        super(context);
        mD = context.getResources().getDisplayMetrics().density;
        mMono = com.velqis.launcher.terminal.TerminalTheme.font(context);
        setBackgroundColor(com.velqis.launcher.terminal.TerminalTheme.bg(context));
        setVerticalScrollBarEnabled(false);
        // The overlay disables child clipping, so clip to our own bounds.
        setOutlineProvider(android.view.ViewOutlineProvider.BOUNDS);
        setClipToOutline(true);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(px(16), px(4), px(16), px(48));

        mText = new TextView(context);
        mText.setTypeface(mMono);
        mText.setTextSize(12.5f);
        mText.setLineSpacing(px(2), 1f);
        mText.setTextColor(com.velqis.launcher.terminal.TerminalTheme.text(context));
        root.addView(mText, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        mDash = new LinearLayout(context);
        mDash.setOrientation(LinearLayout.VERTICAL);
        root.addView(mDash, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private int px(float dp) {
        return Math.round(dp * mD);
    }

    public void clear() {
        mLog.clear();
        mText.setText(mLog);
    }

    public boolean isEmpty() {
        return mLog.length() == 0;
    }

    public void printCommand(String command) {
        append(TerminalEngine.PROMPT + command, com.velqis.launcher.terminal.TerminalTheme.accent(getContext()), true);
    }

    public void printLines(List<String> lines) {
        for (String line : lines) {
            int color = line.contains("unavailable") || line.contains("not found")
                    || line.contains("no match")
                    ? com.velqis.launcher.terminal.TerminalTheme.warn(getContext())
                    : com.velqis.launcher.terminal.TerminalTheme.text(getContext());
            append(line, color, false);
        }
    }

    private void append(String line, int color, boolean bold) {
        int start = mLog.length();
        mLog.append(line).append('\n');
        mLog.setSpan(new ForegroundColorSpan(color), start, mLog.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (bold) {
            mLog.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), start, mLog.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        mText.setText(mLog);
        // Output is on top of the dashboard, so show it.
        post(() -> smoothScrollTo(0, 0));
    }

    /** Rebuilds telemetry, scripts, processes and binaries with fresh data. */
    public void bindDashboard(TerminalEngine engine, Host host) {
        final Context c = getContext();
        final int keepScroll = getScrollY();
        mDash.removeAllViews();

        // ---- focus status (timer or schedule)
        if (FocusGuard.focusActive(c)) {
            long ms = FocusGuard.timerRemainingMs(c);
            String st = ms > 0 ? String.format(java.util.Locale.US, "pomo %02d:%02d left",
                    ms / 60000, (ms / 1000) % 60) : "work hours " + FocusGuard.schedule(c);
            TextView f = cell("[ FOCUS ON ]  " + st, 12f);
            f.setTextColor(TerminalTheme.accent(c));
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            flp.bottomMargin = px(8);
            mDash.addView(f, flp);
        }

        // ---- ./downloads (live, only while something is downloading)
        mDownloads = new LinearLayout(c);
        mDownloads.setOrientation(LinearLayout.VERTICAL);
        mDash.addView(mDownloads, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        updateDownloads();

        // ---- telemetry bars
        LinearLayout card = card();
        card.addView(barRow("RAM_USED", SystemInfo.ramUsedPercent(c)));
        card.addView(barRow(SystemInfo.isCharging(c) ? "PWR_CELL ⚡" : "PWR_CELL", SystemInfo.batteryPercent(c)));
        card.addView(barRow("DISK_USED", SystemInfo.storageUsedPercent()));
        addSpaced(card, 14);

        // ---- ./scripts
        addSpaced(title("./scripts", "chmod +x"), 12);
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(c);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        for (String s : new String[] {"./mic", "./focus.sh", "./shield.sh", "./studio.sh", "./recon.sh",
                "./autoclear.sh"}) {
            TextView chip = cell(s, 12f);
            chip.setOnClickListener(v -> host.run(s));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = px(8);
            chips.addView(chip, lp);
        }
        hs.addView(chips);
        mDash.addView(hs, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- ./themes and ./fonts: collapsed by default, tap the arrow to open
        LinearLayout themesBody = expandable("./themes", sThemesOpen, o -> sThemesOpen = o);
        HorizontalScrollView ths = new HorizontalScrollView(c);
        ths.setHorizontalScrollBarEnabled(false);
        LinearLayout themeRow = new LinearLayout(c);
        String curTheme = com.velqis.launcher.terminal.TerminalTheme.current(c).id;
        for (com.velqis.launcher.terminal.TerminalTheme.Palette p : com.velqis.launcher.terminal.TerminalTheme.THEMES) {
            TextView chip = cell((p.id.equals(curTheme) ? "> " : "") + p.id, 12f);
            chip.setTextColor(p.accent);
            android.graphics.drawable.GradientDrawable g =
                    new android.graphics.drawable.GradientDrawable();
            g.setColor(p.bg);
            g.setStroke(px(p.id.equals(curTheme) ? 2 : 1), p.accent);
            g.setCornerRadius(px(4));
            chip.setBackground(g);
            chip.setOnClickListener(v -> host.run("theme " + p.id));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.rightMargin = px(8);
            themeRow.addView(chip, tlp);
        }
        ths.addView(themeRow);
        themesBody.addView(ths, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout fontsBody = expandable("./fonts", sFontsOpen, o -> sFontsOpen = o);
        HorizontalScrollView fhs = new HorizontalScrollView(c);
        fhs.setHorizontalScrollBarEnabled(false);
        LinearLayout fontRow = new LinearLayout(c);
        String curFont = com.velqis.launcher.terminal.TerminalTheme.fontId(c);
        for (String f : com.velqis.launcher.terminal.TerminalTheme.FONTS) {
            TextView chip = cell((f.equals(curFont) ? "> " : "") + f, 12f);
            chip.setOnClickListener(v -> host.run("font " + f));
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            flp.rightMargin = px(8);
            fontRow.addView(chip, flp);
        }
        fhs.addView(fontRow);
        fontsBody.addView(fhs, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- ps aux --top
        List<AppInfo> recent = host.recent();
        addSpaced(title("ps aux --top", recent.size() + " PIDs"), 12);
        LinearLayout ps = card();
        if (recent.isEmpty()) {
            ps.addView(row("no history yet", "IDLE", com.velqis.launcher.terminal.TerminalTheme.dim(c), null));
        }
        int pid = 1042;
        for (AppInfo a : recent) {
            final AppInfo app = a;
            ps.addView(row(pid + " · " + name(a), "RUN", com.velqis.launcher.terminal.TerminalTheme.accent(c),
                    v -> host.launch(app)));
            pid += 1156;
        }
        mDash.addView(ps);

        // ---- /usr/bin/apps
        List<AppInfo> all = engine.allSorted();
        addSpaced(title("/usr/bin/apps", all.size() + " BINS"), 12);
        LinearLayout rowLayout = null;
        for (int i = 0; i < all.size(); i++) {
            if (i % 3 == 0) {
                rowLayout = new LinearLayout(c);
                rowLayout.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = px(8);
                mDash.addView(rowLayout, rlp);
            }
            final AppInfo app = all.get(i);
            TextView t = cell("./" + name(app), 12f);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setOnClickListener(v -> host.launch(app));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i % 3 != 2) {
                lp.rightMargin = px(8);
            }
            rowLayout.addView(t, lp);
        }
        if (keepScroll > 0) {
            post(() -> scrollTo(0, keepScroll));
        }
        // pad the last row so cells keep their width
        if (rowLayout != null) {
            for (int k = all.size() % 3; k != 0 && k < 3; k++) {
                View filler = new View(c);
                rowLayout.addView(filler, new LinearLayout.LayoutParams(0, 1, 1f));
            }
        }
    }

    private static String name(AppInfo a) {
        return String.valueOf(a.title).toLowerCase(Locale.ROOT).replace(' ', '-');
    }

    private void addSpaced(View v, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = px(topDp);
        mDash.addView(v, lp);
    }

    private LinearLayout mDownloads;

    /** Redraws the downloads block in place (no full dashboard rebuild, scroll is kept). */
    public void updateDownloads() {
        if (mDownloads == null) {
            return;
        }
        final Context c = getContext();
        mDownloads.removeAllViews();
        java.util.List<DownloadWatcher.Item> list = DownloadWatcher.active();
        if (!DownloadWatcher.isEnabled(c)) {
            TextView hint = cell("[ ./enable-downloads ]  tap to show download progress here", 12f);
            hint.setTextColor(com.velqis.launcher.terminal.TerminalTheme.accent(c));
            hint.setOnClickListener(v -> {
                try {
                    DownloadWatcher.openAccessSettings(c);
                } catch (RuntimeException e) {
                    // Settings screen not available on this device.
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = px(6);
            mDownloads.addView(hint, lp);
            return;
        }
        if (list.isEmpty()) {
            return;
        }
        mDownloads.addView(title("./downloads", list.size() + " active"));
        LinearLayout box = card();
        for (DownloadWatcher.Item it : list) {
            String app = it.app.toUpperCase(java.util.Locale.ROOT);
            if (app.length() > 11) {
                app = app.substring(0, 10) + "…";
            }
            box.addView(barRow("↓ " + app, it.percent));
            if (!it.title.isEmpty()) {
                String t = it.title.length() > 38 ? it.title.substring(0, 37) + "…" : it.title;
                TextView sub = new TextView(getContext());
                sub.setTypeface(mMono);
                sub.setTextSize(11f);
                sub.setAlpha(0.7f);
                sub.setSingleLine(true);
                sub.setTextColor(TerminalTheme.text(getContext()));
                sub.setText("  " + t);
                box.addView(sub);
            }
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = px(8);
        lp.bottomMargin = px(12);
        mDownloads.addView(box, lp);
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(getContext());
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(com.velqis.launcher.terminal.TerminalTheme.box(getContext(), 4));
        l.setPadding(px(12), px(10), px(12), px(10));
        return l;
    }

    private TextView title(String left, String right) {
        // returned view is added by the caller through addSpaced; build as one line
        TextView t = new TextView(getContext());
        t.setTypeface(mMono);
        t.setTextSize(12f);
        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.append(left);
        sb.setSpan(new ForegroundColorSpan(com.velqis.launcher.terminal.TerminalTheme.accent(getContext())), 0,
                sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), 0, sb.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        int s = sb.length();
        sb.append("   ").append(right);
        sb.setSpan(new ForegroundColorSpan(com.velqis.launcher.terminal.TerminalTheme.dim(getContext())), s,
                sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        t.setText(sb);
        t.setPadding(0, 0, 0, px(6));
        return t;
    }

    private static boolean sThemesOpen = false;
    private static boolean sFontsOpen = false;

    /** A section header with an arrow; its body is only shown after tapping it. */
    private LinearLayout expandable(String name, boolean open,
            java.util.function.Consumer<Boolean> save) {
        final TextView head = title(arrow(open) + name, open ? "tap to apply" : "tap to open");
        addSpaced(head, 12);
        final LinearLayout body = new LinearLayout(getContext());
        body.setOrientation(LinearLayout.VERTICAL);
        body.setVisibility(open ? VISIBLE : GONE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = px(8);
        mDash.addView(body, lp);
        head.setOnClickListener(v -> {
            boolean now = body.getVisibility() != VISIBLE;
            body.setVisibility(now ? VISIBLE : GONE);
            save.accept(now);
            head.setText(title(arrow(now) + name, now ? "tap to apply" : "tap to open")
                    .getText());
        });
        return body;
    }

    private static String arrow(boolean open) {
        return open ? "▾ " : "▸ ";
    }

    private TextView cell(String label, float sp) {
        TextView t = new TextView(getContext());
        t.setTypeface(mMono);
        t.setTextSize(sp);
        t.setSingleLine(true);
        t.setTextColor(com.velqis.launcher.terminal.TerminalTheme.text(getContext()));
        t.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        t.setBackground(com.velqis.launcher.terminal.TerminalTheme.box(getContext(), 4));
        t.setPadding(px(12), px(11), px(12), px(11));
        t.setText(label);
        return t;
    }

    private View row(String left, String right, int rightColor, View.OnClickListener click) {
        LinearLayout r = new LinearLayout(getContext());
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setPadding(0, px(5), 0, px(5));
        TextView l = new TextView(getContext());
        l.setTypeface(mMono);
        l.setTextSize(12f);
        l.setTextColor(com.velqis.launcher.terminal.TerminalTheme.text(getContext()));
        l.setText(left);
        TextView rt = new TextView(getContext());
        rt.setTypeface(mMono);
        rt.setTextSize(12f);
        rt.setTextColor(rightColor);
        rt.setText(right);
        r.addView(l, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(rt);
        if (click != null) {
            r.setOnClickListener(click);
        }
        return r;
    }

    private View barRow(String label, int pct) {
        final Context c = getContext();
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setPadding(0, px(3), 0, px(3));
        TextView l = new TextView(c);
        l.setTypeface(mMono);
        l.setTextSize(12f);
        l.setTextColor(com.velqis.launcher.terminal.TerminalTheme.accent(c));
        l.setText(label);
        TextView v = new TextView(c);
        v.setTypeface(mMono);
        v.setTextSize(12f);
        v.setGravity(Gravity.END);
        boolean warn = (pct >= 85 && !label.startsWith("↓")) || (label.startsWith("PWR_CELL") && pct >= 0 && pct <= 15);
        v.setTextColor(warn ? com.velqis.launcher.terminal.TerminalTheme.warn(c) : com.velqis.launcher.terminal.TerminalTheme.accent(c));
        if (pct < 0) {
            v.setText("[unavailable]");
        } else {
            int filled = Math.round(pct / 10f);
            StringBuilder b = new StringBuilder("[");
            for (int i = 0; i < 10; i++) {
                b.append(i < filled ? '█' : '░');
            }
            v.setText(b.append("] ").append(pct).append('%'));
        }
        r.addView(l, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(v);
        return r;
    }
}
