package com.smartcity.platform.dto;

import lombok.Data;

@Data
public class SignupRequest {
    private String email;
    private String password;
    private String name;
    private String role; // CITIZEN, EMPLOYEE, MANAGER, SUPER_ADMIN
}
