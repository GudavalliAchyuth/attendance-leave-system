package com.calibo.attendance.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.security.SecureRandom;

@Configuration(proxyBeanMethods = false)
public class PasswordConfiguration {

    @Bean
    public PasswordEncoder passwordEncoder(
            AuthProperties authProperties,
            SecureRandom secureRandom) {

        return new BCryptPasswordEncoder(
                authProperties.bcryptStrength(),
                secureRandom
        );
    }
}