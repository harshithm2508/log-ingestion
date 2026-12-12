package com.dash.ingestion.domain;

import lombok.*;

import java.time.Instant;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class IngestResponse {

    private Instant time;
    private String user;
    private String method;
    private String service;
    private String endpoint;
    private Long id;
}
