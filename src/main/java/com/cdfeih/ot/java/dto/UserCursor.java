package com.cdfeih.ot.java.dto;

import lombok.Data;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/8/28 15:11
 */
@Data
public class UserCursor {
    private Long userId;
    private String displayName;
    private Double x;
    private Double y;
    private Long viewId;
    private Long timestamp;
}
