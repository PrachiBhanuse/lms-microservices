package com.lms.course.config;

import com.lms.security.ApiTokenValidator;
import com.lms.security.JwtAuthenticationFilter;
import com.lms.security.JwtUtil;
import com.lms.security.LmsPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Bean
    public JwtUtil jwtUtil(
            @Value("${lms.jwt.secret}") String secret,
            @Value("${lms.jwt.expiration-ms}") long expirationMs) {
        return new JwtUtil(secret, expirationMs);
    }

    @Bean
    @SuppressWarnings("unchecked")
    public ApiTokenValidator apiTokenValidator(
            RestTemplate restTemplate,
            @Value("${lms.user-service-url}") String userServiceUrl,
            @Value("${lms.internal.secret}") String internalSecret) {
        return rawToken -> {
            try {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                headers.set("X-INTERNAL-SECRET", internalSecret);
                HttpEntity<Map<String, String>> entity = new HttpEntity<>(Map.of("token", rawToken), headers);
                ResponseEntity<Map> resp = restTemplate.postForEntity(
                        userServiceUrl + "/api/internal/tokens/validate", entity, Map.class);
                Map<String, Object> body = resp.getBody();
                if (body == null) return Optional.empty();
                List<String> perms = (List<String>) body.getOrDefault("permissions", List.of());
                return Optional.of(new LmsPrincipal(
                        ((Number) body.get("userId")).longValue(),
                        (String) body.get("email"),
                        (String) body.get("fullName"),
                        (String) body.get("role"),
                        new HashSet<>(perms),
                        "API_TOKEN"
                ));
            } catch (Exception e) {
                return Optional.empty();
            }
        };
    }

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            JwtUtil jwtUtil,
            ApiTokenValidator apiTokenValidator) throws Exception {
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtUtil, apiTokenValidator);
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/error", "/actuator/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
