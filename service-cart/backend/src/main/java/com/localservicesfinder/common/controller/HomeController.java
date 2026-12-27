package com.localservicesfinder.common.controller;

import com.localservicesfinder.search.ProviderSearchService;
import org.springframework.ui.Model;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final ProviderSearchService providerSearchService;

    public HomeController(ProviderSearchService providerSearchService) {
        this.providerSearchService = providerSearchService;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("categories", providerSearchService.listCategories());
        model.addAttribute("localities", providerSearchService.listLocalities());
        model.addAttribute("skills", providerSearchService.listSkills());
        return "home";
    }
}
