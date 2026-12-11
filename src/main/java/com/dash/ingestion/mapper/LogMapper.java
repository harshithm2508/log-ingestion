package com.dash.ingestion.mapper;

import com.dash.ingestion.domain.IngestResponse;
import com.dash.ingestion.entities.NormalizedLog;
import org.springframework.stereotype.Component;

@Component
public class LogMapper {
    public IngestResponse toResponse(NormalizedLog log){
        return new IngestResponse(log.getUsername(), log.getMethod(), log.getServiceName(), log.getEndpoint(), log.getId());
    }
}
