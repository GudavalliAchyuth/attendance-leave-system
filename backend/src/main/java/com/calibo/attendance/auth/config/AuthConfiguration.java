package com.calibo.attendance.auth.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.SecureRandom;
import java.time.Clock;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({
        JwtProperties.class,
        AuthProperties.class
})
public class AuthConfiguration {

    @Bean
    public Clock applicationClock() {

        return Clock.systemUTC();
    }

    @Bean
    public SecureRandom secureRandom() {

        return new SecureRandom();
    }
}