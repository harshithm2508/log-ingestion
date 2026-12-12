package com.dash.ingestion.service;


import com.dash.ingestion.domain.IngestResponse;
import com.dash.ingestion.entities.NormalizedLog;
import com.dash.ingestion.mapper.LogMapper;
import com.dash.ingestion.repository.NormalizedLogRepository;
import com.dash.ingestion.repository.RawLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@RequiredArgsConstructor
public class IngestionService {

    private final NormalizedLogRepository normalizedLogRepository;
    private final NormalizationService normalizationService;
    private final LogMapper logMapper;

    @Transactional
    public IngestResponse ingest(String rawLog){
        NormalizedLog normalizedLog = normalizationService.normalize(rawLog);
        NormalizedLog saved = normalizedLogRepository.save(normalizedLog);
        return logMapper.toResponse(saved);
    }

    @Transactional
    public Page<IngestResponse> getAllLogs(Pageable pageable){
        return normalizedLogRepository.findAll(pageable)
                .map(logMapper::toResponse);
    }
}
