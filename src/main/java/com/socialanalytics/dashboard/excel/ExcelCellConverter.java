package com.socialanalytics.dashboard.excel;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;

public final class ExcelCellConverter {

    private static final DataFormatter FORMATTER = new DataFormatter();

    private ExcelCellConverter() {
    }

    public static Object toJavaValue(Cell cell, Class<?> type, String column, int rowNumber) {
        if (isBlank(cell)) {
            return defaultValue(type);
        }
        try {
            return convert(cell, type);
        } catch (ExcelParseException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new ExcelParseException(
                    "Row %d, column '%s': cannot read value as %s".formatted(rowNumber, column, type.getSimpleName()),
                    e);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object convert(Cell cell, Class<?> type) {
        if (type == String.class) {
            return readString(cell);
        }
        if (type == long.class || type == Long.class) {
            return (long) readNumber(cell);
        }
        if (type == int.class || type == Integer.class) {
            return (int) readNumber(cell);
        }
        if (type == double.class || type == Double.class) {
            return readNumber(cell);
        }
        if (type == boolean.class || type == Boolean.class) {
            return readBoolean(cell);
        }
        if (type == Instant.class) {
            return readInstant(cell);
        }
        if (type == LocalDateTime.class) {
            return LocalDateTime.ofInstant(readInstant(cell), ZoneOffset.UTC);
        }
        if (type == LocalDate.class) {
            return readInstant(cell).atZone(ZoneOffset.UTC).toLocalDate();
        }
        if (type.isEnum()) {
            return Enum.valueOf((Class<Enum>) type, readString(cell).trim().toUpperCase());
        }
        throw new ExcelParseException("Unsupported Excel column type: " + type.getName());
    }

    public static void toCellValue(Cell cell, Object value, CellStyle dateStyle) {
        switch (value) {
            case null -> cell.setBlank();
            case String string -> cell.setCellValue(string);
            case Number number -> cell.setCellValue(number.doubleValue());
            case Boolean bool -> cell.setCellValue(bool);
            case Enum<?> enumValue -> cell.setCellValue(enumValue.name());
            case Instant instant -> writeDate(cell, LocalDateTime.ofInstant(instant, ZoneOffset.UTC), dateStyle);
            case LocalDateTime dateTime -> writeDate(cell, dateTime, dateStyle);
            case LocalDate date -> writeDate(cell, date.atStartOfDay(), dateStyle);
            default -> cell.setCellValue(value.toString());
        }
    }

    private static void writeDate(Cell cell, LocalDateTime value, CellStyle dateStyle) {
        cell.setCellValue(value);
        cell.setCellStyle(dateStyle);
    }

    private static boolean isBlank(Cell cell) {
        return cell == null
                || cell.getCellType() == CellType.BLANK
                || (cell.getCellType() == CellType.STRING && cell.getStringCellValue().isBlank());
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == int.class) {
            return 0;
        }
        return 0d;
    }

    private static String readString(Cell cell) {
        return FORMATTER.formatCellValue(cell).trim();
    }

    private static double readNumber(Cell cell) {
        if (cell.getCellType() == CellType.NUMERIC) {
            return cell.getNumericCellValue();
        }
        return Double.parseDouble(readString(cell));
    }

    private static boolean readBoolean(Cell cell) {
        if (cell.getCellType() == CellType.BOOLEAN) {
            return cell.getBooleanCellValue();
        }
        return Boolean.parseBoolean(readString(cell));
    }

    private static Instant readInstant(Cell cell) {
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toInstant(ZoneOffset.UTC);
        }
        String raw = readString(cell);
        if (raw.endsWith("Z")) {
            return Instant.parse(raw);
        }
        return LocalDateTime.parse(raw.replace(' ', 'T')).toInstant(ZoneOffset.UTC);
    }
}
