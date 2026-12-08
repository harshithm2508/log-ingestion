package com.dash.ingestion.controller;

import com.dash.ingestion.entities.NormalizedLog;
import com.dash.ingestion.service.IngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;


@RestController
@RequiredArgsConstructor
public class LogController {

    private final IngestionService ingestionService;

    @PostMapping("/api/v1/logs")
    public ResponseEntity<NormalizedLog> ingest(@RequestBody String log){
        NormalizedLog result = ingestionService.normalize(log);
        return ResponseEntity.status(200).body(result);
    }

    @GetMapping("/api/v1/logs")
    public ResponseEntity<List<NormalizedLog>> getAllLogs(){
        return ResponseEntity.status(200).body(ingestionService.getAll());
    }
}
