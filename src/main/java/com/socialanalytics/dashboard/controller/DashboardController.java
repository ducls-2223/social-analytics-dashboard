package com.socialanalytics.dashboard.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.socialanalytics.dashboard.service.MetricService;

@Controller
public class DashboardController {

    private final MetricService metricService;

    public DashboardController(MetricService metricService) {
        this.metricService = metricService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal OAuth2User principal, Model model) {
        model.addAttribute("displayName", displayNameOf(principal));
        model.addAttribute("lastUpdatedAt", metricService.findLastUpdatedAt().orElse(null));
        return "dashboard";
    }

    private String displayNameOf(OAuth2User principal) {
        if (principal == null) {
            return "Unknown";
        }
        Object name = principal.getAttribute("name");
        return name == null ? principal.getName() : String.valueOf(name);
    }
}
