package com.calibo.attendance.render;

import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

// Compiled only inside the Render image.
// All /api paths stay in the original security chains.
@Controller
public class RenderUi {

    @Bean
    @Order(0)
    SecurityFilterChain renderPages(HttpSecurity http) throws Exception {
        return http.securityMatcher(
                    "/", "/index.html", "/assets/**", "/images/**",
                    "/login", "/forgot-password", "/reset-password",
                    "/unauthorized", "/notifications", "/profile",
                    "/change-password", "/admin", "/admin/**",
                    "/trainer", "/trainer/**", "/learner", "/learner/**")
                .sessionManagement(s -> s
                    .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                    .requestMatchers(HttpMethod.GET, "/**").permitAll()
                    .requestMatchers(HttpMethod.HEAD, "/**").permitAll()
                    .anyRequest().denyAll())
                .headers(h -> h
                    .frameOptions(f -> f.deny())
                    .contentTypeOptions(c -> {})
                    .referrerPolicy(r -> r.policy(
                        ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                    .httpStrictTransportSecurity(s -> s
                        .maxAgeInSeconds(31536000)
                        .includeSubDomains(false))
                    .permissionsPolicyHeader(p -> p.policy(
                        "camera=(), microphone=(), geolocation=(), payment=(), usb=()"))
                    .contentSecurityPolicy(c -> c
                        .policyDirectives(
                            "default-src 'self'; " +
                            "script-src 'self'; " +
                            "style-src 'self' 'unsafe-inline'; " +
                            "img-src 'self' data: blob:; " +
                            "font-src 'self' data:; " +
                            "connect-src 'self'; " +
                            "object-src 'none'; " +
                            "base-uri 'self'; " +
                            "form-action 'self'; " +
                            "frame-ancestors 'none';"
                        )
                        .reportOnly()))
                .build();
    }

    @GetMapping(value = {
            "/", "/login", "/forgot-password", "/reset-password",
            "/unauthorized", "/notifications", "/profile",
            "/change-password", "/admin", "/admin/**",
            "/trainer", "/trainer/**", "/learner", "/learner/**"
        },
        produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<Resource> shell() {
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(new ClassPathResource("static/index.html"));
    }
}