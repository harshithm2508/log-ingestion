package com.dash.ingestion.service;


import com.dash.ingestion.entities.NormalizedLog;
import com.dash.ingestion.exception.InvalidLogFormatException;
import com.dash.ingestion.repository.NormalizedLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IngestionService {

    private final NormalizedLogRepository normalizedLogRepository;

    public NormalizedLog normalize(String log) {
        String[] entities = log.strip().split(" ");

        if(entities.length != 5){
            throw new InvalidLogFormatException("WE require 5 fields.");
        }

        String time = entities[0];
        String source = entities[1];
        String method = entities[2];
        String endpoint = entities[3];
        String user = entities[4];
        String normalizedString = "The user "+user+" made a "+method+" for "+source+" service"+ " around "+time+" to the endpoint "+endpoint;

        NormalizedLog normalizedLog = new NormalizedLog();
        normalizedLog.setLog(normalizedString);

        NormalizedLog result = normalizedLogRepository.save(normalizedLog);
        System.out.println(time+" log save");
        return result;
    }

    public List<NormalizedLog> getAll(){
        List<NormalizedLog> allLogs = normalizedLogRepository.findAll();
        return allLogs;
    }
}
