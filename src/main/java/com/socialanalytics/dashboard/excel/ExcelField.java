package com.socialanalytics.dashboard.excel;

import java.lang.reflect.Field;

public record ExcelField(Field field, String name, int order) {

    public Class<?> type() {
        return field.getType();
    }

    public Object readFrom(Object target) {
        try {
            return field.get(target);
        } catch (IllegalAccessException e) {
            throw new ExcelParseException("Cannot read field " + field.getName(), e);
        }
    }

    public void writeTo(Object target, Object value) {
        try {
            field.set(target, value);
        } catch (IllegalAccessException e) {
            throw new ExcelParseException("Cannot write field " + field.getName(), e);
        }
    }
}
