package com.jobtracker.application;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationRepository applications;

    public ApplicationController(ApplicationRepository applications) {
        this.applications = applications;
    }

    /** Lists all applications, most recently updated first. */
    @GetMapping
    @Transactional(readOnly = true)
    public List<ApplicationResponse> list() {
        return applications.findAllByOrderByUpdatedAtDesc().stream()
                .map(ApplicationResponse::from)
                .toList();
    }
}
