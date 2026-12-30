package com.localservicesfinder.search;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
public class SearchController {

    private final ProviderSearchService providerSearchService;

    public SearchController(ProviderSearchService providerSearchService) {
        this.providerSearchService = providerSearchService;
    }

    @GetMapping("/search")
    public String search(
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String locality,
        @RequestParam(required = false) String available,
        @RequestParam(required = false) String skill,
        @RequestParam(required = false) String maxPrice,
        @RequestParam(required = false) String minExperience,
        @RequestParam(required = false) String checked,
        @RequestParam(required = false) String minRecommendations,
        @RequestParam(required = false) String sort,
        @RequestParam(required = false) String page,
        Locale locale,
        Model model
    ) {
        ProviderSearchService.SearchPage search = providerSearchService.search(
            category, locality, available, skill, maxPrice, minExperience, checked,
            minRecommendations, sort, page, locale
        );
        model.addAttribute("results", search.results());
        model.addAttribute("filters", search.filters());
        model.addAttribute("activeFilterCount", search.filters().activeFilterCount());
        model.addAttribute("onRequestExcludedCount", search.onRequestExcludedCount());
        model.addAttribute("relaxMessageKey", search.relaxMessageKey());
        model.addAttribute("relaxCount", search.relaxCount());
        var categories = providerSearchService.listCategories();
        var localities = providerSearchService.listLocalities();
        model.addAttribute("categories", categories);
        model.addAttribute("localities", localities);
        model.addAttribute("skills", providerSearchService.listSkills());
        model.addAttribute("selectedCategoryName", categories.stream()
            .filter(c -> c.getId().equals(search.filters().categoryId()))
            .map(c -> "hi".equals(locale.getLanguage()) ? c.getNameHi() : c.getNameEn()).findFirst().orElse(""));
        model.addAttribute("selectedLocalityName", localities.stream()
            .filter(l -> l.getId().equals(search.filters().localityId())).map(l -> l.getName()).findFirst().orElse(""));
        Map<String, String> removeFilterUrls = new LinkedHashMap<>();
        for (String filter : new String[]{"category", "locality", "available", "skill", "price", "experience", "checked", "recommendations", "sort"}) {
            removeFilterUrls.put(filter, buildUrl(search.filters().without(filter)));
        }
        model.addAttribute("removeFilterUrls", removeFilterUrls);
        return "search/results";
    }

    private String buildUrl(com.localservicesfinder.search.ProviderSearchFilters f) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath("/search");
        add(builder, "category", f.categoryValue()); add(builder, "locality", f.localityValue());
        add(builder, "available", f.availableValue()); add(builder, "skill", f.skillValue());
        add(builder, "maxPrice", f.maxPriceValue()); add(builder, "minExperience", f.minExperienceValue());
        add(builder, "checked", f.checkedValue()); add(builder, "minRecommendations", f.minRecommendationsValue());
        add(builder, "sort", f.sortValue());
        return builder.build().encode().toUriString();
    }

    private void add(UriComponentsBuilder builder, String name, String value) {
        if (value != null && !value.isBlank()) builder.queryParam(name, value);
    }
}
