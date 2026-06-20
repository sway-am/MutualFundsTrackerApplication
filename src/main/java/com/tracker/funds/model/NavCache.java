package com.tracker.funds.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "nav_cache", uniqueConstraints = @UniqueConstraint(columnNames = {"fund_id", "nav_date"}))
public class NavCache {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "fund_id", nullable = false)
    private Fund fund;

    @Column(name = "nav_value", nullable = false, precision = 18, scale = 4)
    private BigDecimal navValue;

    @Column(name = "nav_date", nullable = false)
    private LocalDate navDate;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}
