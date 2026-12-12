package com.jobtracker.email;

import com.jobtracker.application.Application;
import com.jobtracker.application.ApplicationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * A job-related Gmail message that has been linked to an application.
 * Only job-related emails are ever stored here; everything else is ignored.
 */
@Entity
@Table(name = "emails")
public class Email {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "gmail_message_id", nullable = false, unique = true)
    private String gmailMessageId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private Application application;

    @Column(nullable = false)
    private String sender;

    @Column(length = 1000)
    private String subject;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    /** Which status rule this email matched (UNKNOWN if none). */
    @Enumerated(EnumType.STRING)
    @Column(name = "detected_type", nullable = false, length = 20)
    private ApplicationStatus detectedType;

    protected Email() {
        // for JPA
    }

    public Email(String gmailMessageId, Application application, String sender,
                 String subject, Instant receivedAt, ApplicationStatus detectedType) {
        this.gmailMessageId = gmailMessageId;
        this.application = application;
        this.sender = sender;
        this.subject = subject;
        this.receivedAt = receivedAt;
        this.detectedType = detectedType;
    }

    public Long getId() { return id; }
    public String getGmailMessageId() { return gmailMessageId; }
    public Application getApplication() { return application; }
    public String getSender() { return sender; }
    public String getSubject() { return subject; }
    public Instant getReceivedAt() { return receivedAt; }
    public ApplicationStatus getDetectedType() { return detectedType; }
}
