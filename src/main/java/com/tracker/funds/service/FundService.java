package com.tracker.funds.service;

import com.tracker.funds.model.Fund;
import com.tracker.funds.model.FundRepository;
import com.tracker.funds.model.NavCache;
import com.tracker.funds.model.NavCacheRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class FundService {

    private final FundRepository fundRepository;
    private final NavFetchService navFetchService;
    private final NavCacheRepository navCacheRepository;

    private static final DateTimeFormatter API_DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    public FundService(FundRepository fundRepository, NavFetchService navFetchService, NavCacheRepository navCacheRepository) {
        this.fundRepository = fundRepository;
        this.navFetchService = navFetchService;
        this.navCacheRepository = navCacheRepository;
    }

    private Fund convertAndSaveFund(NavFetchService.FundData fundData, String amfiCode) {
        Fund fund = new Fund();

        fund.setAmfiCode(amfiCode);
        fund.setName(fundData.meta().scheme_name());
        fund.setFundHouse(fundData.meta().fund_house());
        fund.setSchemeCategory(fundData.meta().scheme_category());
        fund.setSchemeType(fundData.meta().scheme_type());

        if (!fundData.data().isEmpty()) {
            fund.setNav(new BigDecimal(fundData.data().get(0).nav()));
            LocalDate parsedDate = LocalDate.parse(fundData.data().get(0).date(), API_DATE_FORMAT);
            fund.setLastUpdated(parsedDate.atStartOfDay());
        }

        fundRepository.save(fund);

        for (NavFetchService.NavEntry entry : fundData.data()) {
            LocalDate navDate = LocalDate.parse(entry.date(), API_DATE_FORMAT);
            saveNavCache(fund, new BigDecimal(entry.nav()), navDate);
        }

        return fund;
    }

    private void saveNavCache(Fund fund, BigDecimal navValue, LocalDate navDate) {
        navCacheRepository.findByFundIdAndNavDate(fund.getId(), navDate)
                .orElseGet(() -> {
                    NavCache cacheEntry = new NavCache();
                    cacheEntry.setFund(fund);
                    cacheEntry.setNavValue(navValue);
                    cacheEntry.setNavDate(navDate);
                    return navCacheRepository.save(cacheEntry);
                });
    }

    @Transactional
    public Fund getOrFetchFund(String amfiCode) {
        Fund fund = fundRepository.findByAmfiCode(amfiCode).orElse(null);

        if (fund == null || fund.getLastUpdated().toLocalDate().isBefore(LocalDate.now())) {
            NavFetchService.FundData fundData = navFetchService.fetchLatestNav(amfiCode);
            if (fund == null) {
                fund = convertAndSaveFund(fundData, amfiCode);
            } else {
                updateFundFromFundData(fund, fundData);
            }
        }
        return fund;
    }

    @Transactional
    public Fund refreshNav(String amfiCode) {
        Fund fund = fundRepository.findByAmfiCode(amfiCode)
                .orElseGet(Fund::new);

        NavFetchService.FundData fundData = navFetchService.fetchLatestNav(amfiCode);
        updateFundFromFundData(fund, fundData);

        fundRepository.save(fund);
        return fund;
    }

    private void updateFundFromFundData(Fund fund, NavFetchService.FundData fundData) {
        fund.setName(fundData.meta().scheme_name());
        fund.setFundHouse(fundData.meta().fund_house());
        fund.setSchemeCategory(fundData.meta().scheme_category());
        fund.setSchemeType(fundData.meta().scheme_type());

        if (!fundData.data().isEmpty()) {
            fund.setNav(new BigDecimal(fundData.data().get(0).nav()));
            LocalDate parsedDate = LocalDate.parse(fundData.data().get(0).date(), API_DATE_FORMAT);
            fund.setLastUpdated(parsedDate.atStartOfDay());
            saveNavCache(fund, fund.getNav(), parsedDate);
        }
    }

    /**
     * Backfill nav_cache with historical NAVs for a date range.
     * Used when adding a new fund or building data for graphs.
     */
    @Transactional
    public void backfillNavHistory(String amfiCode, LocalDate startDate, LocalDate endDate) {
        Fund fund = getOrFetchFund(amfiCode);

        NavFetchService.FundData fundData = navFetchService.fetchNavHistory(amfiCode, startDate, endDate);

        for (NavFetchService.NavEntry entry : fundData.data()) {
            LocalDate navDate = LocalDate.parse(entry.date(), API_DATE_FORMAT);
            saveNavCache(fund, new BigDecimal(entry.nav()), navDate);
        }
    }

    /**
     * Get historical NAV values for a fund from nav_cache.
     * If cache is missing, fetches from API and backfills.
     */
    public List<NavCache> getNavHistory(String amfiCode, LocalDate startDate, LocalDate endDate) {
        Fund fund = fundRepository.findByAmfiCode(amfiCode).orElse(null);
        if (fund == null) return List.of();

        List<NavCache> cached = navCacheRepository.findByFundIdAndNavDateBetween(fund.getId(), startDate, endDate);
        if (cached.isEmpty()) {
            backfillNavHistory(amfiCode, startDate, endDate);
            cached = navCacheRepository.findByFundIdAndNavDateBetween(fund.getId(), startDate, endDate);
        }
        return cached;
    }

    public void refreshAllNavs() {
        List<Fund> funds = fundRepository.findAll();
        for (Fund fund : funds) {
            refreshNav(fund.getAmfiCode());
            try {
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}
