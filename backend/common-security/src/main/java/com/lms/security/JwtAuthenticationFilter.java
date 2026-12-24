package com.lms.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Authenticates incoming requests using either:
 * 1) Authorization: Bearer <JWT> (issued by auth-service Login Portal)
 * 2) X-API-TOKEN: <rawToken> (managed exclusively via Admin Portal)
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final ApiTokenValidator apiTokenValidator;

    public JwtAuthenticationFilter(JwtUtil jwtUtil, ApiTokenValidator apiTokenValidator) {
        this.jwtUtil = jwtUtil;
        this.apiTokenValidator = apiTokenValidator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        String apiTokenHeader = request.getHeader("X-API-TOKEN");

        try {
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7).trim();
                LmsPrincipal principal = jwtUtil.toPrincipal(token);
                setAuthentication(principal);
            } else if (apiTokenHeader != null && !apiTokenHeader.isBlank() && apiTokenValidator != null) {
                Optional<LmsPrincipal> principalOpt = apiTokenValidator.validate(apiTokenHeader.trim());
                principalOpt.ifPresent(this::setAuthentication);
            }
        } catch (Exception ex) {
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    private void setAuthentication(LmsPrincipal principal) {
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        if (principal.getRole() != null) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + principal.getRole()));
        }
        if (principal.getPermissions() != null) {
            for (String perm : principal.getPermissions()) {
                authorities.add(new SimpleGrantedAuthority(perm));
            }
        }
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(principal, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
