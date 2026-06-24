package com.speedemulator.admin.repository;

import com.speedemulator.admin.entity.BankUserInfo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BankUserInfoRepository extends JpaRepository<BankUserInfo, Long> {
    List<BankUserInfo> findByBankCatalogIdOrderByUserCodeAscIdAsc(Long bankCatalogId);

    List<BankUserInfo> findByBankCodeOrderByUserCodeAscIdAsc(String bankCode);
}
