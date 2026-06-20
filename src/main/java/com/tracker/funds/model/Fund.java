package com.tracker.funds.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "funds")
public class Fund {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "amfi_code", unique = true, nullable = false)
    private String amfiCode;

    @Column(nullable = false)
    private String name;

    @Column(name = "fund_house")
    private String fundHouse;

    @Column(name = "scheme_category")
    private String schemeCategory;

    @Column(name = "scheme_type")
    private String schemeType;

    @Column(name = "fund_type")
    private String fundType;

    @Column(precision = 18, scale = 4)
    private BigDecimal nav;

    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;
}
