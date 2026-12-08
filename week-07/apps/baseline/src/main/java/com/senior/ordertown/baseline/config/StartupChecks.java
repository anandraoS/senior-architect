package com.senior.ordertown.baseline.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Configuration safety (area {@code other}): refuses to start with an unsafe address. The only rule of the baseline:
 * {@code server.address} must be exactly {@code 127.0.0.1} (a local lab, nothing here is meant for the network). The message
 * names the PROPERTY, never a value. The rule is the static {@link #check} method, which needs no Spring and is tested with
 * plain JUnit.
 */
@Component
public class StartupChecks implements InitializingBean {

    private final Environment environment;

    /**
     * Creates the check.
     *
     * @param environment used to read {@code server.address}
     */
    public StartupChecks(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        check(environment.getProperty("server.address"));
    }

    /**
     * Runs the rule.
     *
     * @param serverAddress the value of {@code server.address}, may be null
     * @throws IllegalStateException with a message that names the property and never a value
     */
    public static void check(String serverAddress) {
        if (serverAddress == null || !"127.0.0.1".equals(serverAddress.strip())) {
            throw new IllegalStateException("server.address must be 127.0.0.1: OrderTown is a local lab");
        }
    }
}
