package com.vintact.vintact.config;

import java.util.UUID;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@Profile("public-demo")
@EnableMethodSecurity
class PublicDemoSecurityConfig {
    @Bean
    PasswordEncoder publicDemoPasswordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService publicDemoUsers(PasswordEncoder encoder) {
        String generatedPassword = UUID.randomUUID().toString();
        return new InMemoryUserDetailsManager(User.withUsername("guest")
                .password(encoder.encode(generatedPassword))
                .roles("DEMO", "MANAGER", "STAFF")
                .build());
    }

    @Bean
    SecurityFilterChain publicDemoChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/login", "/health", "/demo/guest").permitAll()
                        .requestMatchers("/h2-console/**", "/users/**").denyAll()
                        .requestMatchers(HttpMethod.POST,
                                "/service-records/*/close",
                                "/service-records/*/reopen",
                                "/service-records/*/delete",
                                "/wines/*/talks",
                                "/users/**")
                        .denyAll()
                        .anyRequest().authenticated())
                .formLogin(login -> login
                        .loginPage("/login")
                        .defaultSuccessUrl("/", true)
                        .permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
                .build();
    }
}
