package com.vintact.vintact.controller;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {
    private final Environment environment;

    public LoginController(Environment environment) {
        this.environment = environment;
    }

    @GetMapping("/login")
    public String login(Model model) {
        boolean publicDemo = environment.acceptsProfiles(Profiles.of("public-demo"));
        model.addAttribute("publicDemo", publicDemo);
        return publicDemo ? "public-demo-login" : "login-new";
    }
}
