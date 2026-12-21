package com.jobtracker.gmail;

public enum GmailStatus {
    /** No credentials.json yet, so we can't talk to Google at all. */
    NOT_CONFIGURED,
    /** Credentials are there, but nobody has signed in (or the sign-in expired). */
    NOT_CONNECTED,
    /** We hold a token and can read the mailbox. */
    CONNECTED
}
