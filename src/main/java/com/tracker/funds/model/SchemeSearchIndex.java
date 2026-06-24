package com.tracker.funds.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "scheme_search_index")
public class SchemeSearchIndex {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "amfi_code", nullable = false, unique = true)
    private String amfiCode;

    @Column(name = "scheme_name", nullable = false)
    private String schemeName;
}
