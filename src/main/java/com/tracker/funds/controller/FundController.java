package com.tracker.funds.controller;

import com.tracker.funds.model.Fund;
import com.tracker.funds.model.NavCache;
import com.tracker.funds.model.SchemeSearchIndex;
import com.tracker.funds.service.FundService;
import com.tracker.funds.service.SearchService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
public class FundController {

    private static final DateTimeFormatter API_DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final FundService fundService;
    private final SearchService searchService;

    public FundController(FundService fundService, SearchService searchService) {
        this.fundService = fundService;
        this.searchService = searchService;
    }

    @GetMapping("/api/funds/search")
    public List<SchemeSearchIndex> searchFunds(@RequestParam String q) {
        return searchService.searchFunds(q);
    }

    @GetMapping("/api/funds/{amfiCode}/nav")
    public Fund findFundByAmfiCode(@PathVariable String amfiCode) {
        return fundService.getOrFetchFund(amfiCode);
    }

    @GetMapping("/api/funds/{amfiCode}/refresh")
    public Fund refreshFund(@PathVariable String amfiCode) {
        return fundService.refreshNav(amfiCode);
    }

    @PostMapping("/api/funds/{amfiCode}/backfill")
    public void backfillFund(@PathVariable String amfiCode,
                             @RequestParam String startDate,
                             @RequestParam String endDate) {
        fundService.backfillNavHistory(amfiCode, LocalDate.parse(startDate, API_DATE_FORMAT), LocalDate.parse(endDate, API_DATE_FORMAT));
    }

    @GetMapping("/api/funds/{amfiCode}/history")
    public List<NavCache> getNavHistory(@PathVariable String amfiCode,
                                       @RequestParam String startDate,
                                       @RequestParam String endDate) {
        return fundService.getNavHistory(amfiCode, LocalDate.parse(startDate, API_DATE_FORMAT), LocalDate.parse(endDate, API_DATE_FORMAT));
    }
}
