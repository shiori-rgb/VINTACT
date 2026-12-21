package com.vintact.vintact.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Configuration
@Profile("!demo & !test")
public class SecurityConfig {
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .addFilterBefore(new NormalizeLoginPasswordFilter(), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/css/**", "/login")
                        .permitAll()
                        .anyRequest()
                        .authenticated())
                .formLogin(f -> f
                        .loginPage("/login")
                        .defaultSuccessUrl("/", true)
                        .permitAll())
                .logout(l -> l.logoutSuccessUrl("/login?logout"))
                .build();
    }

    private static final class NormalizeLoginPasswordFilter extends OncePerRequestFilter {
        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                        FilterChain filterChain) throws ServletException, IOException {
            if ("POST".equalsIgnoreCase(request.getMethod()) && "/login".equals(request.getServletPath())) {
                request = new HttpServletRequestWrapper(request) {
                    @Override
                    public String getParameter(String name) {
                        String value = super.getParameter(name);
                        return "password".equals(name) ? normalizeDigits(value) : value;
                    }

                    @Override
                    public String[] getParameterValues(String name) {
                        String[] values = super.getParameterValues(name);
                        if (!"password".equals(name) || values == null) return values;
                        String[] normalized = values.clone();
                        for (int i = 0; i < normalized.length; i++) normalized[i] = normalizeDigits(normalized[i]);
                        return normalized;
                    }
                };
            }
            filterChain.doFilter(request, response);
        }

        private static String normalizeDigits(String value) {
            if (value == null) return null;
            return value.replaceAll("[０-９]", digit -> String.valueOf((char) (digit.group().charAt(0) - '０' + '0')));
        }
    }
}
@Configuration @Profile("demo | test") class OpenDemoSecurityConfig { @Bean SecurityFilterChain demoChain(HttpSecurity http) throws Exception { return http.csrf(c->c.ignoringRequestMatchers("/h2-console/**")).authorizeHttpRequests(a->a.anyRequest().permitAll()).headers(h->h.frameOptions(f->f.sameOrigin())).build(); } }
