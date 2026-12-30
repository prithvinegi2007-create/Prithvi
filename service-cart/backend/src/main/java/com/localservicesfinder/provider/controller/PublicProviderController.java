package com.localservicesfinder.provider.controller;

import com.localservicesfinder.auth.service.CustomUserPrincipal;
import com.localservicesfinder.gallery.service.WorkPhotoService;
import com.localservicesfinder.chat.service.ChatService;
import com.localservicesfinder.provider.dto.PublicProviderView;
import com.localservicesfinder.provider.service.ProviderService;
import com.localservicesfinder.recommendation.service.RecommendationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Controller
public class PublicProviderController {

    private final ProviderService providerService;
    private final WorkPhotoService workPhotoService;
    private final RecommendationService recommendationService;
    private final ChatService chatService;

    public PublicProviderController(
        ProviderService providerService,
        WorkPhotoService workPhotoService,
        RecommendationService recommendationService,
        ChatService chatService
    ) {
        this.providerService = providerService;
        this.workPhotoService = workPhotoService;
        this.recommendationService = recommendationService;
        this.chatService = chatService;
    }

    @GetMapping("/providers/{id}")
    public String viewProvider(
        @PathVariable("id") Long id,
        @AuthenticationPrincipal CustomUserPrincipal principal,
        @RequestParam(defaultValue = "0") int recommendationPage,
        Model model
    ) {
        PublicProviderView provider = providerService.getPublicProfile(id, principal);
        model.addAttribute("provider", provider);
        var photos = workPhotoService.listPublicPhotos(id);
        model.addAttribute("photos", photos);
        model.addAttribute("ogTitle", provider.providerName() + " | ServiceKart");
        model.addAttribute("ogDescription", provider.description());
        if (!photos.isEmpty()) {
            String imageUrl = photos.getFirst().imageUrl();
            model.addAttribute("ogImage", imageUrl.startsWith("/")
                ? ServletUriComponentsBuilder.fromCurrentContextPath().path(imageUrl).toUriString()
                : imageUrl);
        }
        var recommendations = recommendationService.listPublicPage(id, principal == null ? null : principal.getId(), recommendationPage);
        model.addAttribute("recommendations", recommendations);
        model.addAttribute("recommendationCount", recommendations.getTotalElements());
        chatService.usualReplyEstimate(id).ifPresent(estimate -> model.addAttribute("usualReplyEstimate", estimate));
        return "provider/public-profile";
    }
}
