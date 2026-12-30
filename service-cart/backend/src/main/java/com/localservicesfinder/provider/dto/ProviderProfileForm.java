package com.localservicesfinder.provider.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import com.localservicesfinder.provider.entity.PriceUnit;

public class ProviderProfileForm {

    @NotNull(message = "{validation.provider.category.required}")
    private Long categoryId;

    @NotNull(message = "{validation.provider.locality.required}")
    private Long localityId;

    @NotNull(message = "{validation.provider.experience.range}")
    @Min(value = 0, message = "{validation.provider.experience.range}")
    @Max(value = 60, message = "{validation.provider.experience.range}")
    private Integer experienceYears = 0;

    @NotBlank(message = "{validation.provider.description.required}")
    @Size(max = 1000, message = "{validation.provider.description.max}")
    private String description;

    @Min(value = 0, message = "{validation.provider.priceFrom.range}")
    @Max(value = 1000000, message = "{validation.provider.priceFrom.range}")
    private Integer priceFrom;

    @NotNull(message = "{validation.provider.priceUnit.required}")
    private PriceUnit priceUnit = PriceUnit.ON_REQUEST;

    @Size(max = 500, message = "{validation.provider.skills.maxInput}")
    private String skillsText;

    @Size(max = 30, message = "{validation.provider.phone.max}")
    private String phone;

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Long getLocalityId() {
        return localityId;
    }

    public void setLocalityId(Long localityId) {
        this.localityId = localityId;
    }

    public Integer getExperienceYears() {
        return experienceYears;
    }

    public void setExperienceYears(Integer experienceYears) {
        this.experienceYears = experienceYears;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getPriceFrom() {
        return priceFrom;
    }

    public void setPriceFrom(Integer priceFrom) {
        this.priceFrom = priceFrom;
    }

    public PriceUnit getPriceUnit() {
        return priceUnit;
    }

    public void setPriceUnit(PriceUnit priceUnit) {
        this.priceUnit = priceUnit;
    }

    public String getSkillsText() {
        return skillsText;
    }

    public void setSkillsText(String skillsText) {
        this.skillsText = skillsText;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
