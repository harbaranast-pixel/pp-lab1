package org.example.testutil;

import lombok.experimental.UtilityClass;

import java.lang.reflect.Field;

@UtilityClass
public class EntityTestUtils {
    public static void setField(Object target, String fieldName, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (NoSuchFieldException | IllegalAccessException exception) {
            throw new IllegalArgumentException("Cannot set field: " + fieldName, exception);
        }
    }
}
