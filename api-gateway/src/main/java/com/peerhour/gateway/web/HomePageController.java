package com.peerhour.gateway.web;

import org.springframework.stereotype.Controller;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.beans.factory.annotation.Value;

@Controller
public class HomePageController {

    private final boolean googleOAuthEnabled;

    public HomePageController(
            @Value("${peerhour.oauth.google.enabled:false}") boolean googleOAuthEnabled,
            @Value("${peerhour.oauth.google.client-id:}") String googleClientId,
            @Value("${peerhour.oauth.google.client-secret-configured:false}") String googleClientSecretConfigured) {
        this.googleOAuthEnabled = googleOAuthEnabled && !googleClientId.isBlank()
                && Boolean.parseBoolean(googleClientSecretConfigured);
    }

    @GetMapping("/")
    public String home(@AuthenticationPrincipal Jwt principal, Model model) {
        addNavigationState(principal, model);
        return "public/home";
    }

    @GetMapping("/how-it-works")
    public String howItWorks(@AuthenticationPrincipal Jwt principal, Model model) {
        addNavigationState(principal, model);
        return "public/how-it-works";
    }

    @GetMapping("/skills")
    public String skills(@AuthenticationPrincipal Jwt principal, Model model) {
        addNavigationState(principal, model);
        return "public/skills";
    }

    @GetMapping("/about")
    public String about(@AuthenticationPrincipal Jwt principal, Model model) {
        addNavigationState(principal, model);
        return "public/about";
    }

    @GetMapping("/contact")
    public String contact(@AuthenticationPrincipal Jwt principal, Model model) {
        addNavigationState(principal, model);
        return "public/contact";
    }

    @GetMapping("/register")
    public String register(@AuthenticationPrincipal Jwt principal, Model model) {
        addNavigationState(principal, model);
        model.addAttribute("googleOAuthEnabled", googleOAuthEnabled);
        return "public/register";
    }

    private void addNavigationState(Jwt principal, Model model) {
        boolean authenticated = principal != null;
        boolean administrator = authenticated
                && principal.getClaimAsStringList("roles") != null
                && principal.getClaimAsStringList("roles").contains("ADMIN");
        model.addAttribute("authenticated", authenticated);
        model.addAttribute("googleOAuthEnabled", googleOAuthEnabled);
        model.addAttribute("dashboardPath", administrator ? "/admin/dashboard" : "/user/dashboard");
        if (authenticated) {
            model.addAttribute("displayName", principal.getClaimAsString("name"));
        }
    }
}
