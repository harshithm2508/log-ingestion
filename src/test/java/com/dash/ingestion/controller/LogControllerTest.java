package com.dash.ingestion.controller;

import com.dash.ingestion.domain.IngestResponse;
import com.dash.ingestion.exception.InsufficientInputException;
import com.dash.ingestion.exception.InvalidLogFormatException;
import com.dash.ingestion.service.IngestionService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web-layer slice test: only LogController + GlobalExceptionHandler + JSON conversion are loaded.
 * The service is replaced by a Mockito mock, so no database is involved.
 */
@WebMvcTest(LogController.class)
class LogControllerTest {

    private static final String URL = "/api/v1/logs";
    private static final String VALID_LOG = "2026-12-11T09:00:00Z auth-service GET /login alice";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IngestionService ingestionService;

    // ---------- POST /api/v1/logs ----------

    @Test
    void postLog_returns201WithBody() throws Exception {
        IngestResponse response = IngestResponse.builder()
                .id(1L)
                .time(Instant.parse("2026-12-11T09:00:00Z"))
                .service("auth-service")
                .method("GET")
                .endpoint("/login")
                .user("alice")
                .build();
        when(ingestionService.ingest(VALID_LOG)).thenReturn(response);

        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content(VALID_LOG))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.time").value("2026-12-11T09:00:00Z"))
                .andExpect(jsonPath("$.service").value("auth-service"))
                .andExpect(jsonPath("$.method").value("GET"))
                .andExpect(jsonPath("$.endpoint").value("/login"))
                .andExpect(jsonPath("$.user").value("alice"));
    }

    @Test
    void postLog_returns400ProblemDetailForInvalidFormat() throws Exception {
        when(ingestionService.ingest(anyString()))
                .thenThrow(new InvalidLogFormatException("Invalid timestamp 'yesterday'"));

        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content("yesterday auth-service GET /login alice"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Invalid log format"))
                .andExpect(jsonPath("$.detail").value("Invalid timestamp 'yesterday'"));
    }

    @Test
    void postLog_returns400ProblemDetailForInsufficientInput() throws Exception {
        when(ingestionService.ingest(anyString()))
                .thenThrow(new InsufficientInputException("Expected 5 fields but got 2"));

        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content("a b"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid log format"))
                .andExpect(jsonPath("$.detail").value("Expected 5 fields but got 2"));
    }

    @Test
    void postLog_returns400WhenBodyIsMissing() throws Exception {
        // @RequestBody is required, so Spring rejects the request before the controller runs
        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verify(ingestionService, never()).ingest(any());
    }

    @Test
    void postLog_returns400ForIllegalArgument() throws Exception {
        when(ingestionService.ingest(anyString())).thenThrow(new IllegalArgumentException("bad argument"));

        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content(VALID_LOG))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("bad argument"));
    }

    @Test
    void postLog_returns500WithoutLeakingInternalMessage() throws Exception {
        when(ingestionService.ingest(anyString())).thenThrow(new RuntimeException("DB password is hunter2"));

        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content(VALID_LOG))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred"));
    }

    // ---------- GET /api/v1/logs ----------

    @Test
    void getLogs_usesDefaultPagingAndSortsByTimeDescending() throws Exception {
        when(ingestionService.getAllLogs(any())).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get(URL)).andExpect(status().isOk());

        Pageable pageable = capturePageable();
        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(50);
        assertThat(pageable.getSort()).isEqualTo(Sort.by("time").descending());
    }

    @Test
    void getLogs_passesRequestedPageAndSize() throws Exception {
        when(ingestionService.getAllLogs(any())).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get(URL).param("page", "3").param("size", "20")).andExpect(status().isOk());

        Pageable pageable = capturePageable();
        assertThat(pageable.getPageNumber()).isEqualTo(3);
        assertThat(pageable.getPageSize()).isEqualTo(20);
    }

    @Test
    void getLogs_clampsNegativePageToZero() throws Exception {
        when(ingestionService.getAllLogs(any())).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get(URL).param("page", "-5")).andExpect(status().isOk());

        assertThat(capturePageable().getPageNumber()).isZero();
    }

    @Test
    void getLogs_clampsSizeTooLargeTo500() throws Exception {
        when(ingestionService.getAllLogs(any())).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get(URL).param("size", "10000")).andExpect(status().isOk());

        assertThat(capturePageable().getPageSize()).isEqualTo(500);
    }

    @Test
    void getLogs_clampsSizeTooSmallTo1() throws Exception {
        when(ingestionService.getAllLogs(any())).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get(URL).param("size", "0")).andExpect(status().isOk());

        assertThat(capturePageable().getPageSize()).isEqualTo(1);
    }

    @Test
    void getLogs_returnsLogsInResponseBody() throws Exception {
        Pageable pageable = PageRequest.of(0, 50);
        IngestResponse log = IngestResponse.builder().id(7L).service("auth-service").user("alice").build();
        when(ingestionService.getAllLogs(any())).thenReturn(new PageImpl<>(List.of(log), pageable, 1));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(7))
                .andExpect(jsonPath("$.content[0].service").value("auth-service"))
                .andExpect(jsonPath("$.content[0].user").value("alice"));
    }

    @Test
    void getLogs_returns400ForNonNumericPage() throws Exception {
        mockMvc.perform(get(URL).param("page", "abc"))
                .andExpect(status().isBadRequest());

        verify(ingestionService, never()).getAllLogs(any());
    }

    private Pageable capturePageable() {
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(ingestionService).getAllLogs(captor.capture());
        return captor.getValue();
    }
}
