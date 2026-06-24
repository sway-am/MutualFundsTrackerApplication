package com.tracker.funds.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@Service
public class NavFetchService {

    private static final DateTimeFormatter API_DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final RestClient restClient;

    public NavFetchService(RestClient.Builder builder) {
        this.restClient = builder
                .baseUrl("https://api.mfapi.in")
                .build();
    }

    /**
     * Fetch latest NAV using /latest endpoint.
     */
    public FundData fetchLatestNav(String amfiCode) {
        return restClient.get()
                .uri("/mf/{code}/latest", amfiCode)
                .retrieve()
                .body(FundData.class);
    }

    /**
     * Fetch NAV history for a date range. Used for graphs, backfilling nav_cache, etc.
     */
    public FundData fetchNavHistory(String amfiCode, LocalDate startDate, LocalDate endDate) {
        return restClient.get()
                .uri("/mf/{code}?startDate={start}&endDate={end}",
                        amfiCode,
                        startDate.format(API_DATE_FORMAT),
                        endDate.format(API_DATE_FORMAT))
                .retrieve()
                .body(FundData.class);
    }

    /**
     * Search for funds by scheme name using MFapi search endpoint.
     */
    public List<SearchResult> searchFunds(String schemeName) {
        SearchResult[] results = restClient.get()
                .uri("/mf/search?q={schemeName}", schemeName)
                .retrieve()
                .body(SearchResult[].class);

        Objects.requireNonNull(results, "Search results cannot be null");
        return Arrays.asList(results);
    }

    public record FundData(
            String status,
            Meta meta,
            List<NavEntry> data
    ) {}

    public record Meta(
            String fund_house,
            String scheme_type,
            String scheme_category,
            long scheme_code,
            String scheme_name
    ) {}

    public record NavEntry(
            String date,
            String nav
    ) {}

    public record SearchResult(
            String schemeName,
            String schemeCode
    ) {}
}
