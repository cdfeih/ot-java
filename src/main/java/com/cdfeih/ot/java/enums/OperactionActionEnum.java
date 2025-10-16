package com.cdfeih.ot.java.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 *
 * @author hanfei@shareetech.com
 * @since 2025/10/10 10:43
 */
@Getter
@AllArgsConstructor
public enum OperactionActionEnum implements BaseEnum<String> {
    ADD_ELEMENT("add_element", "创建元素"),
    UPDATE_ELEMENT("update_element", "修改元素"),
    DELETE_ELEMENT("delete_element", "删除元素"),
    MOVE_ELEMENT("move_element", "移动元素"),
    RESIZE_ELEMENT("resize_element", "调整元素大小");

    @JsonValue
    @EnumValue
    private final String value;
    private final String desc;
}
