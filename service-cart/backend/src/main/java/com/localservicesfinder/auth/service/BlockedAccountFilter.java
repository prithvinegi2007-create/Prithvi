package com.localservicesfinder.auth.service;

import com.localservicesfinder.auth.repository.UserRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component
public class BlockedAccountFilter extends OncePerRequestFilter {
    private final UserRepository users;
    public BlockedAccountFilter(UserRepository users) { this.users=users; }
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
        Authentication auth=SecurityContextHolder.getContext().getAuthentication();
        if(auth!=null && auth.isAuthenticated() && auth.getPrincipal() instanceof CustomUserPrincipal principal && users.findBlockedById(principal.getId()).orElse(false)) {
            SecurityContextHolder.clearContext();
            var session=request.getSession(false); if(session!=null) session.invalidate();
        }
        chain.doFilter(request,response);
    }
}
