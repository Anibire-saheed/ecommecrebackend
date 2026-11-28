package com.ethica.marketplace.repository;

import com.ethica.marketplace.entity.OrderRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<OrderRecord, Long> {
    List<OrderRecord> findByUserIdOrderByCreatedAtDesc(Long userId);
    Page<OrderRecord> findByUserId(Long userId, Pageable pageable);
}
