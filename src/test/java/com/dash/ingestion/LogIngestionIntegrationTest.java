package com.dash.ingestion;

import com.dash.ingestion.entities.RawLog;
import com.dash.ingestion.repository.NormalizedLogRepository;
import com.dash.ingestion.repository.RawLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full-flow test: real controller -> real services -> real H2 database. Nothing is mocked.
 */
@SpringBootTest
@AutoConfigureMockMvc
class LogIngestionIntegrationTest {

    private static final String URL = "/api/v1/logs";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NormalizedLogRepository normalizedLogRepository;

    @Autowired
    private RawLogRepository rawLogRepository;

    @BeforeEach
    void cleanDatabase() {
        // The H2 database lives as long as the Spring context, which is shared between tests
        normalizedLogRepository.deleteAll();
        rawLogRepository.deleteAll();
    }

    @Test
    void postValidLog_persistsRawAndNormalizedLog() throws Exception {
        String raw = "2026-12-11T09:00:00Z auth-service GET /login alice";

        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content(raw))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.time").value("2026-12-11T09:00:00Z"))
                .andExpect(jsonPath("$.service").value("auth-service"))
                .andExpect(jsonPath("$.method").value("GET"))
                .andExpect(jsonPath("$.endpoint").value("/login"))
                .andExpect(jsonPath("$.user").value("alice"));

        assertThat(rawLogRepository.findAll())
                .extracting(RawLog::getLog)
                .containsExactly(raw);

        assertThat(normalizedLogRepository.findAll()).singleElement().satisfies(log -> {
            assertThat(log.getTime()).isEqualTo(Instant.parse("2026-12-11T09:00:00Z"));
            assertThat(log.getServiceName()).isEqualTo("auth-service");
            assertThat(log.getMethod()).isEqualTo("GET");
            assertThat(log.getEndpoint()).isEqualTo("/login");
            assertThat(log.getUsername()).isEqualTo("alice");
        });
    }

    @Test
    void postInvalidTimestamp_returns400AndSavesNothing() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content("yesterday auth-service GET /login alice"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid log format"))
                .andExpect(jsonPath("$.detail").value(containsString("Invalid timestamp 'yesterday'")));

        assertThat(rawLogRepository.count()).isZero();
        assertThat(normalizedLogRepository.count()).isZero();
    }

    @Test
    void postWrongFieldCount_returns400AndSavesNothing() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content("2026-12-11T09:00:00Z auth-service"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("got 2")));

        assertThat(rawLogRepository.count()).isZero();
        assertThat(normalizedLogRepository.count()).isZero();
    }

    @Test
    void postBlankBody_returns400() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content("   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid log format"));

        assertThat(rawLogRepository.count()).isZero();
    }

    @Test
    void getLogs_returnsSavedLogsNewestFirst() throws Exception {
        ingest("2026-12-11T08:00:00Z svc-a GET /a alice");
        ingest("2026-12-11T10:00:00Z svc-c GET /c carol");
        ingest("2026-12-11T09:00:00Z svc-b GET /b bob");

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(3))
                .andExpect(jsonPath("$.content[0].user").value("carol"))
                .andExpect(jsonPath("$.content[1].user").value("bob"))
                .andExpect(jsonPath("$.content[2].user").value("alice"));
    }

    @Test
    void getLogs_respectsPageAndSize() throws Exception {
        ingest("2026-12-11T08:00:00Z svc-a GET /a alice");
        ingest("2026-12-11T09:00:00Z svc-b GET /b bob");
        ingest("2026-12-11T10:00:00Z svc-c GET /c carol");

        // newest first: [carol, bob, alice] -> page 1 of size 2 holds only alice
        mockMvc.perform(get(URL).param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].user").value("alice"));
    }

    @Test
    void getLogs_returnsEmptyContentWhenNothingStored() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    private void ingest(String raw) throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content(raw))
                .andExpect(status().isCreated());
    }
}
