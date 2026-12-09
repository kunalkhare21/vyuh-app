package com.vyuh.platformadmin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

public class PlatformMaintenanceInterceptor implements HandlerInterceptor {

    private final PlatformSettingsService settingsService;

    public PlatformMaintenanceInterceptor(
            PlatformSettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) throws IOException {
        String path = request.getRequestURI()
                .substring(request.getContextPath().length());
        if (!path.startsWith("/api/")
                || path.startsWith("/api/platform-admin/")
                || path.equals("/api/auth/login")
                || path.equals("/api/health")
                || !settingsService.isMaintenanceMode()) {
            return true;
        }

        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
                "{\"message\":\"Vyuh is temporarily in maintenance mode.\"}");
        return false;
    }
}
