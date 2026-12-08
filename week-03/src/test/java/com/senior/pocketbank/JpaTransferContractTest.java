package com.senior.pocketbank;

import java.util.EnumSet;
import java.util.Set;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import com.senior.pocketbank.domain.Strategy;
import com.senior.pocketbank.support.AbstractPocketBankTest;

/**
 * The same transfer contract against the comparison adapter: PostgreSQL through JPA/Hibernate
 * ({@code pocketbank.persistence=jpa}). The adapter supports {@code CONDITIONAL_UPDATE}, {@code PESSIMISTIC} and
 * {@code OPTIMISTIC}; {@code UNSAFE_READ_MODIFY_WRITE} must answer 400 {@code unsupported_option}. Own application
 * context, closed after the class so its connection pool does not stay open.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            AbstractPocketBankTest.ADMIN_TOKEN_PROPERTY,
            AbstractPocketBankTest.LAB_ENABLED,
            "pocketbank.persistence=jpa"
        })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class JpaTransferContractTest extends TransferContractTest {

    @Override
    protected String persistenceName() {
        return "jpa";
    }

    @Override
    protected Set<Strategy> supportedStrategies() {
        return EnumSet.of(Strategy.CONDITIONAL_UPDATE, Strategy.PESSIMISTIC, Strategy.OPTIMISTIC);
    }
}
