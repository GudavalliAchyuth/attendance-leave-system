
package com.calibo.attendance.auth.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrapProperties {

    private final boolean enabled;
    private final String username;
    private final String email;
    private final String fullName;
    private final String password;

    public AdminBootstrapProperties(

            @Value("${ADMIN_BOOTSTRAP_ENABLED:false}")
            boolean enabled,

            @Value("${ADMIN_BOOTSTRAP_USERNAME:admin}")
            String username,

            @Value("${ADMIN_BOOTSTRAP_EMAIL:}")
            String email,

            @Value("${ADMIN_BOOTSTRAP_FULL_NAME:System Administrator}")
            String fullName,

            @Value("${ADMIN_BOOTSTRAP_PASSWORD:}")
            String password) {

        this.enabled = enabled;
        this.username = username;
        this.email = email;
        this.fullName = fullName;
        this.password = password;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPassword() {
        return password;
    }

    @Override
    public String toString() {
        return "AdminBootstrapProperties[credentials=REDACTED]";
    }
}
