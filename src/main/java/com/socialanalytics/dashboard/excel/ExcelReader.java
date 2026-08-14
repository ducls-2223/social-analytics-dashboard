package com.socialanalytics.dashboard.excel;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

@Component
public class ExcelReader {

    public <T> List<ExcelRow<T>> read(InputStream input, Class<T> type) {
        List<ExcelField> fields = ExcelSchema.fieldsOf(type);
        try (Workbook workbook = WorkbookFactory.create(input)) {
            Sheet sheet = workbook.getSheetAt(0);
            Row header = sheet.getRow(sheet.getFirstRowNum());
            if (header == null) {
                throw new ExcelParseException("Excel file has no header row");
            }
            Map<String, Integer> columnIndexes = readHeader(header);
            Map<ExcelField, Integer> bindings = bindFields(fields, columnIndexes);
            return readRows(sheet, bindings, type);
        } catch (IOException e) {
            throw new ExcelParseException("Cannot read Excel file", e);
        }
    }

    private Map<String, Integer> readHeader(Row header) {
        Map<String, Integer> indexes = new HashMap<>();
        for (Cell cell : header) {
            String name = cell.getStringCellValue();
            if (name != null && !name.isBlank()) {
                indexes.put(normalize(name), cell.getColumnIndex());
            }
        }
        return indexes;
    }

    private Map<ExcelField, Integer> bindFields(List<ExcelField> fields, Map<String, Integer> columnIndexes) {
        Map<ExcelField, Integer> bindings = new HashMap<>();
        List<String> missing = new ArrayList<>();
        for (ExcelField field : fields) {
            Integer index = columnIndexes.get(normalize(field.name()));
            if (index == null) {
                missing.add(field.name());
            } else {
                bindings.put(field, index);
            }
        }
        if (!missing.isEmpty()) {
            throw new ExcelParseException("Missing required column(s): " + String.join(", ", missing));
        }
        return bindings;
    }

    private <T> List<ExcelRow<T>> readRows(Sheet sheet, Map<ExcelField, Integer> bindings, Class<T> type) {
        List<ExcelRow<T>> rows = new ArrayList<>();
        for (int index = sheet.getFirstRowNum() + 1; index <= sheet.getLastRowNum(); index++) {
            Row row = sheet.getRow(index);
            if (row == null || isEmptyRow(row, bindings)) {
                continue;
            }
            int rowNumber = index + 1;
            T target = newInstance(type);
            bindings.forEach((field, columnIndex) -> {
                Cell cell = row.getCell(columnIndex);
                field.writeTo(target, ExcelCellConverter.toJavaValue(cell, field.type(), field.name(), rowNumber));
            });
            rows.add(new ExcelRow<>(rowNumber, target));
        }
        return rows;
    }

    private boolean isEmptyRow(Row row, Map<ExcelField, Integer> bindings) {
        return bindings.values().stream()
                .map(row::getCell)
                .allMatch(cell -> cell == null || cell.toString().isBlank());
    }

    private <T> T newInstance(Class<T> type) {
        try {
            Constructor<T> constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new ExcelParseException("Type %s needs a no-arg constructor".formatted(type.getName()), e);
        }
    }

    private String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
