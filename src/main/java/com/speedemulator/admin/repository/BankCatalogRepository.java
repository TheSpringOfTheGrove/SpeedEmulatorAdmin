package com.speedemulator.admin.repository;

import com.speedemulator.admin.entity.BankCatalog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BankCatalogRepository extends JpaRepository<BankCatalog, Long> {
    Optional<BankCatalog> findByCode(String code);

    boolean existsByCode(String code);

    List<BankCatalog> findAllByOrderByCategoryAscSortOrderAsc();

    List<BankCatalog> findByEnabledTrueOrderByCategoryAscSortOrderAsc();

    List<BankCatalog> findByCategoryOrderBySortOrderAsc(String category);

    Page<BankCatalog> findByCategoryOrderByEnabledDescSortOrderAscIdAsc(String category, Pageable pageable);
}
