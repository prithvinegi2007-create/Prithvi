package com.localservicesfinder.auth.controller;

import com.localservicesfinder.auth.dto.ForgotPasswordForm;
import com.localservicesfinder.auth.dto.ResetPasswordForm;
import com.localservicesfinder.auth.service.PasswordResetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Locale;

@Controller
public class PasswordResetController {

    private final PasswordResetService passwordResetService;
    private final String configuredBaseUrl;

    public PasswordResetController(
        PasswordResetService passwordResetService,
        @Value("${app.base-url:http://localhost:8080}") String configuredBaseUrl
    ) {
        this.passwordResetService = passwordResetService;
        this.configuredBaseUrl = configuredBaseUrl.endsWith("/")
            ? configuredBaseUrl.substring(0, configuredBaseUrl.length() - 1)
            : configuredBaseUrl;
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordForm(Model model) {
        model.addAttribute("forgotPasswordForm", new ForgotPasswordForm());
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgotPasswordSubmit(
        @Valid @ModelAttribute("forgotPasswordForm") ForgotPasswordForm form,
        BindingResult bindingResult,
        HttpServletRequest request,
        HttpServletResponse response,
        Locale locale,
        Model model
    ) {
        if (bindingResult.hasErrors()) {
            return "auth/forgot-password";
        }

        PasswordResetService.RequestResetResult result = passwordResetService.requestPasswordReset(
            form.getEmail(),
            request.getRemoteAddr(),
            configuredBaseUrl,
            locale
        );

        if (result == PasswordResetService.RequestResetResult.RATE_LIMITED) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            model.addAttribute("rateLimited", true);
            return "auth/forgot-password";
        }

        return "redirect:/forgot-password?sent";
    }

    @GetMapping("/reset-password")
    public String resetPasswordForm(
        @RequestParam(value = "token", required = false) String token,
        Model model
    ) {
        if (!passwordResetService.isTokenValid(token)) {
            model.addAttribute("invalidToken", true);
            return "auth/reset-password";
        }

        ResetPasswordForm form = new ResetPasswordForm();
        form.setToken(token);
        model.addAttribute("resetPasswordForm", form);
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPasswordSubmit(
        @Valid @ModelAttribute("resetPasswordForm") ResetPasswordForm form,
        BindingResult bindingResult,
        Model model
    ) {
        if (bindingResult.hasErrors()) {
            if (!passwordResetService.isTokenValid(form.getToken())) {
                model.addAttribute("invalidToken", true);
            }
            return "auth/reset-password";
        }

        boolean updated = passwordResetService.resetPassword(form.getToken(), form.getPassword());
        if (!updated) {
            model.addAttribute("invalidToken", true);
            return "auth/reset-password";
        }

        return "redirect:/login?resetSuccess";
    }
}
