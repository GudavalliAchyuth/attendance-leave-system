
package com.calibo.attendance.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;

import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;

import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

import io.swagger.v3.oas.models.servers.Server;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {

    private static final String SECURITY_SCHEME =
            "bearerAuth";

    @Bean
    public OpenAPI attendanceOpenApi() {

        return new OpenAPI()

                .info(new Info()

                        .title(
                                "Calibo AI Academy - Attendance "
                                + "and Leave Tracking API")

                        .version("1.0.0")

                        .description("""
                                REST API documentation for the
                                Calibo AI Academy Attendance
                                and Leave Tracking System.

                                Supported modules:

                                - Authentication and account security
                                - User management
                                - Learner and trainer management
                                - Batch management and assignments
                                - Attendance tracking and corrections
                                - Leave applications and approvals
                                - Holiday management
                                - Role-based dashboards
                                - Notifications
                                - Reports and exports
                                - System settings

                                Protected endpoints require a
                                valid JWT access token.

                                Login, refresh, logout, forgot
                                password and reset password
                                require CSRF protection.
                                """)

                        .contact(new Contact()
                                .name("Development Team")))

                .servers(List.of(
                        new Server()
                                .url("/")
                                .description("Current API server")
                ))

                .components(new Components()

                        .addSecuritySchemes(
                                SECURITY_SCHEME,

                                new SecurityScheme()

                                        .name(SECURITY_SCHEME)

                                        .type(
                                                SecurityScheme.Type.HTTP)

                                        .scheme("bearer")

                                        .bearerFormat("JWT")

                                        .description(
                                                "Enter the JWT access token")
                        ))

                .addSecurityItem(
                        new SecurityRequirement()
                                .addList(SECURITY_SCHEME));
    }
}
