package com.promowise.repository;

import com.promowise.entity.Customer;
import com.promowise.entity.CustomerSegment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    List<Customer> findBySegment(CustomerSegment segment);
    List<Customer> findByRegionIgnoreCase(String region);
}
