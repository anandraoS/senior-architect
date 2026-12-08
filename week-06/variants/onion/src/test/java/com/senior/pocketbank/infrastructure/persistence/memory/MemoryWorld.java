package com.senior.pocketbank.infrastructure.persistence.memory;

import java.time.Clock;

import com.senior.pocketbank.application.AccountApplicationService;
import com.senior.pocketbank.application.AuditApplicationService;
import com.senior.pocketbank.application.TransferApplicationService;
import com.senior.pocketbank.core.repository.AccountRepository;
import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.core.repository.FaultPoint;
import com.senior.pocketbank.core.repository.FixtureRepository;
import com.senior.pocketbank.core.repository.LedgerRepository;
import com.senior.pocketbank.core.repository.TransferRepository;
import com.senior.pocketbank.core.repository.UnitOfWork;
import com.senior.pocketbank.core.service.TransferDomainService;

/**
 * Test support (NOT a test): the real memory adapter and the real application services wired by hand, without a Spring
 * context. The fault point is armable from the test, so rollback can be proven against the real snapshot restore.
 */
final class MemoryWorld {

    final MemoryStore store = new MemoryStore();
    final UnitOfWork unitOfWork = new MemoryUnitOfWork(store);
    final AccountRepository accounts = new MemoryAccountRepository(store);
    final TransferRepository transfers = new MemoryTransferRepository(store);
    final LedgerRepository ledger = new MemoryLedgerRepository(store);
    final FixtureRepository fixture = new MemoryFixtureRepository(store);

    private volatile FailurePoint armed = FailurePoint.NONE;

    final FaultPoint faults = point -> {
        if (armed != FailurePoint.NONE && armed == point) {
            throw new IllegalStateException("test failure at " + point);
        }
    };

    final TransferApplicationService transferService = new TransferApplicationService(new TransferDomainService(),
            unitOfWork, accounts, transfers, ledger, faults, Clock.systemUTC());
    final AccountApplicationService accountService = new AccountApplicationService(unitOfWork, accounts, ledger);
    final AuditApplicationService auditService = new AuditApplicationService(unitOfWork, accounts, transfers, ledger);

    /** Arms (or with NONE disarms) the failure point. */
    void arm(FailurePoint point) {
        this.armed = point;
    }
}
