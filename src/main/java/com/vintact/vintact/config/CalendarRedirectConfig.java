package com.vintact.vintact.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CalendarRedirectConfig implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
                String uri = request.getRequestURI();
                if ("/service-records/calendar".equals(uri)) {
                    String query = request.getQueryString();
                    response.sendRedirect("/service-records/calendar-new" + (query == null ? "" : "?" + query));
                    return false;
                }
                if ("/service-records/new".equals(uri)) {
                    String query = request.getQueryString();
                    response.sendRedirect("/service-records/record" + (query == null ? "" : "?" + query));
                    return false;
                }
                if (uri.matches("/service-records/[0-9]+")) {
                    String id = uri.substring(uri.lastIndexOf('/') + 1);
                    String query = request.getQueryString();
                    response.sendRedirect("/service-records/" + id + "/record-view" + (query == null ? "" : "?" + query));
                    return false;
                }
                return true;
            }
        });
    }
}
