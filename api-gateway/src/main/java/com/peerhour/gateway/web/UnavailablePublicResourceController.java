package com.peerhour.gateway.web;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;


@Controller
public class UnavailablePublicResourceController {

    @GetMapping({"/skills/{skillId}", "/members/{memberId}"})
    public String unavailablePublicResource(HttpServletResponse response, Model model) {
        response.setStatus(HttpStatus.NOT_FOUND.value());
        model.addAttribute("message", "That public page does not exist or is not available yet.");
        return "errors/not-found";
    }
}
