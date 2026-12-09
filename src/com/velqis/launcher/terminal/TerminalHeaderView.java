package com.velqis.launcher.terminal;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.widget.TextView;

import com.velqis.launcher.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Slim status line at the top of the home screen: identity, clock, network and battery. */
public final class TerminalHeaderView extends TextView {

    private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refresh();
        }
    };

    public TerminalHeaderView(Context context) {
        super(context);
        setTypeface(com.velqis.launcher.terminal.TerminalTheme.font(context));
        setTextSize(12f);
        setSingleLine(true);
        final float d = context.getResources().getDisplayMetrics().density;
        setPadding(Math.round(14 * d), Math.round(6 * d), Math.round(14 * d), Math.round(6 * d));
        setBackground(com.velqis.launcher.terminal.TerminalTheme.box(context, 4));
        refresh();
    }

    public void refresh() {
        final Context c = getContext();
        final int green = com.velqis.launcher.terminal.TerminalTheme.accent(c);
        final int amber = com.velqis.launcher.terminal.TerminalTheme.warn(c);
        final int text = com.velqis.launcher.terminal.TerminalTheme.text(c);
        String time = new SimpleDateFormat("HH:mm  EEE d MMM", Locale.getDefault())
                .format(new Date());
        int pct = SystemInfo.batteryPercent(c);
        String right = time + "  " + SystemInfo.networkShort(c) + "  "
                + (pct < 0 ? "--" : pct + "%" + (SystemInfo.isCharging(c) ? " ⚡" : ""));
        SpannableStringBuilder sb = new SpannableStringBuilder();
        sb.append("root@velqis:~#");
        sb.setSpan(new ForegroundColorSpan(green), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new StyleSpan(Typeface.BOLD), 0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        int start = sb.length();
        sb.append("  ").append(right);
        sb.setSpan(new ForegroundColorSpan(pct >= 0 && pct <= 15 ? amber : text), start,
                sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        setText(sb);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_BATTERY_CHANGED);
        f.addAction(android.net.ConnectivityManager.CONNECTIVITY_ACTION);
        getContext().registerReceiver(mReceiver, f);
        refresh();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        try {
            getContext().unregisterReceiver(mReceiver);
        } catch (IllegalArgumentException ignored) {
            // not registered
        }
    }
}
