package com.velqis.launcher.allapps.search;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.provider.ContactsContract.CommonDataKinds.Phone;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Looks up contacts matching a search query. Must be called off the UI thread. */
public final class ContactSearcher {

    public static final String WHATSAPP_PACKAGE = "com.whatsapp";
    public static final String WHATSAPP_PROFILE_MIMETYPE =
            "vnd.android.cursor.item/vnd.com.whatsapp.profile";

    private static final int MAX_RESULTS = 3;
    private static final int MIN_QUERY_LENGTH = 2;

    private ContactSearcher() { }

    public static boolean hasPermission(Context context) {
        return context.checkSelfPermission(Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static List<ContactSearchResult> search(Context context, String query) {
        List<ContactSearchResult> results = new ArrayList<>();
        if (query == null || query.trim().length() < MIN_QUERY_LENGTH) {
            return results;
        }
        if (!hasPermission(context)) {
            results.add(ContactSearchResult.PERMISSION_PROMPT);
            return results;
        }
        Uri uri = Uri.withAppendedPath(Phone.CONTENT_FILTER_URI, Uri.encode(query.trim()));
        String[] projection = {Phone.CONTACT_ID, Phone.DISPLAY_NAME, Phone.NUMBER};
        Set<Long> seen = new HashSet<>();
        try (Cursor c = context.getContentResolver().query(
                uri, projection, null, null, Phone.DISPLAY_NAME + " COLLATE NOCASE ASC")) {
            while (c != null && c.moveToNext() && results.size() < MAX_RESULTS) {
                long id = c.getLong(0);
                if (!seen.add(id)) {
                    continue;
                }
                results.add(new ContactSearchResult(
                        id, c.getString(1), c.getString(2),
                        findWhatsappNumber(context, id, c.getString(2))));
            }
        } catch (RuntimeException e) {
            // Contacts provider unavailable or permission revoked mid-query: show no contacts.
        }
        return results;
    }

    /**
     * Returns the digits-only international number to open a WhatsApp chat with this contact.
     * Prefers the number WhatsApp itself synced (always includes the country code); falls back to
     * the saved number only when it is already in international (+) format.
     */
    private static String findWhatsappNumber(Context context, long contactId, String number) {
        try (Cursor c = context.getContentResolver().query(
                ContactsContract.Data.CONTENT_URI,
                new String[]{ContactsContract.Data.DATA1},
                ContactsContract.Data.CONTACT_ID + "=? AND "
                        + ContactsContract.Data.MIMETYPE + "=?",
                new String[]{String.valueOf(contactId), WHATSAPP_PROFILE_MIMETYPE},
                null)) {
            if (c != null && c.moveToFirst()) {
                String jid = c.getString(0);
                if (jid != null && jid.contains("@")) {
                    String digits = jid.substring(0, jid.indexOf('@')).replaceAll("[^0-9]", "");
                    if (!digits.isEmpty()) {
                        return digits;
                    }
                }
            }
        } catch (RuntimeException e) {
            // Ignore: fall through to the saved-number fallback.
        }
        if (number != null && number.trim().startsWith("+")) {
            return number.replaceAll("[^0-9]", "");
        }
        return null;
    }
}
