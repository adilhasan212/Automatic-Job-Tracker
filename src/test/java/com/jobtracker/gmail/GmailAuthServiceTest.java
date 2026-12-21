package com.jobtracker.gmail;

import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GmailAuthServiceTest {

    @TempDir
    Path dir;

    private static final String REDIRECT = "http://localhost:8080/api/gmail/oauth/callback";

    private GmailAuthService service(Path credentials, Clock clock) {
        GmailProperties props = new GmailProperties(
                credentials.toString(), dir.resolve("tokens").toString(), REDIRECT, "http://localhost:3000", 30, 2000);
        return new GmailAuthService(props, new NetHttpTransport(), GsonFactory.getDefaultInstance(), clock);
    }

    private Path writeCredentials() throws Exception {
        Path file = dir.resolve("credentials.json");
        Files.writeString(file, """
                {"web":{"client_id":"test-client.apps.googleusercontent.com","client_secret":"test-secret",
                 "auth_uri":"https://accounts.google.com/o/oauth2/auth","token_uri":"https://oauth2.googleapis.com/token",
                 "redirect_uris":["%s"]}}
                """.formatted(REDIRECT));
        return file;
    }

    @Test
    void notConfiguredWithoutCredentialsFile() {
        GmailAuthService s = service(dir.resolve("missing.json"), Clock.systemUTC());
        assertThat(s.status()).isEqualTo(GmailStatus.NOT_CONFIGURED);
        assertThatThrownBy(s::credential).isInstanceOf(GmailNotConnectedException.class);
    }

    @Test
    void notConnectedUntilSignedIn() throws Exception {
        GmailAuthService s = service(writeCredentials(), Clock.systemUTC());
        assertThat(s.status()).isEqualTo(GmailStatus.NOT_CONNECTED);
        assertThatThrownBy(s::credential).isInstanceOf(GmailNotConnectedException.class);
    }

    @Test
    void signInUrlAsksForReadOnlyOfflineAccess() throws Exception {
        String url = service(writeCredentials(), Clock.systemUTC()).authorizationUrl();
        Map<String, String> q = query(url);

        assertThat(url).startsWith("https://accounts.google.com/o/oauth2/auth");
        assertThat(q.get("scope")).isEqualTo("https://www.googleapis.com/auth/gmail.readonly");
        assertThat(q.get("access_type")).isEqualTo("offline");
        assertThat(q.get("prompt")).isEqualTo("consent");
        assertThat(q.get("redirect_uri")).isEqualTo(REDIRECT);
        assertThat(q.get("client_id")).isEqualTo("test-client.apps.googleusercontent.com");
        assertThat(q.get("state")).isNotBlank();
    }

    @Test
    void stateCanBeUsedOnlyOnce() throws Exception {
        GmailAuthService s = service(writeCredentials(), Clock.systemUTC());
        String state = query(s.authorizationUrl()).get("state");

        assertThat(s.consumeState(state)).isTrue();
        assertThat(s.consumeState(state)).isFalse();
        assertThat(s.consumeState("made-up")).isFalse();
        assertThat(s.consumeState(null)).isFalse();
    }

    @Test
    void stateExpiresAfterTenMinutes() throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-01T10:00:00Z"));
        GmailAuthService s = service(writeCredentials(), clock);
        String state = query(s.authorizationUrl()).get("state");

        clock.advance(Duration.ofMinutes(11));
        assertThat(s.consumeState(state)).isFalse();
    }

    @Test
    void callbackWithUnknownStateIsRejectedBeforeContactingGoogle() throws Exception {
        GmailAuthService s = service(writeCredentials(), Clock.systemUTC());
        assertThatThrownBy(() -> s.completeAuthorization("some-code", "forged-state"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(s.status()).isEqualTo(GmailStatus.NOT_CONNECTED);
    }

    private static Map<String, String> query(String url) {
        var params = UriComponentsBuilder.fromUriString(url).build().getQueryParams().toSingleValueMap();
        params.replaceAll((k, v) -> URLDecoder.decode(v, StandardCharsets.UTF_8));
        return params;
    }

    static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }
}
