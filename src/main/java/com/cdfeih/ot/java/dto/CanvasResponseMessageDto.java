package com.cdfeih.ot.java.dto;

import com.cdfeih.ot.java.enums.CanvasMessageTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 画布消息传输对象
 *
 * @author hanfei@shareetech.com
 * @since 2025/9/1 15:50
 */
@Schema(description = "画布消息传输对象")
@Data
public class CanvasResponseMessageDto {
    @Schema(description = "消息类型")
    private CanvasMessageTypeEnum type;
    @Schema(description = "消息数据")
    private String data;
}
