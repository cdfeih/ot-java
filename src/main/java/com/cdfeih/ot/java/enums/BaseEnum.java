package com.cdfeih.ot.java.enums;

/**
 * @param <T> 枚举值类型
 * @author hanfei@shareetech.com
 * @since 2025/6/23 16:15
 */
public interface BaseEnum<T> {
    T getValue();

    String getDesc();

    /**
     * 根据值返回枚举对象
     *
     * @param enumClass 枚举类
     * @param value     枚举值
     * @param <E>       枚举类型
     * @return 枚举对象
     */
    static <E extends Enum<E> & BaseEnum> E getEnumByValue(Class<E> enumClass, Object value) {
        if (!enumClass.isEnum()) {
            return null;
        }
        // 获取枚举类的所有实例
        E[] enumConstants = enumClass.getEnumConstants();
        for (E constant : enumConstants) {
            if (constant.getValue().equals(value)) {
                return constant;
            }
        }
        return null;
    }

    /**
     * 根据值返回枚举对象
     *
     * @param enumClass 枚举类
     * @param value     枚举值
     * @param <E>       枚举类型
     * @return 枚举对象
     */
    static <E extends Enum<E> & BaseEnum> E getEnumByDesc(Class<E> enumClass, Object value) {
        if (!enumClass.isEnum()) {
            return null;
        }
        // 获取枚举类的所有实例
        E[] enumConstants = enumClass.getEnumConstants();
        for (E constant : enumConstants) {
            if (constant.getDesc().equals(value)) {
                return constant;
            }
        }
        return null;
    }

    /**
     * 根据值获取枚举描述
     *
     * @param enumClass 枚举类
     * @param value     枚举值
     * @param <E>       枚举类型
     * @return 枚举描述
     */
    static <E extends Enum<E> & BaseEnum> String getDescByValue(Class<E> enumClass, Object value) {
        if (!enumClass.isEnum()) {
            return null;
        }
        E enumByValue = getEnumByValue(enumClass, value);
        if (enumByValue == null) {
            return null;
        } else {
            return enumByValue.getDesc();
        }
    }
}
