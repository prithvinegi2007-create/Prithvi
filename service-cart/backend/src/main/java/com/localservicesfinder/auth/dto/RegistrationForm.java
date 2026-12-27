package com.localservicesfinder.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegistrationForm {

    @NotBlank(message = "{validation.role.required}")
    @Pattern(regexp = "CUSTOMER|PROVIDER", message = "{auth.register.roleInvalid}")
    private String role = "CUSTOMER";

    @NotBlank(message = "{validation.name.required}")
    @Size(min = 2, max = 120, message = "{validation.name.required}")
    private String name;

    @NotBlank(message = "{validation.email.required}")
    @Email(message = "{validation.email.invalid}")
    @Size(max = 255, message = "{validation.email.invalid}")
    private String email;

    @NotBlank(message = "{validation.password.min}")
    @Size(min = 8, max = 100, message = "{validation.password.min}")
    private String password;

    @NotNull(message = "{validation.locality.required}")
    private Long localityId;

    @NotBlank(message = "{validation.language.invalid}")
    @Pattern(regexp = "en|hi", message = "{validation.language.invalid}")
    private String language = "en";

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Long getLocalityId() {
        return localityId;
    }

    public void setLocalityId(Long localityId) {
        this.localityId = localityId;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }
}
