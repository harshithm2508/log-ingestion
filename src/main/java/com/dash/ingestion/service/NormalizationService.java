package com.dash.ingestion.service;

import com.dash.ingestion.entities.NormalizedLog;
import com.dash.ingestion.entities.RawLog;
import com.dash.ingestion.exception.InsufficientInputException;
import com.dash.ingestion.exception.InvalidLogFormatException;
import com.dash.ingestion.repository.RawLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.format.DateTimeParseException;

@Service
@RequiredArgsConstructor
public class NormalizationService {

    private static final int EXPECTED_FIELDS = 5;
    private static final String EXPECTED_FORMAT = "<timestamp> <service> <method> <endpoint> <user>";
    private final RawLogRepository rawLogRepository;

    public NormalizedLog normalize(String rawLog){
        if(rawLog == null || rawLog.isBlank()){
            throw new InsufficientInputException("Log body is empty. Expected: "+EXPECTED_FORMAT);
        }

        String[] fields = rawLog.strip().split("\\s+");
        if(fields.length != EXPECTED_FIELDS){
            throw new InsufficientInputException("Expected " + EXPECTED_FIELDS + " fields but got " + fields.length
                    + ". Expected: " + EXPECTED_FORMAT);
        }

        Instant time;
        try {
            time = Instant.parse(fields[0]);
        }   catch (DateTimeParseException ex){
            throw new InvalidLogFormatException("Invalid timestamp '" + fields[0] + "'. Expected ISO-8601, e.g. 2026-12-11T09:00:00Z");
        }

        RawLog log = new RawLog();
        log.setLog(rawLog);
        rawLogRepository.save(log);

        NormalizedLog normalizedLog = new NormalizedLog();
        normalizedLog.setTime(time);
        normalizedLog.setServiceName(fields[1]);
        normalizedLog.setMethod(fields[2]);
        normalizedLog.setEndpoint(fields[3]);
        normalizedLog.setUsername(fields[4]);
        return normalizedLog;
    }
}
