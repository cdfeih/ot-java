package com.cdfeih.ot.java.dto;

import com.cdfeih.ot.java.enums.CanvasMessageTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 画布消息传输对象
 *
 * @author hanfei@shareetech.com
 * @since 2025/9/1 15:50
 */
@Schema(description = "画布消息传输对象")
@Data
public class CanvasMessageDto {
    @Schema(description = "用户")
    private Long userDisplayName;
    @Schema(description = "用户Id")
    private Long userId;
    @Schema(description = "项目ID")
    private Long projectId;
    @Schema(description = "版本")
    private Long version;
    @Schema(description = "操作时间戳")
    private Long timestamp;
    @Schema(description = "消息类型")
    private CanvasMessageTypeEnum type;
    @Schema(description = "单次操作消息数据")
    private ElementOperationDto data;
    @Schema(description = "批量操作消息数据")
    private List<ElementOperationDto> dataList;
}
