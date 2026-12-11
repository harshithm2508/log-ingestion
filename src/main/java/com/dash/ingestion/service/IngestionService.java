package com.dash.ingestion.service;


import com.dash.ingestion.domain.IngestResponse;
import com.dash.ingestion.entities.NormalizedLog;
import com.dash.ingestion.entities.RawLog;
import com.dash.ingestion.exception.InvalidLogFormatException;
import com.dash.ingestion.mapper.LogMapper;
import com.dash.ingestion.repository.NormalizedLogRepository;
import com.dash.ingestion.repository.RawLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IngestionService {

    private final RawLogRepository rawLogRepository;
    private final NormalizedLogRepository normalizedLogRepository;
    private final NormalizationService normalizationService;
    private final LogMapper logMapper;

    @Transactional
    public NormalizedLog ingest(String rawLog){
        NormalizedLog normalizedLog = normalizationService.normalize(rawLog);
        return normalizedLogRepository.save(normalizedLog);
    }

    public Page<IngestResponse> getAllLogs(Pageable pageable){
        return normalizedLogRepository.findAll(pageable)
                .map(logMapper::toResponse);
    }
}
