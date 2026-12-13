package com.dash.ingestion.service;

import com.dash.ingestion.domain.IngestResponse;
import com.dash.ingestion.entities.NormalizedLog;
import com.dash.ingestion.exception.InvalidLogFormatException;
import com.dash.ingestion.mapper.LogMapper;
import com.dash.ingestion.repository.NormalizedLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IngestionServiceTest {

    @Mock
    private NormalizedLogRepository normalizedLogRepository;

    @Mock
    private NormalizationService normalizationService;

    @Mock
    private LogMapper logMapper;

    @InjectMocks
    private IngestionService ingestionService;

    @Test
    void ingest_normalizesSavesAndMapsResult() {
        // Arrange: two DIFFERENT objects, so the stubs can tell "parsed" and "saved" apart
        String raw = "2026-12-11T09:00:00Z auth-service GET /login alice";
        NormalizedLog parsed = new NormalizedLog();
        NormalizedLog saved = new NormalizedLog();
        saved.setId(42L);
        IngestResponse response = IngestResponse.builder().id(42L).build();

        when(normalizationService.normalize(raw)).thenReturn(parsed);
        when(normalizedLogRepository.save(parsed)).thenReturn(saved);
        when(logMapper.toResponse(saved)).thenReturn(response);

        // Act
        IngestResponse result = ingestionService.ingest(raw);

        // Assert: the exact object produced by the mapper is returned
        assertThat(result).isSameAs(response);
    }

    @Test
    void ingest_doesNotSaveWhenNormalizationFails() {
        String raw = "yesterday auth-service GET /login alice";
        InvalidLogFormatException failure = new InvalidLogFormatException("bad timestamp");
        when(normalizationService.normalize(raw)).thenThrow(failure);

        assertThatThrownBy(() -> ingestionService.ingest(raw))
                .isSameAs(failure);   // passed through unchanged, so GlobalExceptionHandler can map it to 400

        verify(normalizedLogRepository, never()).save(any());
    }

    @Test
    void getAllLogs_mapsEveryEntityAndKeepsPagingInfo() {
        Pageable pageable = PageRequest.of(1, 2);
        NormalizedLog first = new NormalizedLog();
        NormalizedLog second = new NormalizedLog();
        IngestResponse firstResponse = IngestResponse.builder().id(1L).build();
        IngestResponse secondResponse = IngestResponse.builder().id(2L).build();

        // total = 5 rows in the DB, we are on page 1 of size 2
        when(normalizedLogRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(first, second), pageable, 5));
        when(logMapper.toResponse(first)).thenReturn(firstResponse);
        when(logMapper.toResponse(second)).thenReturn(secondResponse);

        Page<IngestResponse> result = ingestionService.getAllLogs(pageable);

        assertThat(result.getContent()).containsExactly(firstResponse, secondResponse);
        assertThat(result.getTotalElements()).isEqualTo(5);
        assertThat(result.getNumber()).isEqualTo(1);
        assertThat(result.getSize()).isEqualTo(2);
    }

    @Test
    void getAllLogs_returnsEmptyPageWhenNoLogs() {
        Pageable pageable = PageRequest.of(0, 50);
        when(normalizedLogRepository.findAll(pageable)).thenReturn(Page.empty(pageable));

        Page<IngestResponse> result = ingestionService.getAllLogs(pageable);

        assertThat(result.getContent()).isEmpty();
        verifyNoInteractions(logMapper);
    }
}
