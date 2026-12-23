package com.vintact.vintact.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@Profile("demo | test")
class OpenDemoSecurityConfig {
    @Bean
    SecurityFilterChain demoChain(HttpSecurity http) throws Exception {
        return http
                .csrf(c -> c.ignoringRequestMatchers("/h2-console/**"))
                .authorizeHttpRequests(a -> a.anyRequest().permitAll())
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .build();
    }
}
