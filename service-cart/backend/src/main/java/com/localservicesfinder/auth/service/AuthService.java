package com.localservicesfinder.auth.service;

import com.localservicesfinder.auth.dto.RegistrationForm;
import com.localservicesfinder.auth.entity.User;
import com.localservicesfinder.auth.entity.UserRole;
import com.localservicesfinder.auth.repository.UserRepository;
import com.localservicesfinder.common.entity.Locality;
import com.localservicesfinder.common.repository.LocalityRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final LocalityRepository localityRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
        UserRepository userRepository,
        LocalityRepository localityRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.localityRepository = localityRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<Locality> listLocalities() {
        return localityRepository.findAllByActiveTrueOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public User getRequiredUser(Long userId) {
        return userRepository.findWithLocalityById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    @Transactional
    public RegistrationResult register(RegistrationForm form) {
        UserRole role;
        try {
            role = UserRole.valueOf(form.getRole().trim());
        } catch (RuntimeException ex) {
            return RegistrationResult.error("role", "auth.register.roleInvalid");
        }
        if (role != UserRole.CUSTOMER && role != UserRole.PROVIDER) {
            return RegistrationResult.error("role", "auth.register.roleInvalid");
        }

        String normalizedEmail = form.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            return RegistrationResult.error("email", "auth.register.emailExists");
        }

        Locality locality = localityRepository.findById(form.getLocalityId()).orElse(null);
        if (locality == null) {
            return RegistrationResult.error("localityId", "auth.register.localityInvalid");
        }

        User user = new User();
        user.setName(form.getName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        user.setRole(role);
        user.setLocality(locality);
        user.setLanguage("hi".equals(form.getLanguage()) ? "hi" : "en");
        user.setBlocked(false);

        userRepository.save(user);
        return RegistrationResult.success();
    }

    @Transactional
    public void updateLanguage(Long userId, String language) {
        User user = getRequiredUser(userId);
        user.setLanguage("hi".equals(language) ? "hi" : "en");
        userRepository.save(user);
    }

    public record RegistrationResult(boolean ok, String errorField, String errorCode) {
        public static RegistrationResult success() {
            return new RegistrationResult(true, null, null);
        }

        public static RegistrationResult error(String field, String code) {
            return new RegistrationResult(false, field, code);
        }
    }
}
