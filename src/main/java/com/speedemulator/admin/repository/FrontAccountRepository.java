package com.speedemulator.admin.repository;

import com.speedemulator.admin.entity.FrontAccount;
import com.speedemulator.admin.entity.FrontPermissionPlan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface FrontAccountRepository extends JpaRepository<FrontAccount, Long> {
    Optional<FrontAccount> findByAccount(String account);

    boolean existsByAccount(String account);

    long countByPermissionPlan(FrontPermissionPlan permissionPlan);

    long countByPermissionPlanOrPermissionPlanIsNull(FrontPermissionPlan permissionPlan);

    long countByExpiresAtLessThanEqual(LocalDateTime expiresAt);

    long countByEnabledFalse();

    @Query("""
            select account from FrontAccount account
            where (:keyword is null
                or lower(account.account) like lower(concat('%', :keyword, '%'))
                or lower(account.displayName) like lower(concat('%', :keyword, '%'))
                or lower(account.phone) like lower(concat('%', :keyword, '%'))
                or lower(account.email) like lower(concat('%', :keyword, '%')))
              and (:enabled is null or account.enabled = :enabled)
              and (:bound is null
                or (:bound = true and account.boundMachineCode is not null and account.boundMachineCode <> '')
                or (:bound = false and (account.boundMachineCode is null or account.boundMachineCode = '')))
            order by account.createdAt desc, account.id desc
            """)
    Page<FrontAccount> searchAccounts(
            @Param("keyword") String keyword,
            @Param("enabled") Boolean enabled,
            @Param("bound") Boolean bound,
            Pageable pageable);
}
