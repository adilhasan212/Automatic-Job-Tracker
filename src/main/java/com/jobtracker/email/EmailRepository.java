package com.jobtracker.email;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmailRepository extends JpaRepository<Email, Long> {

    /** Used to skip Gmail messages we have already processed. */
    boolean existsByGmailMessageId(String gmailMessageId);

    List<Email> findByApplicationIdOrderByReceivedAtDesc(Long applicationId);
}
