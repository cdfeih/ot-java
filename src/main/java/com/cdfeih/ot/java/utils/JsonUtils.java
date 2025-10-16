package com.cdfeih.ot.java.utils;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.introspect.AnnotatedMember;
import com.fasterxml.jackson.databind.introspect.JacksonAnnotationIntrospector;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TimeZone;

import static org.apache.commons.lang3.StringUtils.isEmpty;

/**
 * Json工具类
 *
 * @author hanfei
 * @since 2025/05/09
 */
public class JsonUtils {
    private static final ObjectMapper OBJECT_MAPPER;
    private static final String DEFAULT_DATETIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    private static final String DEFAULT_DATE_FORMAT = "yyyy-MM-dd";

    private static final String DEFAULT_TIME_FORMAT = "HH:mm:ss";

    static {
        Jackson2ObjectMapperBuilder builder = new Jackson2ObjectMapperBuilder();
        jackson2ObjectMapperBuilderCustomizer().customize(builder);

        OBJECT_MAPPER = builder.build();
//        OBJECT_MAPPER.findAndRegisterModules();
        OBJECT_MAPPER.configure(SerializationFeature.WRITE_ENUMS_USING_TO_STRING, true);
        OBJECT_MAPPER.setSerializationInclusion(JsonInclude.Include.NON_NULL);
    }

    public static Jackson2ObjectMapperBuilderCustomizer jackson2ObjectMapperBuilderCustomizer() {
        return builder -> {
            builder
                // 序列化时，对象为 null，是否抛异常
                .failOnEmptyBeans(false)
                // 反序列化时，json 中包含对象不存在属性时，是否抛异常
                .failOnUnknownProperties(false)
                // 禁止将 java.util.Date、Calendar 序列化为数字(时间戳)
                .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                // 枚举类型序列化为字符串
                .featuresToEnable(SerializationFeature.WRITE_ENUMS_USING_TO_STRING)
                // 设置 java.util.Date, Calendar 序列化、反序列化的格式
                .dateFormat(new SimpleDateFormat(DEFAULT_DATETIME_PATTERN))
                // 设置 java.util.Date, Calendar 序列化、反序列化的时区
                .timeZone(TimeZone.getTimeZone("GMT+8"));

            // Jackson 序列化 long类型为String，解决后端返回的Long类型在前端精度丢失的问题
            builder.serializerByType(BigInteger.class, ToStringSerializer.instance);
            builder.serializerByType(Long.class, ToStringSerializer.instance);
            builder.serializerByType(Long.TYPE, ToStringSerializer.instance);

            // 配置 Jackson 反序列化 LocalDateTime、LocalDate、LocalTime 时使用的格式
            builder.deserializerByType(LocalDateTime.class, new LocalDateTimeDeserializer(DateTimeFormatter.ofPattern(DEFAULT_DATETIME_PATTERN)));
            builder.deserializerByType(LocalDate.class, new LocalDateDeserializer(DateTimeFormatter.ofPattern(DEFAULT_DATE_FORMAT)));
            builder.deserializerByType(LocalTime.class, new LocalTimeDeserializer(DateTimeFormatter.ofPattern(DEFAULT_TIME_FORMAT)));

            // 配置 Jackson 序列化 LocalDateTime、LocalDate、LocalTime 时使用的格式
            builder.serializers(new LocalDateTimeSerializer(DateTimeFormatter.ofPattern(DEFAULT_DATETIME_PATTERN)));
            builder.serializers(new LocalDateSerializer(DateTimeFormatter.ofPattern(DEFAULT_DATE_FORMAT)));
            builder.serializers(new LocalTimeSerializer(DateTimeFormatter.ofPattern(DEFAULT_TIME_FORMAT)));
        };
    }

    public static String fromObjToJson(Object o) {
        try {
            if (o == null) {
                return null;
            }
            return OBJECT_MAPPER.writeValueAsString(o);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static <T> T fromJsonToObj(String s, Class<T> clazz) {
        try {
            return (T) OBJECT_MAPPER.readValue(s, clazz);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static <T> List<T> fromJsonToList(String json, Class<T> clazz) {
        try {
            if (isEmpty(json)) {
                return new ArrayList<>();
            }
            // 显式构造包含元素类型的 JavaType（解决类型擦除问题）
            com.fasterxml.jackson.databind.JavaType listType = OBJECT_MAPPER.getTypeFactory()
                .constructParametricType(List.class, clazz);
            return OBJECT_MAPPER.readValue(json, listType);
        } catch (IOException e) {
            throw new RuntimeException("JSON 转换为 List 失败", e);
        }
    }

    public static <T> T fromJsonToObj(String s, TypeReference<T> typeReference) {
        try {
            return OBJECT_MAPPER.readValue(s, typeReference);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static <T> T fromJsonToObj(String s, Class<T> clazz, Set<String> fieldsToExclude) {
        try {
            ObjectMapper tempMapper = OBJECT_MAPPER.copy();
            tempMapper.setAnnotationIntrospector(new JacksonAnnotationIntrospector() {
                @Override
                public boolean hasIgnoreMarker(AnnotatedMember m) {
                    return super.hasIgnoreMarker(m) || fieldsToExclude.contains(m.getName());
                }
            });
            return tempMapper.readValue(s, clazz);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static <T> T fromJsonToObj(InputStream src, TypeReference<?> typeReference) {
        try {
            return (T) OBJECT_MAPPER.readValue(src, typeReference);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * 从 jsonNode中获取int类型字段
     *
     * @param jsonNode  jsonNode对象
     * @param fieldName 字段名称
     * @return int类型字段
     */
    public static Integer getInt(JsonNode jsonNode, String fieldName) {
        if (Objects.isNull(jsonNode) || isEmpty(fieldName)) {
            return null;
        }
        JsonNode subJsonNode = jsonNode.get(fieldName);
        return Objects.nonNull(subJsonNode) ? subJsonNode.asInt() : null;
    }

    /**
     * 从 jsonNode中获取boolean类型字段
     *
     * @param jsonNode  jsonNode对象
     * @param fieldName 字段名称
     * @return int类型字段
     */
    public static Boolean getBoolean(JsonNode jsonNode, String fieldName) {
        if (Objects.isNull(jsonNode) || isEmpty(fieldName)) {
            return null;
        }
        JsonNode subJsonNode = jsonNode.get(fieldName);
        return Objects.nonNull(subJsonNode) ? subJsonNode.asBoolean() : null;
    }

    /**
     * 从 jsonNode中获取字符类型字段
     *
     * @param jsonNode  jsonNode对象
     * @param fieldName 字段名称
     * @return 字符类型字段
     */
    public static String getString(JsonNode jsonNode, String fieldName) {
        if (Objects.isNull(jsonNode) || isEmpty(fieldName)) {
            return null;
        }
        JsonNode subJsonNode = jsonNode.get(fieldName);
        return Objects.nonNull(subJsonNode) ? subJsonNode.asText() : null;
    }
}
