package com.velqis.launcher.allapps.search;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.TextView;

import com.velqis.launcher.R;

/** Binds a contact search result row and wires up its quick actions. */
public final class ContactRowBinder {

    private static final int REQUEST_READ_CONTACTS = 7701;

    private ContactRowBinder() { }

    public static void bind(View row, ContactSearchResult contact) {
        Context context = row.getContext();
        TextView avatar = row.findViewById(R.id.contact_avatar);
        TextView name = row.findViewById(R.id.contact_name);
        TextView number = row.findViewById(R.id.contact_number);
        View chips = row.findViewById(R.id.contact_chips);
        applyTheme(row, name, number);

        if (contact.isPermissionPrompt()) {
            avatar.setText("+");
            name.setText(R.string.contact_search_permission_title);
            number.setText(R.string.contact_search_permission_subtitle);
            chips.setVisibility(View.GONE);
            row.setOnClickListener(v -> {
                Activity activity = findActivity(v.getContext());
                if (activity != null) {
                    activity.requestPermissions(
                            new String[]{Manifest.permission.READ_CONTACTS},
                            REQUEST_READ_CONTACTS);
                }
            });
            return;
        }

        row.setOnClickListener(null);
        row.setClickable(false);
        avatar.setText(initialOf(contact.name));
        name.setText("./" + contact.name.toLowerCase().replace(' ', '-'));
        number.setText(contact.number);
        chips.setVisibility(View.VISIBLE);

        View whatsapp = row.findViewById(R.id.contact_chip_whatsapp);
        boolean canWhatsapp = contact.whatsappNumber != null && context.getPackageManager()
                .getLaunchIntentForPackage(ContactSearcher.WHATSAPP_PACKAGE) != null;
        whatsapp.setVisibility(canWhatsapp ? View.VISIBLE : View.GONE);
        whatsapp.setOnClickListener(v -> start(v.getContext(), whatsappIntent(contact)));
        row.findViewById(R.id.contact_chip_call).setOnClickListener(v -> start(v.getContext(),
                new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", contact.number, null))));
        row.findViewById(R.id.contact_chip_sms).setOnClickListener(v -> start(v.getContext(),
                new Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", contact.number, null))));
    }

    private static void applyTheme(View row, TextView name, TextView number) {
        Context c = row.getContext();
        row.setBackground(com.velqis.launcher.terminal.TerminalTheme.box(c, 6));
        name.setTextColor(com.velqis.launcher.terminal.TerminalTheme.accent(c));
        name.setTypeface(com.velqis.launcher.terminal.TerminalTheme.font(c));
        number.setTypeface(com.velqis.launcher.terminal.TerminalTheme.font(c));
        number.setTextColor(com.velqis.launcher.terminal.TerminalTheme.text(c) & 0xBBFFFFFF);
        int[] ids = {R.id.contact_chip_whatsapp, R.id.contact_chip_call, R.id.contact_chip_sms};
        for (int id : ids) {
            TextView chip = row.findViewById(id);
            chip.setBackground(com.velqis.launcher.terminal.TerminalTheme.box(c, 6));
            chip.setTextColor(com.velqis.launcher.terminal.TerminalTheme.accent(c));
            chip.setTypeface(com.velqis.launcher.terminal.TerminalTheme.font(c));
        }
    }

    private static Intent whatsappIntent(ContactSearchResult contact) {
        // wa.me with the full international number opens the chat with this contact directly.
        Intent intent = new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://wa.me/" + contact.whatsappNumber));
        intent.setPackage(ContactSearcher.WHATSAPP_PACKAGE);
        return intent;
    }

    private static void start(Context context, Intent intent) {
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            // Target app missing or refused the intent; nothing sensible to show here.
        }
    }

    private static String initialOf(String name) {
        if (name == null || name.isEmpty()) {
            return "?";
        }
        return name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase();
    }

    private static Activity findActivity(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity activity) {
                return activity;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }
}
