package com.tracker.funds.service;

import com.tracker.funds.model.SchemeSearchIndex;
import com.tracker.funds.model.SchemeSearchIndexRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class SearchService {

    private final SchemeSearchIndexRepository searchIndexRepository;
    private final NavFetchService navFetchService;

    public SearchService(SchemeSearchIndexRepository searchIndexRepository, NavFetchService navFetchService) {
        this.searchIndexRepository = searchIndexRepository;
        this.navFetchService = navFetchService;
    }

    /**
     * Search for funds by name. First checks local search index,
     * then falls back to MFapi search API and caches results.
     */
    @Transactional
    public List<SchemeSearchIndex> searchFunds(String schemeName) {
        List<SchemeSearchIndex> localResults = searchIndexRepository.findBySchemeNameContainingIgnoreCase(schemeName);

        if (!localResults.isEmpty()) {
            return localResults;
        }

        return fetchAndCacheFromApi(schemeName);
    }

    private List<SchemeSearchIndex> fetchAndCacheFromApi(String schemeName) {
        List<NavFetchService.SearchResult> results = navFetchService.searchFunds(schemeName);
        List<SchemeSearchIndex> saved = new ArrayList<>();

        for (NavFetchService.SearchResult res : results) {
            String amfiCode = String.valueOf(res.schemeCode());

            saved.add(
                    searchIndexRepository.findByAmfiCode(amfiCode)
                            .orElseGet(
                                    ()->{
                                        SchemeSearchIndex indexEntry = new SchemeSearchIndex();
                                        indexEntry.setAmfiCode(amfiCode);
                                        indexEntry.setSchemeName(res.schemeName());
                                        return searchIndexRepository.save(indexEntry);
                                    }
                            )
            );
        }
        return saved;
    }
}
