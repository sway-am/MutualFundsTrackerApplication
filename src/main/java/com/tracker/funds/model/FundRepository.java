package com.tracker.funds.model;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FundRepository extends JpaRepository<Fund, Long> {
    List<Fund> findByNameContainingIgnoreCase(String name);

    Optional<Fund> findByAmfiCode(String amfiCode);
}
