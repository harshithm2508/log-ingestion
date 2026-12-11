package com.dash.ingestion.service;

import com.dash.ingestion.entities.NormalizedLog;
import com.dash.ingestion.entities.RawLog;
import com.dash.ingestion.repository.RawLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class NormalizationService {

    private final RawLogRepository rawLogRepository;

    public NormalizedLog normalize(String rawLog){
        String[] entities = rawLog.strip().split(" ");

        String time = entities[0];
        String service = entities[1];
        String method = entities[2];
        String endpoint = entities[3];
        String user = entities[4];

        RawLog log = new RawLog();
        log.setLog(rawLog);
        rawLogRepository.save(log);

        NormalizedLog normalizedLog = new NormalizedLog();
        normalizedLog.setTime(Instant.parse(time));
        normalizedLog.setServiceName(service);
        normalizedLog.setMethod(method);
        normalizedLog.setEndpoint(endpoint);
        normalizedLog.setUsername(user);


        return normalizedLog;
    }
}
