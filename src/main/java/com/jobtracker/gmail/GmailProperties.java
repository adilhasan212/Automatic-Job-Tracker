package com.jobtracker.gmail;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings under {@code gmail:} in application.yml. */
@ConfigurationProperties(prefix = "gmail")
public record GmailProperties(
        String credentialsFile,
        String tokensDir,
        String redirectUri,
        String frontendUrl,
        int lookbackDays,
        int maxMessages
) {
}
