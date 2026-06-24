package com.tracker.funds.model;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SchemeSearchIndexRepository extends JpaRepository<SchemeSearchIndex, Long> {
    List<SchemeSearchIndex> findBySchemeNameContainingIgnoreCase(String schemeName);

    boolean existsByAmfiCode(String amfiCode);
    Optional<SchemeSearchIndex> findByAmfiCode(String amfiCode);
}
