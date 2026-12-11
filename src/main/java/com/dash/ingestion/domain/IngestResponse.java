package com.dash.ingestion.domain;

import jakarta.persistence.Entity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.http.HttpStatus;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class IngestResponse {

    private String user;
    private String method;
    private String service;
    private String endpoint;
    private Long id;
}
