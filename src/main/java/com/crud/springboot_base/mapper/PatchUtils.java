package com.crud.springboot_base.mapper;

import org.springframework.beans.BeanWrapper;
import org.springframework.beans.PropertyAccessorFactory;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;

import java.beans.PropertyDescriptor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;

/**
 * Utility for applying non-null property values from a patch DTO onto an existing entity.
 * Supports both JavaBean POJOs and Java records as the source object.
 */
public final class PatchUtils {

    private PatchUtils() {
    }

    /**
     * Copies every non-null property from {@code source} onto {@code target}.
     * Properties whose value is {@code null} in {@code source} are skipped so
     * existing values on {@code target} remain unchanged.
     *
     * @param source patch DTO (POJO or record), may be {@code null}
     * @param target target entity to mutate in place, may be {@code null}
     */
    public static void copyNonNullProperties(Object source, Object target) {
        if (source == null || target == null) {
            return;
        }

        BeanWrapper targetWrapper = PropertyAccessorFactory.forBeanPropertyAccess(target);

        if (source.getClass().isRecord()) {
            copyFromRecord(source, target, targetWrapper);
            return;
        }

        copyFromBean(source, target, targetWrapper);
    }

    private static void copyFromRecord(Object source, Object target, BeanWrapper targetWrapper) {
        for (RecordComponent component : source.getClass().getRecordComponents()) {
            Method accessor = component.getAccessor();
            ReflectionUtils.makeAccessible(accessor);
            Object value = ReflectionUtils.invokeMethod(accessor, source);
            if (value != null) {
                setPropertyIfPresent(target, targetWrapper, component.getName(), value);
            }
        }
    }

    private static void copyFromBean(Object source, Object target, BeanWrapper targetWrapper) {
        BeanWrapper sourceWrapper = PropertyAccessorFactory.forBeanPropertyAccess(source);
        for (PropertyDescriptor descriptor : sourceWrapper.getPropertyDescriptors()) {
            String propertyName = descriptor.getName();
            if ("class".equals(propertyName) || !sourceWrapper.isReadableProperty(propertyName)) {
                continue;
            }
            Object value = sourceWrapper.getPropertyValue(propertyName);
            if (value != null) {
                setPropertyIfPresent(target, targetWrapper, propertyName, value);
            }
        }
    }

    private static void setPropertyIfPresent(Object target,
                                             BeanWrapper targetWrapper,
                                             String propertyName,
                                             Object value) {
        if (targetWrapper.isWritableProperty(propertyName)) {
            Class<?> targetType = targetWrapper.getPropertyType(propertyName);
            if (targetType == null || ClassUtils.isAssignableValue(targetType, value)) {
                targetWrapper.setPropertyValue(propertyName, value);
            }
            return;
        }

        Field field = ReflectionUtils.findField(target.getClass(), propertyName);
        if (field != null && ClassUtils.isAssignableValue(field.getType(), value)) {
            ReflectionUtils.makeAccessible(field);
            ReflectionUtils.setField(field, target, value);
        }
    }
}
