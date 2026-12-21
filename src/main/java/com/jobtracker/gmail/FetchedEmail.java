package com.jobtracker.gmail;

import java.time.Instant;

/**
 * One email as read from Gmail, held in memory only.
 *
 * Most emails will turn out not to be job-related, and those must never be saved or logged.
 * So toString() deliberately prints nothing from the email: if one ends up in a log line
 * or an exception message by accident, nothing about it leaks.
 */
public record FetchedEmail(
        String gmailMessageId,
        String sender,
        String subject,
        Instant receivedAt,
        String body
) {
    @Override
    public String toString() {
        return "FetchedEmail[redacted]";
    }
}
