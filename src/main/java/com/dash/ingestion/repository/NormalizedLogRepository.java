package com.dash.ingestion.repository;

import com.dash.ingestion.entities.NormalizedLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NormalizedLogRepository extends JpaRepository<NormalizedLog, Long> {
}
