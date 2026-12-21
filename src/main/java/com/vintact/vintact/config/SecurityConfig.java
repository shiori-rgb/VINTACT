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
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Configuration
@EnableMethodSecurity
@Profile("!demo & !test")
public class SecurityConfig {
    private static final String FIXED_USERNAME = "\u6C50\u91CC";
    private static String configuredRole() { String role = System.getenv().getOrDefault("VINTACT_APP_ROLE", "OWNER").toUpperCase(); return java.util.Set.of("OWNER", "MANAGER", "STAFF").contains(role) ? role : "OWNER"; }
    @Bean
    UserDetailsService userDetailsService() {
        return username -> {
            if (FIXED_USERNAME.equals(username)) {
                return User.withUsername(FIXED_USERNAME).password("{noop}0000").roles(configuredRole()).build();
            }
            if ("汐里".equals(username)) {
                return User.withUsername("汐里")
                        .password("{noop}0000")
                        .roles(configuredRole())
                        .build();
            }
            throw new org.springframework.security.core.userdetails.UsernameNotFoundException(username);
        };
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, LoginAttemptService loginAttemptService) throws Exception {
        return http
                .addFilterBefore(new LoginAttemptFilter(loginAttemptService), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new NormalizeLoginPasswordFilter(), UsernamePasswordAuthenticationFilter.class)
                .authenticationProvider(new FixedLoginAuthenticationProvider())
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

    private static final class FixedLoginAuthenticationProvider implements AuthenticationProvider {
        @Override
        public Authentication authenticate(Authentication authentication) throws AuthenticationException {
            String username = authentication.getName();
            String password = NormalizeLoginPasswordFilter.normalizeDigits(String.valueOf(authentication.getCredentials()));
            if (FIXED_USERNAME.equals(username) && "0000".equals(password)) {
                return new UsernamePasswordAuthenticationToken(
                        username,
                        null,
                        java.util.List.of(new SimpleGrantedAuthority("ROLE_" + configuredRole())));
            }
            if ("汐里".equals(username) && "0000".equals(password)) {
                return new UsernamePasswordAuthenticationToken(
                        username,
                        null,
                        java.util.List.of(new SimpleGrantedAuthority("ROLE_" + configuredRole())));
            }
            throw new BadCredentialsException("ユーザー名またはパスワードが正しくありません。");
        }

        @Override
        public boolean supports(Class<?> authentication) {
            return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
        }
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
            StringBuilder normalized = new StringBuilder(value.length());
            for (char character : value.toCharArray()) {
                if (character >= '\uFF10' && character <= '\uFF19') {
                    normalized.append((char) (character - '\uFF10' + '0'));
                } else {
                    normalized.append(character);
                }
            }
            return normalized.toString();
        }
    }
}
@Configuration @Profile("demo | test") class OpenDemoSecurityConfig { @Bean SecurityFilterChain demoChain(HttpSecurity http) throws Exception { return http.csrf(c->c.ignoringRequestMatchers("/h2-console/**")).authorizeHttpRequests(a->a.anyRequest().permitAll()).headers(h->h.frameOptions(f->f.sameOrigin())).build(); } }
