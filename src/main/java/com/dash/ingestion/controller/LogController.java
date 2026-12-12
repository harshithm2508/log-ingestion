package com.dash.ingestion.controller;

import com.dash.ingestion.domain.IngestResponse;
import com.dash.ingestion.entities.NormalizedLog;
import com.dash.ingestion.service.IngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;



@RestController
@RequiredArgsConstructor
@RequestMapping("api/v1/logs")
public class LogController {

    private final IngestionService ingestionService;

    @PostMapping
    public ResponseEntity<IngestResponse> ingestLog(@RequestBody String rawLog){
        IngestResponse response = ingestionService.ingest(rawLog);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public Page<IngestResponse> getLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ){
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.clamp(size, 1,500), Sort.by("time").descending());
        return ingestionService.getAllLogs(pageable);
    }
}
