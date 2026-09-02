package com.speedemulator.admin.repository;

import com.speedemulator.admin.entity.BankUserInfo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BankUserInfoRepository extends JpaRepository<BankUserInfo, Long> {
    List<BankUserInfo> findByBankCatalogIdOrderByUserCodeAscIdAsc(Long bankCatalogId);

    Page<BankUserInfo> findByBankCatalogIdOrderByUserCodeAscIdAsc(Long bankCatalogId, Pageable pageable);

    List<BankUserInfo> findByBankCodeOrderByUserCodeAscIdAsc(String bankCode);

    long countByBankCatalogId(Long bankCatalogId);

    @Modifying
    @Query("""
            update BankUserInfo info
            set info.bankName = :bankName,
                info.bankCategory = :bankCategory
            where info.bankCatalogId = :bankCatalogId
            """)
    int updateBankSnapshot(
            @Param("bankCatalogId") Long bankCatalogId,
            @Param("bankName") String bankName,
            @Param("bankCategory") String bankCategory);
}
