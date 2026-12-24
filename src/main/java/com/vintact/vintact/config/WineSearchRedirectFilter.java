package com.vintact.vintact.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** 旧ワイン検索URLを統合後の提案画面へ移行する。詳細URL (/wines/{id}) は維持する。 */
@Component
public class WineSearchRedirectFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if ("GET".equalsIgnoreCase(request.getMethod()) && "/wines".equals(request.getRequestURI())) {
            String query = request.getParameter("q");
            response.sendRedirect(request.getContextPath() + "/recommendations"
                    + (query == null || query.isBlank() ? "" : "?keyword=" + java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8)));
            return;
        }
        chain.doFilter(request, response);
    }
}
