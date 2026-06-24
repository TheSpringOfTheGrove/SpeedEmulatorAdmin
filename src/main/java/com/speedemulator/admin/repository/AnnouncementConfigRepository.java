package com.speedemulator.admin.repository;

import com.speedemulator.admin.entity.AnnouncementConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AnnouncementConfigRepository extends JpaRepository<AnnouncementConfig, Long> {
    Optional<AnnouncementConfig> findFirstByOrderByIdAsc();
}
