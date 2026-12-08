package com.senior.coinledger.crud.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Role: configuration safety of the CRUD baseline: refuses to start with an unsafe address. The only rule:
 * {@code server.address} must be exactly {@code 127.0.0.1} (a local lab, nothing here is meant for the network; a missing value
 * would bind every interface and is refused too). The message names the PROPERTY, never a value. The rule is the static
 * {@link #check} method, which needs no Spring and is tested with plain JUnit. An {@link InitializingBean} is enough here: the
 * baseline has no bean whose failure could hide the refusal (the event-sourced app uses a {@code BeanFactoryPostProcessor}
 * because it does).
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
        if (!"127.0.0.1".equals(serverAddress)) {
            throw new IllegalStateException("server.address must be 127.0.0.1: the CoinLedger baseline is a local lab");
        }
    }
}
