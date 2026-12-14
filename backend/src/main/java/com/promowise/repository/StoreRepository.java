package com.promowise.repository;

import com.promowise.entity.Store;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface StoreRepository extends JpaRepository<Store, Long> {
    Optional<Store> findByCodeIgnoreCase(String code);
    List<Store> findByRegionIgnoreCase(String region);
}
