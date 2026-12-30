package com.localservicesfinder.provider.dto;

import com.localservicesfinder.provider.entity.ProviderStatus;
import com.localservicesfinder.provider.entity.PriceUnit;

import java.time.LocalDate;
import java.util.List;

/**
 * Public-safe view of a provider profile. Intentionally excludes private fields such as phone and email.
 */
public record PublicProviderView(
    Long id,
    String providerName,
    String categoryNameEn,
    String categoryNameHi,
    String localityName,
    int experienceYears,
    String description,
    Integer priceFrom,
    PriceUnit priceUnit,
    ProviderStatus status,
    boolean checkedByAdmin,
    boolean effectivelyBusy,
    LocalDate busyUntil,
    List<String> skills
) {
}
