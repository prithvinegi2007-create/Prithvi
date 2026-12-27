package com.localservicesfinder.common.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class GlobalErrorController {
    @GetMapping("/errors/403") public String forbidden(HttpServletResponse response) { response.setStatus(403); return "errors/403"; }
    @GetMapping("/errors/404") public String notFound(HttpServletResponse response) { response.setStatus(404); return "errors/404"; }
    @GetMapping("/errors/500") public String serverError(HttpServletResponse response) { response.setStatus(500); return "errors/500"; }
}
