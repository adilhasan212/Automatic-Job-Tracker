package com.jobtracker.gmail;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.auth.oauth2.TokenResponseException;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.ListMessagesResponse;
import com.google.api.services.gmail.model.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads recent emails from Gmail into memory. It saves nothing and logs only counts:
 * deciding what is job-related, and saving only that, happens in the next step (phase 3).
 */
@Service
public class GmailFetcher {

    private static final Logger log = LoggerFactory.getLogger(GmailFetcher.class);
    private static final String ME = "me";
    private static final long PAGE_SIZE = 500;

    private final GmailAuthService auth;
    private final GmailProperties props;
    private final HttpTransport http;
    private final JsonFactory json;

    public GmailFetcher(GmailAuthService auth, GmailProperties props, HttpTransport http, JsonFactory json) {
        this.auth = auth;
        this.props = props;
        this.http = http;
        this.json = json;
    }

    public FetchResult fetchRecent() {
        Credential credential = auth.credential();
        Gmail gmail = new Gmail.Builder(http, json, credential)
                .setApplicationName("job-tracker")
                .build();
        try {
            FetchResult result = fetch(gmail, props.lookbackDays(), props.maxMessages());
            log.info("Read {} emails from the last {} days{}", result.emails().size(), result.lookbackDays(),
                    result.capped() ? " (stopped at the max-messages limit)" : "");
            return result;
        } catch (TokenResponseException e) {
            auth.handleRejectedToken(e);
            throw new GmailNotConnectedException("Google signed this app out. Connect Gmail again.");
        } catch (IOException e) {
            throw new UncheckedIOException("Gmail request failed", e);
        }
    }

    /** Package-private so tests can pass a Gmail client backed by fake HTTP responses. */
    FetchResult fetch(Gmail gmail, int lookbackDays, int maxMessages) throws IOException {
        // Spam and Trash are left out by default.
        String query = "newer_than:" + lookbackDays + "d";
        List<FetchedEmail> emails = new ArrayList<>();
        String pageToken = null;
        boolean capped = false;

        do {
            ListMessagesResponse page = gmail.users().messages().list(ME)
                    .setQ(query)
                    .setMaxResults(PAGE_SIZE)
                    .setPageToken(pageToken)
                    .execute();

            List<Message> refs = page.getMessages() == null ? List.of() : page.getMessages();
            for (Message ref : refs) {
                if (emails.size() >= maxMessages) {
                    capped = true;
                    break;
                }
                Message full = gmail.users().messages().get(ME, ref.getId()).setFormat("full").execute();
                emails.add(GmailMessageParser.parse(full));
            }
            pageToken = page.getNextPageToken();
            // Limit reached exactly at the end of a page: there's more, but don't ask for it.
            if (!capped && pageToken != null && emails.size() >= maxMessages) {
                capped = true;
            }
        } while (pageToken != null && !capped);

        return new FetchResult(emails, lookbackDays, capped);
    }

    public record FetchResult(List<FetchedEmail> emails, int lookbackDays, boolean capped) {
    }
}
