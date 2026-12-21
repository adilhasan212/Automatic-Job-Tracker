package com.jobtracker.gmail;

import com.google.api.services.gmail.model.Message;
import com.google.api.services.gmail.model.MessagePart;
import com.google.api.services.gmail.model.MessagePartHeader;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Turns Gmail's message format into a {@link FetchedEmail}. No network, so it's easy to test. */
final class GmailMessageParser {

    private GmailMessageParser() {
    }

    static FetchedEmail parse(Message message) {
        MessagePart payload = message.getPayload();
        String sender = header(payload, "From").orElse("");
        String subject = header(payload, "Subject").orElse("");
        Instant receivedAt = message.getInternalDate() != null
                ? Instant.ofEpochMilli(message.getInternalDate())
                : Instant.EPOCH;

        String body = findPart(payload, "text/plain")
                .map(GmailMessageParser::decode)
                .filter(text -> !text.isBlank())
                .or(() -> findPart(payload, "text/html").map(GmailMessageParser::decode).map(GmailMessageParser::htmlToText))
                .orElse("");

        return new FetchedEmail(message.getId(), sender, subject, receivedAt, body.strip());
    }

    static Optional<String> header(MessagePart part, String name) {
        if (part == null || part.getHeaders() == null) {
            return Optional.empty();
        }
        return part.getHeaders().stream()
                .filter(h -> name.equalsIgnoreCase(h.getName()))
                .map(MessagePartHeader::getValue)
                .findFirst();
    }

    /** Depth-first search for the first part of this type that is not an attachment. */
    private static Optional<MessagePart> findPart(MessagePart part, String mimeType) {
        if (part == null) {
            return Optional.empty();
        }
        boolean isAttachment = part.getFilename() != null && !part.getFilename().isEmpty();
        if (!isAttachment && mimeType.equalsIgnoreCase(part.getMimeType())
                && part.getBody() != null && part.getBody().getData() != null) {
            return Optional.of(part);
        }
        List<MessagePart> children = part.getParts();
        if (children != null) {
            for (MessagePart child : children) {
                Optional<MessagePart> found = findPart(child, mimeType);
                if (found.isPresent()) {
                    return found;
                }
            }
        }
        return Optional.empty();
    }

    private static String decode(MessagePart part) {
        byte[] bytes = part.getBody().decodeData();
        return bytes == null ? "" : new String(bytes, StandardCharsets.UTF_8);
    }

    /** Good enough to search for phrases; not meant for display. */
    static String htmlToText(String html) {
        return html
                .replaceAll("(?is)<(script|style|head)[^>]*>.*?</\\1>", " ")
                .replaceAll("(?i)<br\\s*/?>|</p>|</div>|</li>|</tr>", "\n")
                .replaceAll("<[^>]+>", " ")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&rsquo;", "'")
                .replaceAll("[ \\t\\x0B\\f\\r]+", " ")
                .replaceAll(" *\\n[ \\n]*", "\n")
                .strip();
    }
}
