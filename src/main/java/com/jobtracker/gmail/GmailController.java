package com.jobtracker.gmail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.UncheckedIOException;
import java.net.URI;
import java.util.Map;

@RestController
@RequestMapping("/api/gmail")
public class GmailController {

    private static final Logger log = LoggerFactory.getLogger(GmailController.class);

    private final GmailAuthService auth;
    private final GmailFetcher fetcher;
    private final GmailProperties props;

    public GmailController(GmailAuthService auth, GmailFetcher fetcher, GmailProperties props) {
        this.auth = auth;
        this.fetcher = fetcher;
        this.props = props;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return Map.of("status", auth.status(), "lookbackDays", props.lookbackDays());
    }

    /** Browser navigation: sends you to Google's sign-in page. */
    @GetMapping("/connect")
    public ResponseEntity<Void> connect() {
        if (!auth.isConfigured()) {
            return redirectToFrontend("not-configured");
        }
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(auth.authorizationUrl())).build();
    }

    /** Google sends the browser here after sign-in. Must match the OAuth client's redirect URI. */
    @GetMapping("/oauth/callback")
    public ResponseEntity<Void> callback(@RequestParam(required = false) String code,
                                         @RequestParam(required = false) String state,
                                         @RequestParam(required = false) String error) {
        if (error != null) {
            // e.g. "access_denied" when you press Cancel on Google's screen.
            return redirectToFrontend("denied");
        }
        if (code == null) {
            return redirectToFrontend("error");
        }
        try {
            auth.completeAuthorization(code, state);
            return redirectToFrontend("connected");
        } catch (IllegalStateException | UncheckedIOException e) {
            log.warn("Gmail sign-in failed: {}", e.getMessage());
            return redirectToFrontend("error");
        }
    }

    @PostMapping("/disconnect")
    public ResponseEntity<Void> disconnect() {
        auth.disconnect();
        return ResponseEntity.noContent().build();
    }

    /**
     * Phase 2 check: reads the last N days of email and reports only how many it read.
     * Nothing is saved and no email content leaves this method.
     */
    @PostMapping("/test-fetch")
    public Map<String, Object> testFetch() {
        GmailFetcher.FetchResult result = fetcher.fetchRecent();
        return Map.of(
                "fetched", result.emails().size(),
                "lookbackDays", result.lookbackDays(),
                "capped", result.capped());
    }

    @ExceptionHandler(GmailNotConnectedException.class)
    ResponseEntity<Map<String, String>> notConnected(GmailNotConnectedException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(UncheckedIOException.class)
    ResponseEntity<Map<String, String>> gmailFailed(UncheckedIOException e) {
        log.warn("Gmail request failed: {}", e.getCause() != null ? e.getCause().getClass().getSimpleName() : e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of("error", "Couldn't reach Gmail. Check your connection and try again."));
    }

    private ResponseEntity<Void> redirectToFrontend(String outcome) {
        URI target = UriComponentsBuilder.fromUriString(props.frontendUrl())
                .queryParam("gmail", outcome)
                .build()
                .toUri();
        return ResponseEntity.status(HttpStatus.FOUND).location(target).build();
    }
}
