package com.vyuh.common.config;

import com.vyuh.platformadmin.PlatformModuleAccessService;
import com.vyuh.platformadmin.PlatformMaintenanceInterceptor;
import com.vyuh.platformadmin.PlatformModuleAccessInterceptor;
import com.vyuh.platformadmin.PlatformSettingsService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final ObjectProvider<PlatformSettingsService> settingsService;
    private final ObjectProvider<PlatformModuleAccessService> moduleAccessService;

    public WebConfig(
            ObjectProvider<PlatformSettingsService> settingsService,
            ObjectProvider<PlatformModuleAccessService> moduleAccessService) {
        this.settingsService = settingsService;
        this.moduleAccessService = moduleAccessService;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns(
                        "http://localhost",
                        "http://localhost:*",
                        "http://127.0.0.1",
                        "http://127.0.0.1:*",
                        "https://localhost",
                        "https://localhost:*",
                        "https://*.devtunnels.ms",
                        "http://*.devtunnels.ms",
                        "capacitor://localhost",
                        "ionic://localhost"
                )
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        PlatformSettingsService settings = settingsService.getIfAvailable();
        if (settings != null) {
            registry.addInterceptor(new PlatformMaintenanceInterceptor(settings));
        }

        PlatformModuleAccessService access = moduleAccessService.getIfAvailable();
        if (access != null) {
            registry.addInterceptor(new PlatformModuleAccessInterceptor(access));
        }
    }
}
