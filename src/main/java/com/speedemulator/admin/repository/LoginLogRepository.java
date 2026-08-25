package com.speedemulator.admin.repository;

import com.speedemulator.admin.entity.LoginLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoginLogRepository extends JpaRepository<LoginLog, Long> {
    List<LoginLog> findTop80ByOrderByCreatedAtDesc();

    Page<LoginLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
