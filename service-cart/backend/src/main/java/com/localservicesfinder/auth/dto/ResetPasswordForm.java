package com.localservicesfinder.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ResetPasswordForm {

    @NotBlank(message = "{auth.reset.invalidToken}")
    private String token;

    @NotBlank(message = "{validation.password.min}")
    @Size(min = 8, max = 100, message = "{validation.password.min}")
    private String password;

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
