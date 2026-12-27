package com.localservicesfinder.auth.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class AuthFailureHandler implements AuthenticationFailureHandler {

    private final LoginRateLimiter loginRateLimiter;

    public AuthFailureHandler(LoginRateLimiter loginRateLimiter) {
        this.loginRateLimiter = loginRateLimiter;
    }

    @Override
    public void onAuthenticationFailure(
        HttpServletRequest request,
        HttpServletResponse response,
        AuthenticationException exception
    ) throws IOException {
        if (exception instanceof DisabledException) {
            response.sendRedirect("/login?blocked");
            return;
        }

        String email = request.getParameter("username");
        String ip = request.getRemoteAddr();
        loginRateLimiter.recordFailure(email, ip);

        if (loginRateLimiter.isLocked(email, ip)) {
            response.sendRedirect("/login?locked");
            return;
        }

        response.sendRedirect("/login?error");
    }
}
