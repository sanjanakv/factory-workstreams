package com.example.crm.web;

import com.example.crm.service.CompanyService;
import com.example.crm.service.ContactService;
import com.example.crm.service.DealService;
import com.example.crm.service.NoteService;
import com.example.crm.service.PipelineReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;

import java.time.Instant;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * Shared setup for the controller slice tests: every controller is loaded with all services
 * mocked, so subclasses share one cached application context.
 */
abstract class WebLayerTestSupport {

    static final Instant CREATED = Instant.parse("2026-01-02T03:04:05Z");
    static final Instant UPDATED = Instant.parse("2026-01-03T04:05:06Z");

    @Autowired
    protected MockMvc mvc;

    @MockitoBean
    protected CompanyService companyService;
    @MockitoBean
    protected ContactService contactService;
    @MockitoBean
    protected DealService dealService;
    @MockitoBean
    protected NoteService noteService;
    @MockitoBean
    protected PipelineReportService pipelineReportService;

    /** A ProblemDetail response with the given status, path and detail. */
    static ResultMatcher problem(int status, String path, String detail) {
        return result -> {
            content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON).match(result);
            jsonPath("$.status").value(status).match(result);
            jsonPath("$.title").isNotEmpty().match(result);
            jsonPath("$.instance").value(path).match(result);
            jsonPath("$.detail").value(detail).match(result);
        };
    }

    /** A 400 ProblemDetail carrying an "errors" map. */
    static ResultMatcher validationProblem(String path) {
        return result -> {
            problem(400, path, "Validation failed").match(result);
            jsonPath("$.errors").isMap().match(result);
        };
    }

    /** A ProblemDetail without an "errors" map. */
    static ResultMatcher plainProblem(int status, String path, String detail) {
        return result -> {
            problem(status, path, detail).match(result);
            jsonPath("$.errors").doesNotExist().match(result);
        };
    }
}
