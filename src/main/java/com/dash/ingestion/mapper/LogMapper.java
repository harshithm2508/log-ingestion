package com.dash.ingestion.mapper;

import com.dash.ingestion.domain.IngestResponse;
import com.dash.ingestion.entities.NormalizedLog;
import org.springframework.stereotype.Component;

@Component
public class LogMapper {
    public IngestResponse toResponse(NormalizedLog log){
        return IngestResponse.builder()
                .user(log.getUsername())
                .method(log.getMethod())
                .endpoint(log.getEndpoint())
                .id(log.getId())
                .service(log.getServiceName())
                .time(log.getTime())
                .build();
    }
}
