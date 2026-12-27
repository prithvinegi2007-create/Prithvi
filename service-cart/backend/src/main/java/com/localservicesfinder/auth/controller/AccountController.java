package com.localservicesfinder.auth.controller;

import com.localservicesfinder.auth.dto.LanguagePreferenceForm;
import com.localservicesfinder.auth.entity.User;
import com.localservicesfinder.auth.service.AuthService;
import com.localservicesfinder.auth.service.CustomUserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;

@Controller
@RequestMapping("/account")
public class AccountController {

    private final AuthService authService;
    private final LocaleResolver localeResolver;

    public AccountController(AuthService authService, LocaleResolver localeResolver) {
        this.authService = authService;
        this.localeResolver = localeResolver;
    }

    @GetMapping
    public String account(@AuthenticationPrincipal CustomUserPrincipal principal, Model model) {
        User user = authService.getRequiredUser(principal.getId());
        LanguagePreferenceForm form = new LanguagePreferenceForm();
        form.setLanguage(user.getLanguage());
        populateSummary(model, user);
        model.addAttribute("languageForm", form);
        return "auth/account";
    }

    @PostMapping("/language")
    public String updateLanguage(
        @AuthenticationPrincipal CustomUserPrincipal principal,
        @Valid @ModelAttribute("languageForm") LanguagePreferenceForm form,
        BindingResult bindingResult,
        HttpServletRequest request,
        HttpServletResponse response,
        Model model
    ) {
        if (bindingResult.hasErrors()) {
            User user = authService.getRequiredUser(principal.getId());
            populateSummary(model, user);
            return "auth/account";
        }

        authService.updateLanguage(principal.getId(), form.getLanguage());
        localeResolver.setLocale(request, response, Locale.forLanguageTag(form.getLanguage()));
        return "redirect:/account?updated";
    }

    private void populateSummary(Model model, User user) {
        model.addAttribute("userName", user.getName());
        model.addAttribute("userEmail", user.getEmail());
        model.addAttribute("userRole", user.getRole().name());
        model.addAttribute("userLocality", user.getLocality() != null ? user.getLocality().getName() : "-");
    }
}
