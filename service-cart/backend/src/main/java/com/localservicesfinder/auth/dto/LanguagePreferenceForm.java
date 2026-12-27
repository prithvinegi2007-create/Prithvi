package com.localservicesfinder.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class LanguagePreferenceForm {

    @NotBlank(message = "{validation.language.invalid}")
    @Pattern(regexp = "en|hi", message = "{validation.language.invalid}")
    private String language = "en";

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }
}
