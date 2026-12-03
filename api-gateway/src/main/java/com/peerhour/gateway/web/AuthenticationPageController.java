package com.peerhour.gateway.web;

import org.springframework.stereotype.Controller;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthenticationPageController {

    private final boolean googleOAuthEnabled;

    public AuthenticationPageController(
            @Value("${peerhour.oauth.google.enabled:false}") boolean googleOAuthEnabled) {
        this.googleOAuthEnabled = googleOAuthEnabled;
    }

    @GetMapping("/login")
    public String login(
            @RequestParam(name = "expired", defaultValue = "false") boolean sessionExpired,
            @RequestParam(name = "signedOut", defaultValue = "false") boolean signedOut,
            @RequestParam(name = "googleError", defaultValue = "false") boolean googleError,
            Model model) {
        model.addAttribute("sessionExpired", sessionExpired);
        model.addAttribute("signedOut", signedOut);
        model.addAttribute("googleError", googleError);
        model.addAttribute("googleOAuthEnabled", googleOAuthEnabled);
        return "public/login";
    }
}
