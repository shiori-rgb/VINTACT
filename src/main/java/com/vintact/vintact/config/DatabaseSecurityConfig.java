package com.vintact.vintact.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Set;

@Configuration
@EnableMethodSecurity
@Profile("!demo & !test")
public class DatabaseSecurityConfig {
    private static final Set<String> ROLES = Set.of("OWNER", "MANAGER", "STAFF");

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(JdbcTemplate jdbc) {
        return username -> {
            var users = jdbc.query(
                "SELECT username,password_hash,role,enabled FROM app_users WHERE username=? AND enabled=TRUE",
                (rs, rowNum) -> User.withUsername(rs.getString("username"))
                        .password(rs.getString("password_hash"))
                        .roles(rs.getString("role"))
                        .build(),
                username);
            if (users.isEmpty()) throw new UsernameNotFoundException(username);
            return users.get(0);
        };
    }

    @Bean
    AuthenticationProvider authenticationProvider(UserDetailsService users, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return provider;
    }

    @Bean
    SecurityFilterChain databaseChain(HttpSecurity http, LoginAttemptService loginAttemptService,
                                      AuthenticationProvider authenticationProvider) throws Exception {
        return http
                .addFilterBefore(new LoginAttemptFilter(loginAttemptService), UsernamePasswordAuthenticationFilter.class)
                .authenticationProvider(authenticationProvider)
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/css/**", "/login", "/health")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/service-records/*/close", "/service-records/*/reopen", "/service-records/*/delete", "/service-records/days")
                        .hasAnyRole("OWNER", "MANAGER")
                        .requestMatchers(HttpMethod.POST, "/customers/**", "/wines/**")
                        .hasAnyRole("OWNER", "MANAGER")
                        .requestMatchers(HttpMethod.POST, "/service-records", "/service-records/record", "/service-records/*/orders", "/service-records/*/proposals")
                        .hasAnyRole("OWNER", "MANAGER", "STAFF")
                        .anyRequest()
                        .authenticated())
                .formLogin(f -> f
                        .loginPage("/login")
                        .defaultSuccessUrl("/", true)
                        .permitAll())
                .logout(l -> l.logoutSuccessUrl("/login?logout"))
                .build();
    }

    @Bean
    ApplicationRunner bootstrapUser(
            JdbcTemplate jdbc,
            PasswordEncoder encoder,
            @Value("${vintact.app.user:}") String username,
            @Value("${vintact.app.password:}") String password,
            @Value("${vintact.app.role:OWNER}") String role) {
        return args -> {
            if (username.isBlank() || password.isBlank()) {
                throw new IllegalStateException("VINTACT_APP_USER and VINTACT_APP_PASSWORD must be configured");
            }
            String normalizedRole = role.toUpperCase();
            if (!ROLES.contains(normalizedRole)) {
                throw new IllegalStateException("VINTACT_APP_ROLE must be OWNER, MANAGER, or STAFF");
            }
            String hash = encoder.encode(password);
            Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM app_users WHERE username=?", Integer.class, username);
            if (count != null && count > 0) {
                jdbc.update("UPDATE app_users SET password_hash=?, role=?, enabled=TRUE, updated_at=CURRENT_TIMESTAMP WHERE username=?",
                        hash, normalizedRole, username);
            } else {
                jdbc.update("INSERT INTO app_users(username,password_hash,role,enabled) VALUES(?,?,?,TRUE)",
                        username, hash, normalizedRole);
            }
        };
    }
}
