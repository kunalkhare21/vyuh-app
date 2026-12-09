package com.vyuh.platformadmin;

import com.vyuh.user.User;

import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Map;

public class PlatformModuleAccessInterceptor implements HandlerInterceptor {

    private final PlatformModuleAccessService accessService;

    public PlatformModuleAccessInterceptor(
            PlatformModuleAccessService accessService) {
        this.accessService = accessService;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        RequiresModule requirement =
                AnnotatedElementUtils.findMergedAnnotation(
                        handlerMethod.getMethod(), RequiresModule.class);
        if (requirement == null) {
            requirement = AnnotatedElementUtils.findMergedAnnotation(
                    handlerMethod.getBeanType(), RequiresModule.class);
        }
        if (requirement == null) {
            return true;
        }

        Object rawVariables = request.getAttribute(
                HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (!(rawVariables instanceof Map<?, ?> variables)
                || !(variables.get("workspaceId") instanceof String workspaceIdValue)) {
            throw new IllegalStateException(
                    "Module-protected endpoints must include a workspaceId path variable.");
        }

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !(authentication.getPrincipal() instanceof User user)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Authentication required.");
        }

        Long workspaceId;
        try {
            workspaceId = Long.valueOf(workspaceIdValue);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid workspace id.");
        }

        accessService.requireAccess(
                requirement.value(), workspaceId, user.getId());
        return true;
    }
}
