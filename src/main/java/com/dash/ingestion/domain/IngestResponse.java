package com.dash.ingestion.domain;

import jakarta.persistence.Entity;
import lombok.*;
import org.springframework.http.HttpStatus;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class IngestResponse {

    private String user;
    private String method;
    private String service;
    private String endpoint;
    private Long id;
}
