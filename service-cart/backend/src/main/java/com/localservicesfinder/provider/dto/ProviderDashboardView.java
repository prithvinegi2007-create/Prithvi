package com.localservicesfinder.provider.dto;

import com.localservicesfinder.provider.entity.ProviderStatus;
import com.localservicesfinder.provider.entity.PriceUnit;

import java.time.LocalDate;
import java.util.List;

public record ProviderDashboardView(
    Long id,
    String providerName,
    String categoryNameEn,
    String categoryNameHi,
    String localityName,
    int experienceYears,
    String description,
    Integer priceFrom,
    PriceUnit priceUnit,
    String phone,
    ProviderStatus status,
    String rejectReason,
    boolean checkedByAdmin,
    boolean effectivelyBusy,
    boolean busyFlag,
    LocalDate busyUntil,
    List<String> skills
) {
}
