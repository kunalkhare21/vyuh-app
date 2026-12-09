package com.vyuh.platformadmin;

import com.vyuh.auth.service.JwtService;

import io.jsonwebtoken.Claims;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

@Component
public class PlatformAdminAuthenticationFilter extends OncePerRequestFilter {

    private final ObjectProvider<JwtService> jwtServiceProvider;
    private final ObjectProvider<PlatformAdminAccountRepository>
            accountRepositoryProvider;
    private final String primaryAdminEmail;

    public PlatformAdminAuthenticationFilter(
            ObjectProvider<JwtService> jwtServiceProvider,
            ObjectProvider<PlatformAdminAccountRepository>
                    accountRepositoryProvider,
            @Value("${app.platform-admin.email:}") String primaryAdminEmail) {
        this.jwtServiceProvider = jwtServiceProvider;
        this.accountRepositoryProvider = accountRepositoryProvider;
        this.primaryAdminEmail = primaryAdminEmail;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI()
                .substring(request.getContextPath().length());
        return !path.startsWith("/api/platform-admin/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        JwtService jwtService = jwtServiceProvider.getIfAvailable();
        if (jwtService == null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            Claims claims = jwtService.extractClaims(authorization.substring(7));
            if ("platform-admin".equals(claims.get("token_type", String.class))) {
                String email = claims.getSubject();
                if (!isActiveAdmin(email)) {
                    SecurityContextHolder.clearContext();
                    response.sendError(
                            HttpServletResponse.SC_UNAUTHORIZED,
                            "Platform admin account is not active.");
                    return;
                }

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                email,
                                null,
                                List.of(new SimpleGrantedAuthority(
                                        "ROLE_PLATFORM_ADMIN")));
                SecurityContextHolder.getContext()
                        .setAuthentication(authentication);
            }
        } catch (io.jsonwebtoken.JwtException
                 | IllegalArgumentException exception) {
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    private boolean isActiveAdmin(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }

        if (!primaryAdminEmail.isBlank()
                && email.equalsIgnoreCase(primaryAdminEmail.trim())) {
            return true;
        }

        PlatformAdminAccountRepository repository =
                accountRepositoryProvider.getIfAvailable();
        return repository != null
                && repository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                        .isPresent();
    }
}
