package com.cdfeih.ot.java.dto;

import com.cdfeih.ot.java.enums.OperactionActionEnum;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/8/28 15:17
 */
@Data
public class OperationRecordDto {
    private OperactionActionEnum action;
    private Long userId;
    private String operationId;
    private ElementOperationDto operation;
    private Long timestamp;
    private Long version;
    private Long target;
    private JsonNode data;
}
