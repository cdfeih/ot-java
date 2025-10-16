package com.cdfeih.ot.java.dto;

import com.cdfeih.ot.java.enums.OperactionActionEnum;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/8/28 15:17
 */
@Data
public class ElementOperationDto {
    @Schema(description = "元模型操作类型")
    private OperactionActionEnum action;
    @Schema(description = "本次操作具体数据")
    private JsonNode newData;
    @Schema(description = "反向操作具体数据")
    private JsonNode oldData;
}
