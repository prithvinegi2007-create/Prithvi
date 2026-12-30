package com.localservicesfinder.provider.service;

import com.localservicesfinder.auth.entity.User;
import com.localservicesfinder.auth.entity.UserRole;
import com.localservicesfinder.auth.repository.UserRepository;
import com.localservicesfinder.auth.service.CustomUserPrincipal;
import com.localservicesfinder.common.entity.Locality;
import com.localservicesfinder.common.repository.LocalityRepository;
import com.localservicesfinder.provider.dto.AvailabilityForm;
import com.localservicesfinder.provider.dto.ProviderDashboardView;
import com.localservicesfinder.provider.dto.ProviderProfileForm;
import com.localservicesfinder.provider.dto.PublicProviderView;
import com.localservicesfinder.provider.entity.Category;
import com.localservicesfinder.provider.entity.Provider;
import com.localservicesfinder.provider.entity.ProviderStatus;
import com.localservicesfinder.provider.entity.Skill;
import com.localservicesfinder.provider.repository.CategoryRepository;
import com.localservicesfinder.provider.repository.ProviderRepository;
import com.localservicesfinder.provider.repository.SkillRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProviderService {

    public static final int MAX_SKILLS = 10;
    public static final int MAX_SKILL_LENGTH = 30;

    private final ProviderRepository providerRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final LocalityRepository localityRepository;
    private final SkillRepository skillRepository;

    public ProviderService(
        ProviderRepository providerRepository,
        UserRepository userRepository,
        CategoryRepository categoryRepository,
        LocalityRepository localityRepository,
        SkillRepository skillRepository
    ) {
        this.providerRepository = providerRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.localityRepository = localityRepository;
        this.skillRepository = skillRepository;
    }

    @Transactional(readOnly = true)
    public List<Category> listCategories() {
        return categoryRepository.findAllByActiveTrueOrderByNameEnAsc();
    }

    @Transactional(readOnly = true)
    public List<Locality> listLocalities() {
        return localityRepository.findAllByActiveTrueOrderByNameAsc();
    }

    public boolean isEffectivelyBusy(Provider provider) {
        return isEffectivelyBusy(provider, LocalDate.now());
    }

    /**
     * Single source of truth for provider availability at query time.
     * A provider is busy only if busy is true and (busy_until is null or today <= busy_until).
     */
    public boolean isEffectivelyBusy(Provider provider, LocalDate today) {
        if (provider == null || !provider.isBusy()) {
            return false;
        }
        LocalDate busyUntil = provider.getBusyUntil();
        return busyUntil == null || !today.isAfter(busyUntil);
    }

    @Transactional(readOnly = true)
    public Optional<ProviderDashboardView> getDashboardView(Long userId) {
        return providerRepository.findWithDetailsByUserId(userId)
            .map(this::toDashboardView);
    }

    @Transactional(readOnly = true)
    public ProviderProfileForm loadProfileFormForUser(Long userId) {
        User user = requireProviderUser(userId);
        Optional<Provider> existing = providerRepository.findWithDetailsByUserId(userId);
        ProviderProfileForm form = new ProviderProfileForm();
        if (existing.isEmpty()) {
            if (user.getLocality() != null) {
                form.setLocalityId(user.getLocality().getId());
            }
            return form;
        }

        Provider provider = existing.get();
        verifyOwnership(provider, userId);
        form.setCategoryId(provider.getCategory().getId());
        form.setLocalityId(provider.getLocality().getId());
        form.setExperienceYears(provider.getExperienceYears());
        form.setDescription(provider.getDescription());
        form.setPriceFrom(provider.getPriceFrom());
        form.setPriceUnit(provider.getPriceUnit());
        form.setPhone(provider.getPhone());
        form.setSkillsText(provider.getSkills().stream()
            .map(Skill::getName)
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .collect(Collectors.joining(", ")));
        return form;
    }

    @Transactional
    public SaveResult saveOwnProfile(Long userId, ProviderProfileForm form) {
        User user = requireProviderUser(userId);
        Optional<Provider> existing = providerRepository.findWithDetailsByUserId(userId);
        Provider provider;
        if (existing.isPresent()) {
            provider = existing.get();
            verifyOwnership(provider, userId);
        } else {
            provider = new Provider();
            provider.setUser(user);
            provider.setStatus(ProviderStatus.PENDING);
        }
        return applyAndSaveProfile(provider, form);
    }

    @Transactional
    public SaveResult updateProfileById(Long providerId, Long actingUserId, ProviderProfileForm form) {
        requireProviderUser(actingUserId);
        Provider provider = providerRepository.findWithDetailsById(providerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        verifyOwnership(provider, actingUserId);
        return applyAndSaveProfile(provider, form);
    }

    @Transactional
    public void updateAvailability(Long userId, AvailabilityForm form) {
        requireProviderUser(userId);
        Provider provider = providerRepository.findWithDetailsByUserId(userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        verifyOwnership(provider, userId);

        boolean busy = form.isBusy();
        provider.setBusy(busy);
        provider.setBusyUntil(busy ? form.getBusyUntil() : null);
        providerRepository.save(provider);
    }

    @Transactional(readOnly = true)
    public PublicProviderView getPublicProfile(Long providerId, CustomUserPrincipal viewer) {
        Provider provider = providerRepository.findWithDetailsById(providerId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        boolean isApproved = provider.getStatus() == ProviderStatus.APPROVED;
        boolean isBlocked = provider.getUser().isBlocked();
        boolean isOwner = viewer != null && provider.getUser().getId().equals(viewer.getId());
        boolean isAdmin = viewer != null && viewer.getRole() == UserRole.ADMIN;

        if ((isBlocked && !isAdmin) || (!isApproved && !isOwner && !isAdmin)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        List<String> sortedSkills = provider.getSkills().stream()
            .map(Skill::getName)
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();

        return new PublicProviderView(
            provider.getId(),
            provider.getUser().getName(),
            provider.getCategory().getNameEn(),
            provider.getCategory().getNameHi(),
            provider.getLocality().getName(),
            provider.getExperienceYears(),
            provider.getDescription(),
            provider.getPriceFrom(),
            provider.getPriceUnit(),
            provider.getStatus(),
            provider.isCheckedByAdmin(),
            isEffectivelyBusy(provider),
            provider.getBusyUntil(),
            sortedSkills
        );
    }

    private SaveResult applyAndSaveProfile(Provider provider, ProviderProfileForm form) {
        Category category = categoryRepository.findById(form.getCategoryId()).orElse(null);
        if (category == null) {
            return SaveResult.error("categoryId", "validation.provider.category.required");
        }

        Locality locality = localityRepository.findById(form.getLocalityId()).orElse(null);
        if (locality == null) {
            return SaveResult.error("localityId", "validation.provider.locality.required");
        }

        SkillParseResult skillResult = parseSkills(form.getSkillsText());
        if (!skillResult.ok()) {
            return SaveResult.error("skillsText", skillResult.errorCode());
        }

        Set<Skill> resolvedSkills = new LinkedHashSet<>();
        for (String skillName : skillResult.skills()) {
            Skill skill = skillRepository.findByNameIgnoreCase(skillName)
                .orElseGet(() -> skillRepository.save(new Skill(skillName)));
            resolvedSkills.add(skill);
        }

        provider.setCategory(category);
        provider.setLocality(locality);
        provider.setExperienceYears(form.getExperienceYears());
        provider.setDescription(form.getDescription().trim());
        boolean priceOnRequest = form.getPriceUnit() == null
            || form.getPriceUnit() == com.localservicesfinder.provider.entity.PriceUnit.ON_REQUEST
            || form.getPriceFrom() == null;
        provider.setPriceFrom(priceOnRequest ? null : form.getPriceFrom());
        provider.setPriceUnit(priceOnRequest ? com.localservicesfinder.provider.entity.PriceUnit.ON_REQUEST : form.getPriceUnit());
        provider.setPhone(trimToNull(form.getPhone()));
        provider.getSkills().clear();
        provider.getSkills().addAll(resolvedSkills);

        Provider saved = providerRepository.save(provider);
        return SaveResult.success(saved.getId());
    }

    private SkillParseResult parseSkills(String raw) {
        if (raw == null || raw.isBlank()) {
            return SkillParseResult.success(List.of());
        }
        String[] parts = raw.split(",");
        Map<String, String> uniqueByLower = new LinkedHashMap<>();
        for (String part : parts) {
            String trimmed = part.trim().replaceAll("\\s+", " ");
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.length() > MAX_SKILL_LENGTH) {
                return SkillParseResult.error("validation.provider.skills.maxItemLength");
            }
            uniqueByLower.putIfAbsent(trimmed.toLowerCase(), trimmed);
            if (uniqueByLower.size() > MAX_SKILLS) {
                return SkillParseResult.error("validation.provider.skills.maxCount");
            }
        }
        return SkillParseResult.success(new ArrayList<>(uniqueByLower.values()));
    }

    private User requireProviderUser(Long userId) {
        User user = userRepository.findWithLocalityById(userId)
            .orElseThrow(() -> new AccessDeniedException("User not found"));
        if (user.getRole() != UserRole.PROVIDER) {
            throw new AccessDeniedException("Only PROVIDER accounts can manage provider profiles");
        }
        return user;
    }

    private void verifyOwnership(Provider provider, Long actingUserId) {
        if (!provider.getUser().getId().equals(actingUserId)) {
            throw new AccessDeniedException("Cannot modify another provider's profile");
        }
    }

    private ProviderDashboardView toDashboardView(Provider provider) {
        List<String> sortedSkills = provider.getSkills().stream()
            .map(Skill::getName)
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
        return new ProviderDashboardView(
            provider.getId(),
            provider.getUser().getName(),
            provider.getCategory().getNameEn(),
            provider.getCategory().getNameHi(),
            provider.getLocality().getName(),
            provider.getExperienceYears(),
            provider.getDescription(),
            provider.getPriceFrom(),
            provider.getPriceUnit(),
            provider.getPhone(),
            provider.getStatus(),
            provider.getRejectReason(),
            provider.isCheckedByAdmin(),
            isEffectivelyBusy(provider),
            provider.isBusy(),
            provider.getBusyUntil(),
            sortedSkills
        );
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record SkillParseResult(boolean ok, List<String> skills, String errorCode) {
        static SkillParseResult success(List<String> skills) {
            return new SkillParseResult(true, skills, null);
        }

        static SkillParseResult error(String code) {
            return new SkillParseResult(false, List.of(), code);
        }
    }

    public record SaveResult(boolean ok, Long providerId, String errorField, String errorCode) {
        public static SaveResult success(Long providerId) {
            return new SaveResult(true, providerId, null, null);
        }

        public static SaveResult error(String field, String code) {
            return new SaveResult(false, null, field, code);
        }
    }
}
