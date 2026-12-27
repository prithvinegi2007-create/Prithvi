package com.localservicesfinder.auth.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.net.URI;

@Component
public class SafeRedirectValidator {

    public String sanitizeInternalPath(String candidate) {
        if (candidate == null) {
            return null;
        }
        String trimmed = candidate.trim();
        if (trimmed.isEmpty()
            || !trimmed.startsWith("/")
            || trimmed.startsWith("//")
            || trimmed.startsWith("/\\")
            || trimmed.contains("\r")
            || trimmed.contains("\n")
            || trimmed.contains("\\")) {
            return null;
        }
        try {
            URI uri = URI.create(trimmed);
            if (uri.getScheme() != null || uri.getHost() != null || uri.getAuthority() != null) {
                return null;
            }
            return trimmed;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public String extractSafeSavedPath(String savedUrl, HttpServletRequest request) {
        if (savedUrl == null || savedUrl.isBlank()) {
            return null;
        }
        String direct = sanitizeInternalPath(savedUrl);
        if (direct != null) {
            return direct;
        }
        try {
            URI uri = URI.create(savedUrl);
            if (!request.getScheme().equalsIgnoreCase(uri.getScheme())
                || !request.getServerName().equalsIgnoreCase(uri.getHost())) {
                return null;
            }
            int uriPort = uri.getPort();
            int reqPort = request.getServerPort();
            if (uriPort != -1 && uriPort != reqPort) {
                return null;
            }
            String path = uri.getRawPath();
            String query = uri.getRawQuery();
            String combined = (path == null || path.isEmpty() ? "/" : path)
                + (query != null && !query.isEmpty() ? "?" + query : "");
            return sanitizeInternalPath(combined);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
