
package com.calibo.attendance.auth.config;

import com.calibo.attendance.auth.service.AdminBootstrapService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;

import org.springframework.stereotype.Component;

@Component
public class AdminBootstrapRunner
        implements ApplicationRunner {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    AdminBootstrapRunner.class);

    private final AdminBootstrapProperties properties;

    private final AdminBootstrapService bootstrapService;

    public AdminBootstrapRunner(
            AdminBootstrapProperties properties,
            AdminBootstrapService bootstrapService) {

        this.properties = properties;
        this.bootstrapService = bootstrapService;
    }

    @Override
    public void run(ApplicationArguments args) {

        if (!properties.isEnabled()) {

            logger.debug(
                    "Administrator bootstrap is disabled");

            return;
        }

        boolean created =
                bootstrapService.initializeAdmin();

        if (created) {

            logger.info(
                    "Initial administrator account created successfully");

            logger.info(
                    "Disable administrator bootstrap "
                    + "and remove bootstrap credentials");

        } else {

            logger.info(
                    "Administrator already exists. "
                    + "Bootstrap skipped");
        }
    }
}
