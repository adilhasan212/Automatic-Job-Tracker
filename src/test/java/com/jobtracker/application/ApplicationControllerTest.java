package com.jobtracker.application;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ApplicationController.class)
class ApplicationControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ApplicationRepository repository;

    @Test
    void listsApplications() throws Exception {
        Application acme = new Application("Acme", "Backend Engineer", ApplicationStatus.INTERVIEW);
        Application globex = new Application("Globex", null, ApplicationStatus.APPLIED);
        when(repository.findAllByOrderByUpdatedAtDesc()).thenReturn(List.of(acme, globex));

        mvc.perform(get("/api/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].company").value("Acme"))
                .andExpect(jsonPath("$[0].role").value("Backend Engineer"))
                .andExpect(jsonPath("$[0].status").value("INTERVIEW"))
                .andExpect(jsonPath("$[1].role").doesNotExist());
    }

    @Test
    void returnsEmptyListWhenNothingTracked() throws Exception {
        when(repository.findAllByOrderByUpdatedAtDesc()).thenReturn(List.of());

        mvc.perform(get("/api/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
