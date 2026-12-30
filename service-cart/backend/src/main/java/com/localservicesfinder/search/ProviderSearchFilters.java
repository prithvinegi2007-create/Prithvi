package com.localservicesfinder.search;

/** Normalized search values; invalid or unknown inputs are represented as empty filters. */
public record ProviderSearchFilters(
    Long categoryId,
    Long localityId,
    Boolean available,
    Long skillId,
    Integer maxPrice,
    Integer minExperience,
    Boolean checked,
    Integer minRecommendations,
    SearchSort sort,
    int page,
    String categoryValue,
    String localityValue,
    String availableValue,
    String skillValue,
    String maxPriceValue,
    String minExperienceValue,
    String checkedValue,
    String minRecommendationsValue,
    String sortValue
) {
    public ProviderSearchFilters without(String name) {
        return new ProviderSearchFilters(
            "category".equals(name) ? null : categoryId,
            "locality".equals(name) ? null : localityId,
            "available".equals(name) ? null : available,
            "skill".equals(name) ? null : skillId,
            "price".equals(name) ? null : maxPrice,
            "experience".equals(name) ? null : minExperience,
            "checked".equals(name) ? null : checked,
            "recommendations".equals(name) ? null : minRecommendations,
            "sort".equals(name) ? SearchSort.RECOMMENDED : sort, 0,
            "category".equals(name) ? "" : categoryValue,
            "locality".equals(name) ? "" : localityValue,
            "available".equals(name) ? "" : availableValue,
            "skill".equals(name) ? "" : skillValue,
            "price".equals(name) ? "" : maxPriceValue,
            "experience".equals(name) ? "" : minExperienceValue,
            "checked".equals(name) ? "" : checkedValue,
            "recommendations".equals(name) ? "" : minRecommendationsValue,
            "sort".equals(name) ? "recommended" : sort.parameter()
        );
    }

    public int activeFilterCount() {
        int count = 0;
        if (categoryId != null) count++;
        if (localityId != null) count++;
        if (available != null) count++;
        if (skillId != null) count++;
        if (maxPrice != null) count++;
        if (minExperience != null) count++;
        if (Boolean.TRUE.equals(checked)) count++;
        if (minRecommendations != null) count++;
        if (sort != SearchSort.RECOMMENDED) count++;
        return count;
    }
}
