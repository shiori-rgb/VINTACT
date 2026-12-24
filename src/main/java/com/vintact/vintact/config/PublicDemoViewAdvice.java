package com.vintact.vintact.config;

import org.springframework.context.annotation.Profile;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
@Profile("public-demo")
class PublicDemoViewAdvice {
    @ModelAttribute
    void addPublicDemoFlag(Model model) {
        model.addAttribute("publicDemo", true);
    }
}
