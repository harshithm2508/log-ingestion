package com.dash.ingestion.mapper;

import com.dash.ingestion.domain.IngestResponse;
import com.dash.ingestion.entities.NormalizedLog;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

public class LogMapperTest {

    private final LogMapper logMapper = new LogMapper();

    @Test

    void toResponse_copiesAllFields(){

        //  arrange
        NormalizedLog normalizedLog = new NormalizedLog();
        normalizedLog.setId(1L);
        normalizedLog.setUsername("harshith");
        normalizedLog.setTime(Instant.parse("2026-12-11T09:00:00Z"));
        normalizedLog.setMethod("POST");
        normalizedLog.setServiceName("order-service");
        normalizedLog.setEndpoint("api/v1/orders");

        //  act
        IngestResponse ingestResponse = logMapper.toResponse(normalizedLog);

        //  assert
        assertThat(ingestResponse.getService()).isEqualTo("order-service");
        assertThat(ingestResponse.getEndpoint()).isEqualTo("api/v1/orders");
        assertThat(ingestResponse.getId()).isEqualTo(1L);
        assertThat(ingestResponse.getTime()).isEqualTo(Instant.parse("2026-12-11T09:00:00Z"));
        assertThat(ingestResponse.getUser()).isEqualTo("harshith");
        assertThat(ingestResponse.getMethod()).isEqualTo("POST");
    }
}
