package com.dash.ingestion.service;

import com.dash.ingestion.entities.NormalizedLog;
import com.dash.ingestion.exception.InsufficientInputException;
import com.dash.ingestion.exception.InvalidLogFormatException;
import com.dash.ingestion.repository.RawLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@ExtendWith(MockitoExtension.class)
public class NormalizationServiceTest {

    @Mock
    private RawLogRepository rawLogRepository;

    @InjectMocks
    private NormalizationService normalizationService;

    @Test
    void normalize_rejectsNull(){
        // arrange
        String rawLog = null;

        //  assert
        assertThatThrownBy(() -> normalizationService.normalize(rawLog))
                .isInstanceOf(InsufficientInputException.class)
                .hasMessageContaining("empty");
    }

    @Test
    void normalize_rejectsBlank(){
        String rawLog = " ";

        assertThatThrownBy(() -> normalizationService.normalize(rawLog))
                .isInstanceOf(InsufficientInputException.class)
                .hasMessageContaining("body is empty");
    }

    @Test
    void normalize_rejectsTooFewFields(){
        String rawLog = "2026-12-09T14:38:00.123456789Z orders-service";

        assertThatThrownBy(() -> normalizationService.normalize(rawLog))
                .isInstanceOf(InsufficientInputException.class)
                .hasMessageContaining("got 2");
    }

    @Test
    void normalize_rejectsTooManyFields(){
        String rawLog = "2026-12-09T14:38:00.123456789Z orders-service POST api/v1/orders/1 harshith-muthangi good very-good";

        assertThatThrownBy(() -> normalizationService.normalize(rawLog))
                .isInstanceOf(InsufficientInputException.class)
                .hasMessageContaining("5 fields but got 7");
    }

    @Test
    void normalize_rejectsInvalidTimestamp(){
        String rawLog = "yesterday orders-service POST api/v1/orders/1 harshith-muthangi";

        assertThatThrownBy(() -> normalizationService.normalize(rawLog))
                .isInstanceOf(InvalidLogFormatException.class)
                .hasMessageContaining("Invalid timestamp ");
    }

    @Test
    void normalize_parsesValidLog() {
        NormalizedLog result = normalizationService.normalize("2026-12-11T09:00:00Z auth-service GET /login alice");
        assertThat(result.getServiceName()).isEqualTo("auth-service");
        assertThat(result.getTime()).isEqualTo("2026-12-11T09:00:00Z");
        assertThat(result.getMethod()).isEqualTo("GET");
        assertThat(result.getEndpoint()).isEqualTo("/login");
        assertThat(result.getUsername()).isEqualTo("alice");
    }

}
