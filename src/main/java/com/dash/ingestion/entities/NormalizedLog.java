package com.dash.ingestion.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.sql.Timestamp;
import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class NormalizedLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false, nullable = false)
    private Instant time;

    @Column(updatable = false, nullable = false)
    private String serviceName;

    @Column(updatable = false, nullable = false)
    private String method;

    @Column(updatable = false, nullable = false)
    private String endpoint;

    @Column(updatable = false, nullable = false)
    private String username;
}
