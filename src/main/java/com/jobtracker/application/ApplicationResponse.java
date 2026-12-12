package com.jobtracker.application;

import java.time.Instant;

/** What the REST API returns, so the JPA entity is never exposed directly. */
public record ApplicationResponse(
        Long id,
        String company,
        String role,
        ApplicationStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static ApplicationResponse from(Application a) {
        return new ApplicationResponse(
                a.getId(), a.getCompany(), a.getRole(), a.getStatus(),
                a.getCreatedAt(), a.getUpdatedAt());
    }
}
