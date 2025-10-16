package com.cdfeih.ot.java.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author hanfei@shareetech.com
 * @since 2025/7/25 15:50
 */
@Getter
@AllArgsConstructor
public enum CanvasMessageTypeEnum implements BaseEnum<Integer> {
    JOIN_PROJECT(10, "加入项目"),
    LEAVE_PROJECT(20, "离开项目"),
    JOIN_CANVAS(30, "加入画布"),
    LEAVE_CANVAS(40, "离开画布"),
    OPERATION_ELEMENT(50, "建模操作"),
    OPERATION_ELEMENTS(60, "批量建模操作"),
    UNDO(70, "撤销"),
    REDO(80, "重做"),
    CURSOR(90, "光标位置更新");
    @JsonValue
    @EnumValue
    private final Integer value;
    private final String desc;
}
