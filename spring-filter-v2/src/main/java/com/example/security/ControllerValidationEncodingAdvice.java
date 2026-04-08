package com.example.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.lang.reflect.Array;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.time.temporal.Temporal;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@Component
@RestControllerAdvice
public class ControllerValidationEncodingAdvice extends RequestBodyAdviceAdapter implements ResponseBodyAdvice<Object> {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final Validator validator;
    private final ObjectMapper objectMapper;

    public ControllerValidationEncodingAdvice(Validator validator, ObjectMapper objectMapper) {
        this.validator = validator;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(
        MethodParameter returnType,
        Class<? extends HttpMessageConverter<?>> converterType
    ) {
        return true;
    }

    @Override
    public Object afterBodyRead(
        Object body,
        org.springframework.http.HttpInputMessage inputMessage,
        MethodParameter parameter,
        java.lang.reflect.Type targetType,
        Class<? extends HttpMessageConverter<?>> converterType
    ) {
        validate(body);
        return sanitizeAny(body);
    }

    @Override
    public Object beforeBodyWrite(
        Object body,
        MethodParameter returnType,
        MediaType selectedContentType,
        Class<? extends HttpMessageConverter<?>> selectedConverterType,
        ServerHttpRequest request,
        ServerHttpResponse response
    ) {
        if (body == null) {
            return null;
        }

        return sanitizeAny(body);
    }

    private void validate(Object body) {
        if (body == null) {
            return;
        }

        Set<ConstraintViolation<Object>> violations = validator.validate(body);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }

    private Object sanitizeAny(Object value) {
        if (value == null) {
            return null;
        }

        if (value instanceof String s) {
            return HtmlEscapeUtil.encode(s);
        }

        if (isSimpleValue(value)) {
            return value;
        }

        if (value instanceof Map<?, ?> map) {
            Map<Object, Object> out = new LinkedHashMap<>();
            map.forEach((k, v) -> out.put(k, sanitizeAny(v)));
            return out;
        }

        if (value instanceof Set<?> set) {
            Set<Object> out = new LinkedHashSet<>();
            set.forEach(item -> out.add(sanitizeAny(item)));
            return out;
        }

        if (value instanceof List<?> list) {
            return list.stream().map(this::sanitizeAny).toList();
        }

        if (value instanceof Collection<?> collection) {
            List<Object> out = new ArrayList<>(collection.size());
            collection.forEach(item -> out.add(sanitizeAny(item)));
            return out;
        }

        if (value.getClass().isArray()) {
            int length = Array.getLength(value);
            Class<?> componentType = value.getClass().getComponentType();
            Object sanitizedArray = Array.newInstance(componentType, length);

            for (int i = 0; i < length; i++) {
                Object item = Array.get(value, i);
                Array.set(sanitizedArray, i, sanitizeAny(item));
            }

            return sanitizedArray;
        }

        Map<String, Object> asMap = objectMapper.convertValue(value, MAP_TYPE);
        Map<String, Object> sanitized = new LinkedHashMap<>();
        asMap.forEach((k, v) -> sanitized.put(k, sanitizeAny(v)));
        return objectMapper.convertValue(sanitized, value.getClass());
    }

    private boolean isSimpleValue(Object value) {
        return value instanceof Number
            || value instanceof Boolean
            || value instanceof Character
            || value instanceof Enum
            || value instanceof Temporal
            || value instanceof BigDecimal
            || value instanceof BigInteger
            || value.getClass().isPrimitive();
    }
}
