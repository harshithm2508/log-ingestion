package com.dash.ingestion.repository;

import com.dash.ingestion.entities.RawLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RawLogRepository extends JpaRepository<RawLog, Long> {
}
