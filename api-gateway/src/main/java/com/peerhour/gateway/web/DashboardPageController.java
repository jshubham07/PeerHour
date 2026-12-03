package com.peerhour.gateway.web;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardPageController {

    @GetMapping("/admin/dashboard")
    public String administratorDashboard(@AuthenticationPrincipal Jwt principal, Model model) {
        addMemberDetails(principal, model);
        return "admin/dashboard";
    }

    @GetMapping("/user/dashboard")
    public String memberDashboard(@AuthenticationPrincipal Jwt principal, Model model) {
        addMemberDetails(principal, model);
        return "user/dashboard";
    }

    private void addMemberDetails(Jwt principal, Model model) {
        model.addAttribute("displayName", principal.getClaimAsString("name"));
        model.addAttribute("email", principal.getClaimAsString("email"));
    }
}
