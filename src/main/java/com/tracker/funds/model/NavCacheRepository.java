package com.tracker.funds.model;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface NavCacheRepository extends JpaRepository<NavCache, Long> {
    Optional<NavCache> findByFundIdAndNavDate(Long fundId, LocalDate navDate);

    List<NavCache> findByFundIdAndNavDateBetween(Long fundId, LocalDate start, LocalDate end);
}
