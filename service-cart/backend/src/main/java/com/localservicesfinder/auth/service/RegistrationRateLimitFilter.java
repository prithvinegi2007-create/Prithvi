package com.localservicesfinder.auth.service;

import com.localservicesfinder.common.service.SharedRateLimitStore;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import org.springframework.context.MessageSource;
import org.springframework.web.servlet.LocaleResolver;
import java.time.Clock;
import java.time.Duration;

@Component
public class RegistrationRateLimitFilter extends OncePerRequestFilter {
    private final SharedRateLimitStore rateLimits;
    private final MessageSource messages;
    private final LocaleResolver locales;
    private final Clock clock = Clock.systemUTC();

    public RegistrationRateLimitFilter(SharedRateLimitStore rateLimits, MessageSource messages, LocaleResolver locales) {
        this.rateLimits = rateLimits;
        this.messages = messages;
        this.locales = locales;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
        throws ServletException, IOException {
        if ("POST".equalsIgnoreCase(request.getMethod())
            && ("/register".equals(request.getServletPath()) || "/register".equals(request.getRequestURI()))) {
            String ip = request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
            if (!rateLimits.tryConsume("registration-ip", ip, 10, Duration.ofHours(1), clock.instant())) {
                response.setStatus(429);
                response.setContentType("text/plain;charset=UTF-8");
                response.getWriter().write(messages.getMessage("auth.register.rateLimited",null,locales.resolveLocale(request)));
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
