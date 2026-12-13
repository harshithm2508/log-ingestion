package com.dash.ingestion.service;

import com.dash.ingestion.entities.NormalizedLog;
import com.dash.ingestion.entities.RawLog;
import com.dash.ingestion.exception.InsufficientInputException;
import com.dash.ingestion.exception.InvalidLogFormatException;
import com.dash.ingestion.repository.RawLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;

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
        assertThat(result.getTime()).isEqualTo(Instant.parse("2026-12-11T09:00:00Z"));
        assertThat(result.getMethod()).isEqualTo("GET");
        assertThat(result.getEndpoint()).isEqualTo("/login");
        assertThat(result.getUsername()).isEqualTo("alice");
        verify(rawLogRepository).save(any(RawLog.class));
    }

    @Test
    void normalize_storesOriginalRawLogText() {
        String rawLog = "  2026-12-11T09:00:00Z auth-service GET /login alice  ";
        ArgumentCaptor<RawLog> captor = ArgumentCaptor.forClass(RawLog.class);

        normalizationService.normalize(rawLog);

        // ArgumentCaptor grabs the object that was passed to save(), so we can inspect it
        verify(rawLogRepository).save(captor.capture());
        assertThat(captor.getValue().getLog()).isEqualTo(rawLog);
    }

    @Test
    void normalize_toleratesExtraWhitespaceBetweenFields() {
        NormalizedLog result = normalizationService.normalize("  2026-12-11T09:00:00Z   auth-service\tGET  /login   alice \n");

        assertThat(result.getServiceName()).isEqualTo("auth-service");
        assertThat(result.getMethod()).isEqualTo("GET");
        assertThat(result.getEndpoint()).isEqualTo("/login");
        assertThat(result.getUsername()).isEqualTo("alice");
    }

    @Test
    void normalize_acceptsTimestampWithNanosecondsAndOffset() {
        NormalizedLog nanos = normalizationService.normalize("2026-12-09T14:38:00.123456789Z orders-service POST /orders bob");
        NormalizedLog offset = normalizationService.normalize("2026-12-11T14:30:00+05:30 orders-service POST /orders bob");

        assertThat(nanos.getTime()).isEqualTo(Instant.parse("2026-12-09T14:38:00.123456789Z"));
        assertThat(offset.getTime()).isEqualTo(Instant.parse("2026-12-11T09:00:00Z"));
    }

    @Test
    void normalize_doesNotGenerateId() {
        // The id is assigned by the database on save, not by the parser
        NormalizedLog result = normalizationService.normalize("2026-12-11T09:00:00Z auth-service GET /login alice");

        assertThat(result.getId()).isNull();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",                                                   // blank
            "2026-12-11T09:00:00Z auth-service GET /login",        // too few fields
            "2026-12-11T09:00:00Z auth-service GET /login a b",    // too many fields
            "yesterday auth-service GET /login alice",             // bad timestamp
            "2026-12-11 auth-service GET /login alice"             // date without time
    })
    void normalize_doesNotSaveRawLogWhenInputIsRejected(String rawLog) {
        assertThatThrownBy(() -> normalizationService.normalize(rawLog))
                .isInstanceOfAny(InsufficientInputException.class, InvalidLogFormatException.class);

        verify(rawLogRepository, never()).save(any());
    }
}
