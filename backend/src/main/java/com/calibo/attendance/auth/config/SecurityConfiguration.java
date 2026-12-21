package com.calibo.attendance.auth.config;

import com.calibo.attendance.auth.security.CustomAccessDeniedHandler;
import com.calibo.attendance.auth.security.CustomAuthenticationEntryPoint;
import com.calibo.attendance.auth.security.CustomJwtAuthenticationConverter;

import org.springframework.beans.factory.annotation.Qualifier;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;

import org.springframework.security.config.Customizer;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;

import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;

import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.oauth2.jwt.JwtDecoder;

import org.springframework.security.web.SecurityFilterChain;

import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;

import org.springframework.web.cors.CorsConfigurationSource;

@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfiguration {

    @Bean
    @Order(1)
    public SecurityFilterChain authenticationSecurityFilterChain(
            HttpSecurity http,

            @Qualifier("corsConfigurationSource")
            CorsConfigurationSource corsConfigurationSource,

            CsrfTokenRepository csrfTokenRepository,
            CsrfTokenRequestHandler csrfTokenRequestHandler,

            CustomAuthenticationEntryPoint authenticationEntryPoint,
            CustomAccessDeniedHandler accessDeniedHandler)
                throws Exception {

        http

                .securityMatcher(
                        "/api/auth/csrf",
                        "/api/auth/login", "/api/auth/email/request", "/api/auth/email/login",
                        "/api/auth/email/first/request", "/api/auth/email/first/verify",
                        "/api/auth/refresh",
                        "/api/auth/logout",
                        "/api/auth/forgot-password",
                        "/api/auth/reset-password"
                )

                .cors(cors -> cors
                        .configurationSource(
                                corsConfigurationSource
                        )
                )

                .csrf(csrf -> csrf

                        .csrfTokenRepository(
                                csrfTokenRepository
                        )

                        .csrfTokenRequestHandler(
                                csrfTokenRequestHandler
                        )
                )

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .requestCache(
                        AbstractHttpConfigurer::disable
                )

                .formLogin(
                        AbstractHttpConfigurer::disable
                )

                .httpBasic(
                        AbstractHttpConfigurer::disable
                )

                .logout(
                        AbstractHttpConfigurer::disable
                )

                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                authenticationEntryPoint
                        )

                        .accessDeniedHandler(
                                accessDeniedHandler
                        )
                )

                .authorizeHttpRequests(authorize -> authorize

                        .requestMatchers(
                                HttpMethod.OPTIONS,
                                "/api/auth/**"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/auth/csrf"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/login", "/api/auth/email/request", "/api/auth/email/login",
                        "/api/auth/email/first/request", "/api/auth/email/first/verify",
                                "/api/auth/refresh",
                                "/api/auth/logout",
                                "/api/auth/forgot-password",
                                "/api/auth/reset-password"
                        ).permitAll()

                        .anyRequest().denyAll()
                )

                .headers(headers -> headers

                        .frameOptions(
                                frame -> frame.deny()
                        )

                        .contentTypeOptions(
                                Customizer.withDefaults()
                        )

                        .cacheControl(
                                Customizer.withDefaults()
                        )
                );

        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain applicationSecurityFilterChain(
            HttpSecurity http,

            @Qualifier("corsConfigurationSource")
            CorsConfigurationSource corsConfigurationSource,

            JwtDecoder jwtDecoder,

            CustomJwtAuthenticationConverter jwtConverter,

            CustomAuthenticationEntryPoint authenticationEntryPoint,

            CustomAccessDeniedHandler accessDeniedHandler,

            Environment environment)
                throws Exception {

        http

                .cors(cors -> cors
                        .configurationSource(
                                corsConfigurationSource
                        )
                )

                .csrf(
                        AbstractHttpConfigurer::disable
                )

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .requestCache(
                        AbstractHttpConfigurer::disable
                )

                .formLogin(
                        AbstractHttpConfigurer::disable
                )

                .httpBasic(
                        AbstractHttpConfigurer::disable
                )

                .logout(
                        AbstractHttpConfigurer::disable
                )

                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                authenticationEntryPoint
                        )

                        .accessDeniedHandler(
                                accessDeniedHandler
                        )
                )

                .authorizeHttpRequests(authorize -> {

        if (environment.acceptsProfiles(
                Profiles.of("dev"))) {

            authorize.requestMatchers(
                HttpMethod.GET,
                "/swagger-ui.html",
                "/swagger-ui/**",
                "/v3/api-docs",
                "/v3/api-docs/**",
                "/v3/api-docs.yaml"
            ).permitAll();
        }

    authorize

            .requestMatchers(
                    HttpMethod.OPTIONS,
                    "/api/**"
            ).permitAll()

            .requestMatchers(
                    HttpMethod.GET,
                    "/actuator/health",
                    "/actuator/health/liveness",
                    "/actuator/health/readiness"
            ).permitAll()

            .requestMatchers(
                    "/api/**"
            ).authenticated()

            .anyRequest().denyAll();
})

                .oauth2ResourceServer(oauth2 -> oauth2

                        .authenticationEntryPoint(
                                authenticationEntryPoint
                        )

                        .accessDeniedHandler(
                                accessDeniedHandler
                        )

                        .jwt(jwt -> jwt

                                .decoder(
                                        jwtDecoder
                                )

                                .jwtAuthenticationConverter(
                                        jwtConverter
                                )
                        )
                )

                .headers(headers -> headers

                        .frameOptions(
                                frame -> frame.deny()
                        )

                        .contentTypeOptions(
                                Customizer.withDefaults()
                        )

                        .cacheControl(
                                Customizer.withDefaults()
                        )
                );

        return http.build();
    }
}
