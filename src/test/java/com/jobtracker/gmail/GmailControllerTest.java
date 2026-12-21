package com.jobtracker.gmail;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GmailController.class)
class GmailControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    GmailAuthService auth;

    @MockitoBean
    GmailFetcher fetcher;

    @TestConfiguration
    static class Props {
        @Bean
        GmailProperties gmailProperties() {
            return new GmailProperties("credentials.json", "tokens",
                    "http://localhost:8080/api/gmail/oauth/callback", "http://localhost:3000", 30, 2000);
        }
    }

    @Test
    void reportsStatus() throws Exception {
        when(auth.status()).thenReturn(GmailStatus.NOT_CONNECTED);
        mvc.perform(get("/api/gmail/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NOT_CONNECTED"))
                .andExpect(jsonPath("$.lookbackDays").value(30));
    }

    @Test
    void connectRedirectsToGoogle() throws Exception {
        when(auth.isConfigured()).thenReturn(true);
        when(auth.authorizationUrl()).thenReturn("https://accounts.google.com/o/oauth2/auth?x=1");
        mvc.perform(get("/api/gmail/connect"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://accounts.google.com/o/oauth2/auth?x=1"));
    }

    @Test
    void connectWithoutCredentialsGoesBackToUi() throws Exception {
        when(auth.isConfigured()).thenReturn(false);
        mvc.perform(get("/api/gmail/connect"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "http://localhost:3000?gmail=not-configured"));
        verify(auth, never()).authorizationUrl();
    }

    @Test
    void successfulCallbackStoresTokenAndReturnsToUi() throws Exception {
        mvc.perform(get("/api/gmail/oauth/callback").param("code", "abc").param("state", "s1"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "http://localhost:3000?gmail=connected"));
        verify(auth).completeAuthorization("abc", "s1");
    }

    @Test
    void cancelledSignInIsReported() throws Exception {
        mvc.perform(get("/api/gmail/oauth/callback").param("error", "access_denied"))
                .andExpect(header().string("Location", "http://localhost:3000?gmail=denied"));
        verify(auth, never()).completeAuthorization(any(), any());
    }

    @Test
    void badStateIsReportedAsError() throws Exception {
        doThrow(new IllegalStateException("bad state")).when(auth).completeAuthorization("abc", "forged");
        mvc.perform(get("/api/gmail/oauth/callback").param("code", "abc").param("state", "forged"))
                .andExpect(header().string("Location", "http://localhost:3000?gmail=error"));
    }

    @Test
    void testFetchReturnsOnlyCounts() throws Exception {
        FetchedEmail email = new FetchedEmail("id-1", "Private Sender", "Private subject", Instant.EPOCH, "private body");
        when(fetcher.fetchRecent()).thenReturn(new GmailFetcher.FetchResult(List.of(email, email), 30, false));

        mvc.perform(post("/api/gmail/test-fetch"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fetched").value(2))
                .andExpect(jsonPath("$.lookbackDays").value(30))
                .andExpect(jsonPath("$.capped").value(false))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Private"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("id-1"))));
    }

    @Test
    void testFetchWhenNotConnectedIsConflict() throws Exception {
        when(fetcher.fetchRecent()).thenThrow(new GmailNotConnectedException("Gmail isn't connected. Connect it first."));
        mvc.perform(post("/api/gmail/test-fetch"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Gmail isn't connected. Connect it first."));
    }

    @Test
    void disconnectForgetsToken() throws Exception {
        mvc.perform(post("/api/gmail/disconnect")).andExpect(status().isNoContent());
        verify(auth).disconnect();
    }
}
