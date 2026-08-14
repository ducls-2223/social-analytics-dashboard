package com.socialanalytics.dashboard.excel;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ExcelSchema {

    private static final Map<Class<?>, List<ExcelField>> CACHE = new ConcurrentHashMap<>();

    private ExcelSchema() {
    }

    public static List<ExcelField> fieldsOf(Class<?> type) {
        return CACHE.computeIfAbsent(type, ExcelSchema::resolve);
    }

    private static List<ExcelField> resolve(Class<?> type) {
        List<ExcelField> fields = new ArrayList<>();
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                ExcelColumn column = field.getAnnotation(ExcelColumn.class);
                if (column == null) {
                    continue;
                }
                field.setAccessible(true);
                fields.add(new ExcelField(field, column.name(), column.order()));
            }
        }
        if (fields.isEmpty()) {
            throw new ExcelParseException("No @ExcelColumn field declared on " + type.getName());
        }
        fields.sort(Comparator.comparingInt(ExcelField::order).thenComparing(ExcelField::name));
        return List.copyOf(fields);
    }
}
