package com.jobtracker.application;

/**
 * Status of a job application.
 *
 * The declaration order matters: APPLIED -> INTERVIEW -> OFFER is the forward path.
 * REJECTED and UNKNOWN sit outside that path and are handled separately when
 * status updates are applied (phase 3).
 */
public enum ApplicationStatus {
    UNKNOWN,
    APPLIED,
    INTERVIEW,
    OFFER,
    REJECTED
}
