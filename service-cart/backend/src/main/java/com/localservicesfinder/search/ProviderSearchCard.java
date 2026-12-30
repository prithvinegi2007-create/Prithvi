package com.localservicesfinder.search;

import java.util.List;
import com.localservicesfinder.provider.entity.PriceUnit;

/** Deliberately contains only fields approved for display in public search results. */
public record ProviderSearchCard(
    Long id,
    String name,
    String category,
    String locality,
    int experienceYears,
    Integer priceFrom,
    PriceUnit priceUnit,
    List<String> skills,
    long recommendationCount,
    String availabilityLabel,
    boolean busy,
    boolean checkedBadge,
    String firstPhotoUrl
) {
}
