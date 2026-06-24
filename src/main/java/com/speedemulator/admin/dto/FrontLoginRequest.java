package com.speedemulator.admin.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FrontLoginRequest {
    @NotBlank
    private String account;

    @NotBlank
    private String password;

    private String machineCode;

    @JsonAlias({"ipAddress", "clientIp", "dynamicIp", "ip"})
    private String networkIp;

    @JsonAlias({"region", "area", "loginArea"})
    private String loginRegion;
}
