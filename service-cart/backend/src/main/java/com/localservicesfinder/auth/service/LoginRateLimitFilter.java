package com.localservicesfinder.auth.service;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class LoginRateLimitFilter extends OncePerRequestFilter {

    private final LoginRateLimiter loginRateLimiter;

    public LoginRateLimitFilter(LoginRateLimiter loginRateLimiter) {
        this.loginRateLimiter = loginRateLimiter;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        if ("POST".equalsIgnoreCase(request.getMethod())
            && ("/login".equals(request.getServletPath()) || "/login".equals(request.getRequestURI()))) {
            String email = request.getParameter("username");
            String ip = request.getRemoteAddr();
            if (loginRateLimiter.isLocked(email, ip)) {
                response.sendRedirect("/login?locked");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
