package com.jobtracker.gmail;

import com.google.api.services.gmail.model.Message;
import com.google.api.services.gmail.model.MessagePart;
import com.google.api.services.gmail.model.MessagePartBody;
import com.google.api.services.gmail.model.MessagePartHeader;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GmailMessageParserTest {

    @Test
    void readsHeadersDateAndPlainBody() {
        Message m = message("m1", part("text/plain", "Thanks for applying to Acme!"),
                header("From", "Acme Hiring <no-reply@greenhouse.io>"),
                header("Subject", "Your application to Acme"));
        m.setInternalDate(1_765_000_000_000L);

        FetchedEmail email = GmailMessageParser.parse(m);

        assertThat(email.gmailMessageId()).isEqualTo("m1");
        assertThat(email.sender()).isEqualTo("Acme Hiring <no-reply@greenhouse.io>");
        assertThat(email.subject()).isEqualTo("Your application to Acme");
        assertThat(email.receivedAt()).isEqualTo(Instant.ofEpochMilli(1_765_000_000_000L));
        assertThat(email.body()).isEqualTo("Thanks for applying to Acme!");
    }

    @Test
    void headerNamesAreCaseInsensitive() {
        Message m = message("m2", part("text/plain", "x"), header("from", "a@b.c"), header("SUBJECT", "Hi"));
        FetchedEmail email = GmailMessageParser.parse(m);
        assertThat(email.sender()).isEqualTo("a@b.c");
        assertThat(email.subject()).isEqualTo("Hi");
    }

    @Test
    void prefersPlainTextInMultipartAlternative() {
        MessagePart alt = multipart("multipart/alternative",
                part("text/plain", "plain version"),
                part("text/html", "<p>html version</p>"));
        FetchedEmail email = GmailMessageParser.parse(message("m3", alt));
        assertThat(email.body()).isEqualTo("plain version");
    }

    @Test
    void fallsBackToHtmlWithTagsRemoved() {
        MessagePart html = part("text/html",
                "<html><head><style>p{color:red}</style></head><body><p>We&rsquo;d like to "
                        + "<b>invite you to interview</b>&nbsp;next week.</p><script>x()</script></body></html>");
        FetchedEmail email = GmailMessageParser.parse(message("m4", html));
        assertThat(email.body()).isEqualTo("We'd like to invite you to interview next week.");
    }

    @Test
    void findsBodyInNestedMultipartAndSkipsAttachments() {
        MessagePart attachment = part("text/plain", "resume text that must not be used");
        attachment.setFilename("resume.txt");
        MessagePart mixed = multipart("multipart/mixed",
                attachment,
                multipart("multipart/alternative",
                        part("text/plain", "the real message"),
                        part("text/html", "<p>the real message</p>")));
        FetchedEmail email = GmailMessageParser.parse(message("m5", mixed));
        assertThat(email.body()).isEqualTo("the real message");
    }

    @Test
    void blankPlainTextFallsBackToHtml() {
        MessagePart alt = multipart("multipart/alternative",
                part("text/plain", "   "),
                part("text/html", "<div>Unfortunately we are not moving forward</div>"));
        assertThat(GmailMessageParser.parse(message("m6", alt)).body())
                .isEqualTo("Unfortunately we are not moving forward");
    }

    @Test
    void missingHeadersAndBodyGiveEmptyStrings() {
        MessagePart empty = new MessagePart().setMimeType("multipart/mixed");
        FetchedEmail email = GmailMessageParser.parse(message("m7", empty));
        assertThat(email.sender()).isEmpty();
        assertThat(email.subject()).isEmpty();
        assertThat(email.body()).isEmpty();
        assertThat(email.receivedAt()).isEqualTo(Instant.EPOCH);
    }

    @Test
    void decodesUtf8() {
        FetchedEmail email = GmailMessageParser.parse(message("m8", part("text/plain", "Café — naïve résumé")));
        assertThat(email.body()).isEqualTo("Café — naïve résumé");
    }

    @Test
    void toStringNeverRevealsEmailContents() {
        FetchedEmail email = new FetchedEmail("id-123", "Secret Sender", "Private subject", Instant.EPOCH, "private body");
        assertThat(email.toString())
                .doesNotContain("id-123", "Secret Sender", "Private subject", "private body");
    }

    // --- helpers ---

    static Message message(String id, MessagePart payload, MessagePartHeader... headers) {
        payload.setHeaders(List.of(headers));
        return new Message().setId(id).setPayload(payload);
    }

    static MessagePart part(String mimeType, String text) {
        return new MessagePart()
                .setMimeType(mimeType)
                .setFilename("")
                .setBody(new MessagePartBody().encodeData(text.getBytes(StandardCharsets.UTF_8)));
    }

    static MessagePart multipart(String mimeType, MessagePart... parts) {
        return new MessagePart().setMimeType(mimeType).setFilename("").setParts(List.of(parts));
    }

    static MessagePartHeader header(String name, String value) {
        return new MessagePartHeader().setName(name).setValue(value);
    }
}
