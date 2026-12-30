package com.localservicesfinder.provider.controller;

import com.localservicesfinder.auth.service.CustomUserPrincipal;
import com.localservicesfinder.gallery.service.GalleryException;
import com.localservicesfinder.gallery.service.WorkPhotoService;
import com.localservicesfinder.provider.dto.AvailabilityForm;
import com.localservicesfinder.provider.dto.ProviderDashboardView;
import com.localservicesfinder.provider.dto.ProviderProfileForm;
import com.localservicesfinder.provider.entity.PriceUnit;
import com.localservicesfinder.provider.service.ProviderService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

@Controller
@RequestMapping("/provider")
@PreAuthorize("hasRole('PROVIDER')")
public class ProviderDashboardController {

    private final ProviderService providerService;
    private final WorkPhotoService workPhotoService;

    public ProviderDashboardController(ProviderService providerService, WorkPhotoService workPhotoService) {
        this.providerService = providerService;
        this.workPhotoService = workPhotoService;
    }

    @GetMapping("/dashboard")
    public String dashboard(
        @AuthenticationPrincipal CustomUserPrincipal principal,
        @RequestParam(required = false) String photoError,
        Model model
    ) {
        Optional<ProviderDashboardView> profileOpt = providerService.getDashboardView(principal.getId());
        if (profileOpt.isPresent()) {
            ProviderDashboardView profile = profileOpt.get();
            AvailabilityForm availabilityForm = new AvailabilityForm();
            availabilityForm.setBusy(profile.busyFlag());
            availabilityForm.setBusyUntil(profile.busyUntil());
            model.addAttribute("profile", profile);
            model.addAttribute("availabilityForm", availabilityForm);
            model.addAttribute("photos", workPhotoService.listOwnPhotos(principal.getId()));
        } else {
            model.addAttribute("profile", null);
        }
        model.addAttribute("photoError", safePhotoError(photoError));
        return "provider/dashboard";
    }

    @PostMapping("/photos")
    public String uploadPhoto(
        @AuthenticationPrincipal CustomUserPrincipal principal,
        @RequestParam("photo") MultipartFile photo,
        @RequestParam(required = false) String caption,
        @RequestParam(defaultValue = "false") boolean photoConsent
    ) {
        try {
            workPhotoService.upload(principal.getId(), photo, caption, photoConsent);
            return "redirect:/provider/dashboard?photoAdded";
        } catch (GalleryException exception) {
            return "redirect:/provider/dashboard?photoError=" + safePhotoError(exception.getCode());
        }
    }

    @PostMapping("/photos/{id}/delete")
    public String deletePhoto(
        @AuthenticationPrincipal CustomUserPrincipal principal,
        @PathVariable Long id
    ) {
        try {
            workPhotoService.delete(principal.getId(), id);
            return "redirect:/provider/dashboard?photoDeleted";
        } catch (GalleryException exception) {
            return "redirect:/provider/dashboard?photoError=" + safePhotoError(exception.getCode());
        }
    }

    private String safePhotoError(String code) {
        if (code == null) return "";
        return switch (code) {
            case "empty", "tooLarge", "unsupported", "processing", "storage", "maxPhotos", "rateLimit",
                "captionTooLong", "profileMissing", "delete", "consentRequired", "notApproved" -> code;
            default -> "processing";
        };
    }

    @GetMapping("/profile")
    public String profileForm(@AuthenticationPrincipal CustomUserPrincipal principal, Model model) {
        ProviderProfileForm form = providerService.loadProfileFormForUser(principal.getId());
        boolean isEdit = providerService.getDashboardView(principal.getId()).isPresent();
        populateFormModel(model, form, isEdit);
        return "provider/profile-form";
    }

    @PostMapping("/profile")
    public String saveProfile(
        @AuthenticationPrincipal CustomUserPrincipal principal,
        @Valid @ModelAttribute("profileForm") ProviderProfileForm profileForm,
        BindingResult bindingResult,
        Model model
    ) {
        boolean isEdit = providerService.getDashboardView(principal.getId()).isPresent();
        if (bindingResult.hasErrors()) {
            populateFormModel(model, profileForm, isEdit);
            return "provider/profile-form";
        }

        ProviderService.SaveResult result = providerService.saveOwnProfile(principal.getId(), profileForm);
        if (!result.ok()) {
            bindingResult.rejectValue(result.errorField(), result.errorCode());
            populateFormModel(model, profileForm, isEdit);
            return "provider/profile-form";
        }

        return "redirect:/provider/dashboard?saved";
    }

    @PostMapping("/availability")
    public String updateAvailability(
        @AuthenticationPrincipal CustomUserPrincipal principal,
        @Valid @ModelAttribute("availabilityForm") AvailabilityForm availabilityForm,
        BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            return "redirect:/provider/dashboard?availabilityError";
        }
        providerService.updateAvailability(principal.getId(), availabilityForm);
        return "redirect:/provider/dashboard?availabilityUpdated";
    }

    private void populateFormModel(Model model, ProviderProfileForm form, boolean isEdit) {
        model.addAttribute("profileForm", form);
        model.addAttribute("isEdit", isEdit);
        model.addAttribute("categories", providerService.listCategories());
        model.addAttribute("localities", providerService.listLocalities());
        model.addAttribute("priceUnits", PriceUnit.values());
    }
}
