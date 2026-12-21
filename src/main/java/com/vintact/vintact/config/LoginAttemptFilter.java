package com.vintact.vintact.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class LoginAttemptFilter extends OncePerRequestFilter {
    private final LoginAttemptService attempts;
    public LoginAttemptFilter(LoginAttemptService attempts) { this.attempts = attempts; }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        if (!"POST".equalsIgnoreCase(request.getMethod()) || !"/login".equals(request.getServletPath())) { chain.doFilter(request, response); return; }
        String username = request.getParameter("username");
        if (username == null) username = "";
        if (attempts.isBlocked(username)) { response.sendRedirect("/login?locked"); return; }
        chain.doFilter(request, response);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated() && !(authentication.getPrincipal() instanceof String && "anonymousUser".equals(authentication.getPrincipal()))) attempts.clear(username);
        else attempts.recordFailure(username);
    }
}
