package com.cdfeih.ot.java.dto;

import lombok.Data;

/**
 * @author hanfei@shareetech.com
 * @since 2025/4/30 16:50
 */
@Data
public class SecurityUser {
    private Long id;
    private String username;
    private String displayName;
    private String password;
    private Boolean isActive;
    private Boolean needUpdatePassword;
    private String position;
    private String employeeId;
}
