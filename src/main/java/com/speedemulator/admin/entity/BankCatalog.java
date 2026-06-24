package com.speedemulator.admin.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "bank_catalogs", indexes = {
        @Index(name = "idx_bank_catalogs_code", columnList = "code", unique = true),
        @Index(name = "idx_bank_catalogs_category", columnList = "category")
})
public class BankCatalog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String code;

    @Column(nullable = false, length = 64)
    private String name;

    @Column(nullable = false, length = 32)
    private String category;

    @Column(nullable = false)
    private Boolean enabled = true;

    @Column(nullable = false)
    private Integer sortOrder = 0;
}
