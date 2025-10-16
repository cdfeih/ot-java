package com.cdfeih.ot.java.dto;

import com.cdfeih.ot.java.enums.CanvasMessageTypeEnum;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/9/1 15:50
 */
@Data
public class PjElementOperation {
    private Long projectId;
    private Long canvasId;
    private Long userId;
    private Long timestamp;
    private CanvasMessageTypeEnum type;
    private JsonNode data;
}
