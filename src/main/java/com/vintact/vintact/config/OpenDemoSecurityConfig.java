package com.vintact.vintact.config;

import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@Profile("demo")
class OpenDemoSecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain demoChain(HttpSecurity http) throws Exception {
        return http
                .csrf(c -> c.ignoringRequestMatchers("/h2-console/**"))
            // The public demo is intentionally view-only. It must not become a
            // public endpoint for changing or deleting demo records.
            .authorizeHttpRequests(a -> a
                .requestMatchers(HttpMethod.GET, "/**").permitAll()
                .requestMatchers(HttpMethod.HEAD, "/**").permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .anyRequest().denyAll())
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .build();
    }
}
