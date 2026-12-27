package com.localservicesfinder.auth.service;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.LocaleResolver;

import java.io.IOException;
import java.util.Locale;

@Component
public class AuthSuccessHandler implements AuthenticationSuccessHandler {

    private final LoginRateLimiter loginRateLimiter;
    private final SafeRedirectValidator safeRedirectValidator;
    private final LocaleResolver localeResolver;
    private final RequestCache requestCache = new HttpSessionRequestCache();

    public AuthSuccessHandler(
        LoginRateLimiter loginRateLimiter,
        SafeRedirectValidator safeRedirectValidator,
        LocaleResolver localeResolver
    ) {
        this.loginRateLimiter = loginRateLimiter;
        this.safeRedirectValidator = safeRedirectValidator;
        this.localeResolver = localeResolver;
    }

    @Override
    public void onAuthenticationSuccess(
        HttpServletRequest request,
        HttpServletResponse response,
        Authentication authentication
    ) throws IOException, ServletException {
        loginRateLimiter.reset(authentication.getName(), request.getRemoteAddr());

        if (authentication.getPrincipal() instanceof CustomUserPrincipal principal) {
            localeResolver.setLocale(request, response, Locale.forLanguageTag(principal.getLanguage()));
        }

        String next = safeRedirectValidator.sanitizeInternalPath(request.getParameter("next"));
        if (next != null && !next.startsWith("/login") && !next.startsWith("/register")) {
            requestCache.removeRequest(request, response);
            response.sendRedirect(next);
            return;
        }

        SavedRequest savedRequest = requestCache.getRequest(request, response);
        if (savedRequest != null) {
            String target = safeRedirectValidator.extractSafeSavedPath(savedRequest.getRedirectUrl(), request);
            requestCache.removeRequest(request, response);
            if (target != null && !target.startsWith("/login") && !target.startsWith("/register")) {
                response.sendRedirect(target);
                return;
            }
        }

        response.sendRedirect("/");
    }
}
