package com.jobtracker.gmail;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.auth.oauth2.TokenResponseException;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.auth.oauth2.GoogleTokenResponse;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.gmail.GmailScopes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles "Connect Gmail": sends you to Google's sign-in page, receives the code Google sends
 * back, and keeps the resulting token in the tokens folder so later fetches don't need you
 * to sign in again.
 *
 * Read-only scope only: this app can never send, delete or change email.
 */
@Service
public class GmailAuthService {

    private static final Logger log = LoggerFactory.getLogger(GmailAuthService.class);

    /** This is a single-user app, so there is exactly one stored credential. */
    static final String USER_KEY = "me";
    static final List<String> SCOPES = List.of(GmailScopes.GMAIL_READONLY);
    private static final Duration STATE_TTL = Duration.ofMinutes(10);

    private final GmailProperties props;
    private final HttpTransport http;
    private final JsonFactory json;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    /** One-time values that tie Google's callback to a sign-in we started (CSRF protection). */
    private final Map<String, Instant> pendingStates = new ConcurrentHashMap<>();

    private volatile GoogleAuthorizationCodeFlow flow;

    @Autowired
    public GmailAuthService(GmailProperties props, HttpTransport http, JsonFactory json) {
        this(props, http, json, Clock.systemUTC());
    }

    GmailAuthService(GmailProperties props, HttpTransport http, JsonFactory json, Clock clock) {
        this.props = props;
        this.http = http;
        this.json = json;
        this.clock = clock;
    }

    public GmailStatus status() {
        if (!isConfigured()) {
            return GmailStatus.NOT_CONFIGURED;
        }
        return storedCredential() != null ? GmailStatus.CONNECTED : GmailStatus.NOT_CONNECTED;
    }

    public boolean isConfigured() {
        return Files.isRegularFile(Path.of(props.credentialsFile()));
    }

    /** The Google sign-in URL to send the browser to. */
    public String authorizationUrl() {
        String state = newState();
        return flow().newAuthorizationUrl()
                .setRedirectUri(props.redirectUri())
                .setState(state)
                // Always show the consent screen so Google issues a refresh token every time.
                .set("prompt", "consent")
                .build();
    }

    /** Called with what Google sends back to the redirect URI. */
    public void completeAuthorization(String code, String state) {
        if (!consumeState(state)) {
            throw new IllegalStateException("Sign-in link expired or was not started here. Try connecting again.");
        }
        try {
            GoogleTokenResponse tokens = flow().newTokenRequest(code)
                    .setRedirectUri(props.redirectUri())
                    .execute();
            flow().createAndStoreCredential(tokens, USER_KEY);
            log.info("Gmail connected");
        } catch (IOException e) {
            throw new UncheckedIOException("Could not finish signing in with Google", e);
        }
    }

    /** The stored credential, or an exception if you need to (re)connect. */
    public Credential credential() {
        if (!isConfigured()) {
            throw new GmailNotConnectedException("Gmail isn't set up yet: credentials.json is missing.");
        }
        Credential credential = storedCredential();
        if (credential == null) {
            throw new GmailNotConnectedException("Gmail isn't connected. Connect it first.");
        }
        return credential;
    }

    /**
     * Google rejected our refresh token (revoked, or expired: apps in "Testing" mode get
     * tokens that last 7 days). Forget it so the UI offers "Connect" again.
     */
    public void handleRejectedToken(TokenResponseException e) {
        log.warn("Google rejected the stored Gmail token ({}); you need to connect again", e.getStatusCode());
        disconnect();
    }

    public void disconnect() {
        if (!isConfigured()) {
            return;
        }
        try {
            flow().getCredentialDataStore().delete(USER_KEY);
            log.info("Gmail disconnected");
        } catch (IOException e) {
            throw new UncheckedIOException("Could not remove the stored Gmail token", e);
        }
    }

    private Credential storedCredential() {
        try {
            Credential credential = flow().loadCredential(USER_KEY);
            if (credential == null || (credential.getRefreshToken() == null && credential.getAccessToken() == null)) {
                return null;
            }
            return credential;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the stored Gmail token", e);
        }
    }

    private String newState() {
        Instant now = clock.instant();
        pendingStates.values().removeIf(expiry -> expiry.isBefore(now));
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        pendingStates.put(state, now.plus(STATE_TTL));
        return state;
    }

    boolean consumeState(String state) {
        if (state == null) {
            return false;
        }
        Instant expiry = pendingStates.remove(state);
        return expiry != null && !expiry.isBefore(clock.instant());
    }

    private GoogleAuthorizationCodeFlow flow() {
        GoogleAuthorizationCodeFlow current = flow;
        if (current != null) {
            return current;
        }
        synchronized (this) {
            if (flow == null) {
                flow = buildFlow();
            }
            return flow;
        }
    }

    private GoogleAuthorizationCodeFlow buildFlow() {
        Path credentialsPath = Path.of(props.credentialsFile());
        try (Reader reader = Files.newBufferedReader(credentialsPath, StandardCharsets.UTF_8)) {
            GoogleClientSecrets secrets = GoogleClientSecrets.load(json, reader);
            return new GoogleAuthorizationCodeFlow.Builder(http, json, secrets, SCOPES)
                    .setDataStoreFactory(new FileDataStoreFactory(Path.of(props.tokensDir()).toFile()))
                    .setAccessType("offline")
                    .build();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + credentialsPath.toAbsolutePath(), e);
        }
    }
}
