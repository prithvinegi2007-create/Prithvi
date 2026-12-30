package com.localservicesfinder.search;

import com.localservicesfinder.common.entity.Locality;
import com.localservicesfinder.common.repository.LocalityRepository;
import com.localservicesfinder.gallery.repository.WorkPhotoRepository;
import com.localservicesfinder.provider.entity.Category;
import com.localservicesfinder.provider.entity.PriceUnit;
import com.localservicesfinder.provider.entity.Provider;
import com.localservicesfinder.provider.entity.Skill;
import com.localservicesfinder.provider.repository.CategoryRepository;
import com.localservicesfinder.provider.repository.ProviderRepository;
import com.localservicesfinder.provider.repository.SkillRepository;
import com.localservicesfinder.recommendation.repository.RecommendationRepository;
import org.springframework.context.MessageSource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ProviderSearchService {
    public static final int PAGE_SIZE = 10;
    private static final List<String> RELAX_ORDER = List.of("price", "recommendations", "checked", "experience", "available", "skill", "locality", "category");

    private final ProviderRepository providerRepository;
    private final CategoryRepository categoryRepository;
    private final LocalityRepository localityRepository;
    private final SkillRepository skillRepository;
    private final RecommendationRepository recommendationRepository;
    private final WorkPhotoRepository workPhotoRepository;
    private final MessageSource messageSource;

    public ProviderSearchService(ProviderRepository providerRepository, CategoryRepository categoryRepository,
        LocalityRepository localityRepository, SkillRepository skillRepository,
        RecommendationRepository recommendationRepository, WorkPhotoRepository workPhotoRepository,
        MessageSource messageSource) {
        this.providerRepository = providerRepository;
        this.categoryRepository = categoryRepository;
        this.localityRepository = localityRepository;
        this.skillRepository = skillRepository;
        this.recommendationRepository = recommendationRepository;
        this.workPhotoRepository = workPhotoRepository;
        this.messageSource = messageSource;
    }

    @Transactional(readOnly = true)
    public SearchPage search(String category, String locality, String available, String skill, String maxPrice,
        String minExperience, String checked, String minRecommendations, String sort, String page, Locale locale) {
        ProviderSearchFilters filters = normalize(category, locality, available, skill, maxPrice, minExperience,
            checked, minRecommendations, sort, page);
        LocalDate today = LocalDate.now();
        Specification<Provider> specification = ProviderSearchSpecifications.publicSearch(filters, today, true);
        Page<Provider> matching = providerRepository.findAll(specification,
            PageRequest.of(filters.page(), PAGE_SIZE));

        List<Long> ids = matching.getContent().stream().map(Provider::getId).toList();
        if (ids.isEmpty()) {
            return finishEmpty(matching, filters, today);
        }

        // Fetch only this page's card relations in three bulk queries, independent of result count.
        Map<Long, Provider> detailsById = new HashMap<>();
        providerRepository.findAllByIdIn(ids).forEach(provider -> detailsById.put(provider.getId(), provider));
        Map<Long, Long> recommendationCounts = new HashMap<>();
        recommendationRepository.countsByProviderIds(ids).forEach(row -> recommendationCounts.put((Long) row[0], (Long) row[1]));
        Map<Long, String> firstPhotoByProvider = new HashMap<>();
        workPhotoRepository.findFirstThumbnailsByProviderIds(ids).forEach(row -> firstPhotoByProvider.put((Long) row[0], (String) row[1]));

        Page<ProviderSearchCard> cards = matching.map(provider -> toCard(
            detailsById.get(provider.getId()), recommendationCounts.getOrDefault(provider.getId(), 0L),
            firstPhotoByProvider.get(provider.getId()), locale));
        long requestOnly = filters.maxPrice() == null ? 0 : countOnRequest(filters, today);
        return new SearchPage(cards, filters, requestOnly, null, 0);
    }

    /** Backward-compatible service entry point used by existing callers. */
    @Transactional(readOnly = true)
    public Page<ProviderSearchCard> search(String category, String locality, String available, String skill, int page, Locale locale) {
        return search(category, locality, available, skill, null, null, null, null, null,
            Integer.toString(Math.max(page, 0)), locale).results();
    }

    private SearchPage finishEmpty(Page<Provider> empty, ProviderSearchFilters filters, LocalDate today) {
        long requestOnly = filters.maxPrice() == null ? 0 : countOnRequest(filters, today);
        String relaxKey = null;
        long relaxCount = 0;
        if (empty.getTotalElements() == 0) {
            for (String field : RELAX_ORDER) {
                if (!isActive(filters, field)) continue;
                long possible = providerRepository.count(ProviderSearchSpecifications.publicSearch(filters.without(field), today, true));
                if (possible > 0) {
                    relaxKey = "search.relax." + field;
                    relaxCount = possible;
                    break;
                }
            }
        }
        return new SearchPage(new PageImpl<>(List.of(), empty.getPageable(), empty.getTotalElements()),
            filters, requestOnly, relaxKey, relaxCount);
    }

    private long countOnRequest(ProviderSearchFilters filters, LocalDate today) {
        Specification<Provider> base = ProviderSearchSpecifications.publicSearch(filters, today, false);
        return providerRepository.count(base.and((root, query, cb) -> cb.equal(root.get("priceUnit"), PriceUnit.ON_REQUEST)));
    }

    private boolean isActive(ProviderSearchFilters f, String field) {
        return switch (field) {
            case "category" -> f.categoryId() != null;
            case "locality" -> f.localityId() != null;
            case "available" -> f.available() != null;
            case "skill" -> f.skillId() != null;
            case "price" -> f.maxPrice() != null;
            case "experience" -> f.minExperience() != null;
            case "checked" -> f.checked() != null;
            case "recommendations" -> f.minRecommendations() != null;
            default -> false;
        };
    }

    public ProviderSearchFilters normalize(String category, String locality, String available, String skill,
        String maxPrice, String minExperience, String checked, String minRecommendations, String sort, String page) {
        Category c = resolveCategory(category);
        Locality l = resolveLocality(locality);
        Skill s = resolveSkill(skill);
        Boolean a = parseAvailability(available);
        Integer p = parseBoundedInt(maxPrice, 0, 1_000_000);
        Integer e = parseBoundedInt(minExperience, 0, 60);
        Integer r = parseBoundedInt(minRecommendations, 1, 50);
        Boolean ch = "true".equalsIgnoreCase(trim(checked)) ? true : null;
        SearchSort order = SearchSort.from(trim(sort) == null ? "recommended" : trim(sort));
        int pageNumber = parseBoundedInt(page, 0, 100_000) == null ? 0 : parseBoundedInt(page, 0, 100_000);
        return new ProviderSearchFilters(
            c == null ? null : c.getId(), l == null ? null : l.getId(), a, s == null ? null : s.getId(), p, e, ch, r,
            order, pageNumber,
            c == null ? "" : c.getId().toString(), l == null ? "" : l.getId().toString(),
            a == null ? "" : a.toString(), s == null ? "" : s.getName(), p == null ? "" : p.toString(),
            e == null ? "" : e.toString(), ch == null ? "" : "true", r == null ? "" : r.toString(), order.parameter());
    }

    public List<Category> listCategories() { return categoryRepository.findAllByActiveTrueOrderByNameEnAsc(); }
    public List<Locality> listLocalities() { return localityRepository.findAllByActiveTrueOrderByNameAsc(); }
    public List<Skill> listSkills() { return skillRepository.findAll(Sort.by(Sort.Direction.ASC, "name")); }

    private ProviderSearchCard toCard(Provider provider, long count, String firstPhotoUrl, Locale locale) {
        boolean busy = provider.isBusy() && (provider.getBusyUntil() == null || !LocalDate.now().isAfter(provider.getBusyUntil()));
        List<String> skills = provider.getSkills().stream().map(Skill::getName).sorted(String.CASE_INSENSITIVE_ORDER).limit(3).toList();
        Category category = provider.getCategory();
        String categoryName = "hi".equals(locale.getLanguage()) ? category.getNameHi() : category.getNameEn();
        String availabilityLabel = messageSource.getMessage(busy ? "provider.availability.busy" : "provider.availability.available", null, locale);
        return new ProviderSearchCard(provider.getId(), provider.getUser().getName(), categoryName,
            provider.getLocality().getName(), provider.getExperienceYears(), provider.getPriceFrom(), provider.getPriceUnit(),
            skills, count, availabilityLabel, busy, provider.isCheckedByAdmin(), firstPhotoUrl);
    }

    private Category resolveCategory(String raw) {
        String value = trim(raw);
        if (value == null) return null;
        Long id = parseId(value);
        if (id != null) return categoryRepository.findById(id).filter(Category::isActive).orElse(null);
        return categoryRepository.findByNameEnIgnoreCase(value).or(() -> categoryRepository.findByNameHiIgnoreCase(value)).filter(Category::isActive).orElse(null);
    }
    private Locality resolveLocality(String raw) {
        String value = trim(raw);
        if (value == null) return null;
        Long id = parseId(value);
        if (id != null) return localityRepository.findById(id).filter(Locality::isActive).orElse(null);
        return localityRepository.findByNameIgnoreCase(value).filter(Locality::isActive).orElse(null);
    }
    private Skill resolveSkill(String raw) {
        String value = trim(raw);
        if (value == null) return null;
        Long id = parseId(value);
        if (id != null) return skillRepository.findById(id).orElse(null);
        return skillRepository.findByNameIgnoreCase(value).orElse(null);
    }
    private Boolean parseAvailability(String raw) {
        String value = trim(raw);
        if (value == null) return null;
        if ("true".equalsIgnoreCase(value) || "available".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value) || "busy".equalsIgnoreCase(value)) return false;
        return null;
    }
    private Integer parseBoundedInt(String raw, int min, int max) {
        String value = trim(raw);
        if (value == null) return null;
        try { int parsed = Integer.parseInt(value); return parsed >= min && parsed <= max ? parsed : null; }
        catch (NumberFormatException ignored) { return null; }
    }
    private Long parseId(String value) { try { return Long.parseLong(value); } catch (NumberFormatException ignored) { return null; } }
    private String trim(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    public record SearchPage(Page<ProviderSearchCard> results, ProviderSearchFilters filters,
                             long onRequestExcludedCount, String relaxMessageKey, long relaxCount) {}
}
