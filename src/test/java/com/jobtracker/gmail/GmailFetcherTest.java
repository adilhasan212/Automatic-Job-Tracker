package com.jobtracker.gmail;

import com.google.api.client.http.LowLevelHttpRequest;
import com.google.api.client.http.LowLevelHttpResponse;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.testing.http.MockHttpTransport;
import com.google.api.client.testing.http.MockLowLevelHttpRequest;
import com.google.api.client.testing.http.MockLowLevelHttpResponse;
import com.google.api.services.gmail.Gmail;
import org.junit.jupiter.api.Test;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the fetcher against fake Gmail HTTP responses: no network, no Google account. */
class GmailFetcherTest {

    private final List<String> requestedUrls = new ArrayList<>();

    @Test
    void followsPagesAndReadsEveryMessage() throws Exception {
        Gmail gmail = fakeGmail();
        GmailFetcher fetcher = new GmailFetcher(null, null, null, null);

        GmailFetcher.FetchResult result = fetcher.fetch(gmail, 30, 100);

        assertThat(result.emails()).extracting(FetchedEmail::gmailMessageId).containsExactly("a", "b", "c");
        assertThat(result.emails()).extracting(FetchedEmail::subject)
                .containsExactly("Subject a", "Subject b", "Subject c");
        assertThat(result.capped()).isFalse();
        assertThat(result.lookbackDays()).isEqualTo(30);

        String firstList = URLDecoder.decode(requestedUrls.get(0), StandardCharsets.UTF_8);
        assertThat(firstList).contains("q=newer_than:30d");
        assertThat(requestedUrls).anyMatch(u -> u.contains("format=full"));
    }

    @Test
    void stopsAtTheMaxMessagesLimit() throws Exception {
        GmailFetcher.FetchResult result = new GmailFetcher(null, null, null, null).fetch(fakeGmail(), 30, 2);

        assertThat(result.emails()).hasSize(2);
        assertThat(result.capped()).isTrue();
        // Didn't bother asking for the second page.
        assertThat(requestedUrls).noneMatch(u -> u.contains("pageToken=page2"));
    }

    /** Page 1 lists a and b, page 2 lists c. Each message has a subject and a plain-text body. */
    private Gmail fakeGmail() {
        MockHttpTransport transport = new MockHttpTransport() {
            @Override
            public LowLevelHttpRequest buildRequest(String method, String url) {
                requestedUrls.add(url);
                return new MockLowLevelHttpRequest(url) {
                    @Override
                    public LowLevelHttpResponse execute() {
                        return json(responseFor(url));
                    }
                };
            }
        };
        return new Gmail.Builder(transport, GsonFactory.getDefaultInstance(), null)
                .setApplicationName("test")
                .build();
    }

    private static String responseFor(String url) {
        String path = url.split("\\?")[0];
        if (path.endsWith("/messages")) {
            if (url.contains("pageToken=page2")) {
                return "{\"messages\":[{\"id\":\"c\"}]}";
            }
            return "{\"messages\":[{\"id\":\"a\"},{\"id\":\"b\"}],\"nextPageToken\":\"page2\"}";
        }
        String id = path.substring(path.lastIndexOf('/') + 1);
        String body = Base64.getUrlEncoder().encodeToString(("Body " + id).getBytes(StandardCharsets.UTF_8));
        return """
                {"id":"%s","internalDate":"1765000000000","payload":{"mimeType":"text/plain","filename":"",
                 "headers":[{"name":"From","value":"x@example.com"},{"name":"Subject","value":"Subject %s"}],
                 "body":{"data":"%s"}}}
                """.formatted(id, id, body);
    }

    private static MockLowLevelHttpResponse json(String content) {
        return new MockLowLevelHttpResponse()
                .setStatusCode(200)
                .setContentType("application/json")
                .setContent(content);
    }
}
