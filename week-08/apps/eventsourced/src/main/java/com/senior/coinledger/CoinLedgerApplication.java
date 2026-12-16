package com.senior.coinledger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * CoinLedger, the EVENT-SOURCED loyalty wallet (Week 08). Role: application entry point, the only class in the root package.
 *
 * <p>The component scan covers the whole {@code com.senior.coinledger} tree, but only the {@code web} and {@code config}
 * packages contain Spring components: the domain, the application services and the adapters are plain classes that
 * {@code config} wires by hand (see {@code ServiceWiring}, {@code MemoryWiring} and {@code JdbcWiring}). HTTP listens on
 * 127.0.0.1:20801.
 *
 * <p>The DataSource auto-configuration is EXCLUDED (the starter is on the class path only for {@code JdbcClient} and HikariCP):
 * in the default storage mode {@code memory} no database exists, no pool is created and no password is read; in mode
 * {@code jdbc} the pool is built by hand in {@code JdbcWiring} from the typed properties. Both the Boot 4 package
 * ({@code org.springframework.boot.jdbc.autoconfigure}) and the Boot 3 package are listed: a name whose class does not exist is
 * ignored by Boot, so the exclusion holds in either layout. GENERATED / NOT EXECUTED.
 */
@org.springframework.context.annotation.Import({lab.events.BusinessEvents.class, lab.events.BusinessEventAdvice.class})
@SpringBootApplication(excludeName = {
    "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
    "org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration",
    "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration",
    "org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration"
})
@ConfigurationPropertiesScan
public class CoinLedgerApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (for example {@code --coinledger.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(CoinLedgerApplication.class, args);
    }
}
