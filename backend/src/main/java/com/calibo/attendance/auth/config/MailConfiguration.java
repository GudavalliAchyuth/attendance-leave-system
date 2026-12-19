
package com.calibo.attendance.auth.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

@Configuration
public class MailConfiguration {

    @Bean
    public JavaMailSender javaMailSender(

            @Value("${MAIL_HOST:smtp.gmail.com}")
            String host,

            @Value("${MAIL_PORT:587}")
            int port,

            @Value("${MAIL_USERNAME:}")
            String username,

            @Value("${MAIL_PASSWORD:}")
            String password) {

        JavaMailSenderImpl mailSender =
                new JavaMailSenderImpl();

        mailSender.setHost(host);
        mailSender.setPort(port);
        mailSender.setUsername(username);
        mailSender.setPassword(password);
        mailSender.setDefaultEncoding("UTF-8");

        Properties properties =
                mailSender.getJavaMailProperties();

        properties.put(
                "mail.transport.protocol", "smtp");

        properties.put(
                "mail.smtp.auth", "true");

        properties.put(
                "mail.smtp.starttls.enable", "true");

        properties.put(
                "mail.smtp.starttls.required", "true");

        properties.put(
                "mail.smtp.ssl.checkserveridentity", "true");

        properties.put(
                "mail.smtp.connectiontimeout", "5000");

        properties.put(
                "mail.smtp.timeout", "5000");

        properties.put(
                "mail.smtp.writetimeout", "5000");

        properties.put(
                "mail.debug", "false");

        return mailSender;
    }
}
