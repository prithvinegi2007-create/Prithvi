package com.localservicesfinder.search;

import com.localservicesfinder.provider.entity.PriceUnit;
import com.localservicesfinder.provider.entity.Provider;
import com.localservicesfinder.provider.entity.ProviderStatus;
import com.localservicesfinder.recommendation.entity.Recommendation;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Public search filters and deterministic sort ordering. */
public final class ProviderSearchSpecifications {
    private ProviderSearchSpecifications() {}

    public static Specification<Provider> publicSearch(ProviderSearchFilters filters, LocalDate today, boolean includePrice) {
        return (root, query, cb) -> {
            var user = root.join("user", JoinType.INNER);
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), ProviderStatus.APPROVED));
            predicates.add(cb.isFalse(user.get("blocked")));
            if (filters.categoryId() != null) predicates.add(cb.equal(root.get("category").get("id"), filters.categoryId()));
            if (filters.localityId() != null) predicates.add(cb.equal(root.get("locality").get("id"), filters.localityId()));
            if (filters.skillId() != null) {
                var skillMatch = query.subquery(Long.class);
                var correlated = skillMatch.correlate(root);
                var skill = correlated.join("skills", JoinType.INNER);
                skillMatch.select(skill.get("id"));
                skillMatch.where(cb.equal(skill.get("id"), filters.skillId()));
                predicates.add(cb.exists(skillMatch));
            }

            var busyUntil = root.<LocalDate>get("busyUntil");
            Predicate availableNow = cb.or(
                cb.isFalse(root.get("busy")),
                cb.and(cb.isTrue(root.get("busy")), cb.isNotNull(busyUntil), cb.lessThan(busyUntil, today))
            );
            if (filters.available() != null) predicates.add(filters.available() ? availableNow : cb.not(availableNow));
            if (filters.checked() != null) predicates.add(cb.equal(root.get("checkedByAdmin"), filters.checked()));
            if (filters.minExperience() != null) predicates.add(cb.greaterThanOrEqualTo(root.get("experienceYears"), filters.minExperience()));

            var recommendationCount = recommendationCount(query, root, cb);
            if (filters.minRecommendations() != null) {
                predicates.add(cb.ge(recommendationCount, filters.minRecommendations().longValue()));
            }
            if (includePrice && filters.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("priceFrom"), filters.maxPrice()));
                predicates.add(cb.notEqual(root.get("priceUnit"), PriceUnit.ON_REQUEST));
            }

            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                List<jakarta.persistence.criteria.Order> orders = new ArrayList<>();
                // Availability has priority over every requested sort.
                orders.add(cb.asc(cb.<Integer>selectCase().when(availableNow, 0).otherwise(1)));
                switch (filters.sort()) {
                    case PRICE_LOW -> {
                        orders.add(cb.asc(cb.<Integer>selectCase().when(cb.isNull(root.get("priceFrom")), 1).otherwise(0)));
                        orders.add(cb.asc(root.get("priceFrom")));
                    }
                    case EXPERIENCE -> orders.add(cb.desc(root.get("experienceYears")));
                    case NEWEST -> orders.add(cb.desc(root.get("createdAt")));
                    case RECOMMENDED -> { }
                }
                // Recommendation count breaks ties in every sort (and is the primary recommended order).
                orders.add(cb.desc(recommendationCount));
                orders.add(cb.asc(root.get("id")));
                query.orderBy(orders);
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static jakarta.persistence.criteria.Subquery<Long> recommendationCount(
        jakarta.persistence.criteria.CriteriaQuery<?> query,
        jakarta.persistence.criteria.Root<Provider> root,
        jakarta.persistence.criteria.CriteriaBuilder cb
    ) {
        var subquery = query.subquery(Long.class);
        var recommendation = subquery.from(Recommendation.class);
        subquery.select(cb.count(recommendation));
        subquery.where(cb.equal(recommendation.get("provider"), root));
        return subquery;
    }
}
