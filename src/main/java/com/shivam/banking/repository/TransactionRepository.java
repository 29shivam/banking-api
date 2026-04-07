package com.shivam.banking.repository;

import com.shivam.banking.model.Transaction;
import com.shivam.banking.model.TransactionStatus;
import com.shivam.banking.model.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByReferenceNumber(String referenceNumber);

    Page<Transaction> findBySourceAccountId(Long accountId, Pageable pageable);

    Page<Transaction> findByTargetAccountId(Long accountId, Pageable pageable);

    // All transactions for an account (both directions), sorted by date
    @Query("""
        SELECT t FROM Transaction t
        WHERE t.sourceAccount.id = :accountId OR t.targetAccount.id = :accountId
        ORDER BY t.createdAt DESC
    """)
    Page<Transaction> findAllByAccountId(Long accountId, Pageable pageable);

    @Query("""
        SELECT t FROM Transaction t
        WHERE (t.sourceAccount.id = :accountId OR t.targetAccount.id = :accountId)
        AND t.createdAt BETWEEN :from AND :to
    """)
    Page<Transaction> findByAccountIdAndDateRange(
            Long accountId, LocalDateTime from, LocalDateTime to, Pageable pageable);

    long countBySourceAccountIdAndStatusAndCreatedAtAfter(
            Long accountId, TransactionStatus status, LocalDateTime after);
}
