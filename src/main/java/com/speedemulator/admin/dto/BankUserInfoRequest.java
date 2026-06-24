package com.speedemulator.admin.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class BankUserInfoRequest {
    private String bankCode;

    private String userCode;

    @NotBlank
    private String accountName;

    @NotBlank
    private String accountNo;

    private String idNumber;

    private String phoneNumber;

    private String openBranch;

    private BigDecimal balance;

    private String loginPassword;

    private String paymentPassword;

    @JsonProperty("uShieldNo")
    @JsonAlias({"UShieldNo", "ushieldNo"})
    private String uShieldNo;

    private String remark;

    private LocalDateTime startDate;

    private LocalDateTime endDate;

    private String transactionType;

    private String currency;

    private String chapterCode;

    private String chapterBranch;

    private Boolean shouldPrintSeal;

    private BigDecimal openingBalance;

    private Boolean autoCalculateInterest;

    private String sealImagePath;

    private Boolean enabled;
}
