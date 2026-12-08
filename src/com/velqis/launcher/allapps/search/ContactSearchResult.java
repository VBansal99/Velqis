package com.velqis.launcher.allapps.search;

import java.util.Objects;

/** A contact matched by the all-apps search, with the info needed for quick actions. */
public final class ContactSearchResult {

    /** Placeholder row asking the user to grant contacts access. */
    public static final ContactSearchResult PERMISSION_PROMPT =
            new ContactSearchResult(-1, "", "", null);

    public final long contactId;
    public final String name;
    public final String number;
    /** Full international number (digits only) to open a WhatsApp chat, or null if unknown. */
    public final String whatsappNumber;

    public ContactSearchResult(long contactId, String name, String number,
            String whatsappNumber) {
        this.contactId = contactId;
        this.name = name;
        this.number = number;
        this.whatsappNumber = whatsappNumber;
    }

    public boolean isPermissionPrompt() {
        return contactId == -1;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof ContactSearchResult other)) {
            return false;
        }
        return contactId == other.contactId && Objects.equals(number, other.number)
                && Objects.equals(whatsappNumber, other.whatsappNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(contactId, number, whatsappNumber);
    }
}
