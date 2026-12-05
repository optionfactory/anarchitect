package org.springframework.transaction.support;

public interface TransactionOperations {

    void executeWithoutResult(Runnable action);
}
