package com.promowise.repository;

import com.promowise.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    @Query("SELECT t FROM Transaction t JOIN FETCH t.customer JOIN FETCH t.product JOIN FETCH t.store")
    List<Transaction> findAllWithDetails();

    @Query("SELECT t FROM Transaction t JOIN FETCH t.product JOIN FETCH t.store WHERE t.customer.id = :customerId ORDER BY t.transactionDate DESC")
    List<Transaction> findByCustomerIdWithDetails(Long customerId);
}
