package com.tracker.funds.model;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PortfolioInterface extends JpaRepository<Portfolio, Long> {
}
