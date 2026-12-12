package com.jobtracker.application;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    /** Used later to group emails from the same company into one application. */
    Optional<Application> findByCompanyIgnoreCase(String company);

    List<Application> findAllByOrderByUpdatedAtDesc();
}
