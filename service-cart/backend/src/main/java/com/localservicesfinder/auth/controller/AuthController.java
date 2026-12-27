package com.localservicesfinder.auth.controller;

import com.localservicesfinder.auth.dto.RegistrationForm;
import com.localservicesfinder.auth.service.AuthService;
import com.localservicesfinder.auth.service.SafeRedirectValidator;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private final AuthService authService;
    private final SafeRedirectValidator safeRedirectValidator;

    public AuthController(AuthService authService, SafeRedirectValidator safeRedirectValidator) {
        this.authService = authService;
        this.safeRedirectValidator = safeRedirectValidator;
    }

    @GetMapping("/login")
    public String loginForm(@RequestParam(value = "next", required = false) String next, Model model) {
        String safeNext = safeRedirectValidator.sanitizeInternalPath(next);
        model.addAttribute("safeNext", safeNext);
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("registrationForm", new RegistrationForm());
        model.addAttribute("localities", authService.listLocalities());
        return "auth/register";
    }

    @PostMapping("/register")
    public String registerSubmit(
        @Valid @ModelAttribute("registrationForm") RegistrationForm registrationForm,
        BindingResult bindingResult,
        Model model
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("localities", authService.listLocalities());
            return "auth/register";
        }

        AuthService.RegistrationResult result = authService.register(registrationForm);
        if (!result.ok()) {
            bindingResult.rejectValue(result.errorField(), result.errorCode());
            model.addAttribute("localities", authService.listLocalities());
            return "auth/register";
        }

        return "redirect:/login?registered";
    }
}
