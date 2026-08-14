package com.socialanalytics.dashboard.excel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
public class ExcelWriter {

    private static final String DATE_FORMAT = "yyyy-mm-dd hh:mm:ss";

    public <T> byte[] write(String sheetName, Class<T> type, List<T> values) {
        List<ExcelField> fields = ExcelSchema.fieldsOf(type);
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(sheetName);
            writeHeader(workbook, sheet, fields);
            writeBody(workbook, sheet, fields, values);
            autoSize(sheet, fields.size());
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new ExcelParseException("Cannot write Excel file", e);
        }
    }

    private void writeHeader(Workbook workbook, Sheet sheet, List<ExcelField> fields) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);

        Row header = sheet.createRow(0);
        for (int i = 0; i < fields.size(); i++) {
            var cell = header.createCell(i);
            cell.setCellValue(fields.get(i).name());
            cell.setCellStyle(style);
        }
    }

    private <T> void writeBody(Workbook workbook, Sheet sheet, List<ExcelField> fields, List<T> values) {
        CellStyle dateStyle = workbook.createCellStyle();
        dateStyle.setDataFormat(workbook.getCreationHelper().createDataFormat().getFormat(DATE_FORMAT));

        for (int rowIndex = 0; rowIndex < values.size(); rowIndex++) {
            Row row = sheet.createRow(rowIndex + 1);
            T value = values.get(rowIndex);
            for (int columnIndex = 0; columnIndex < fields.size(); columnIndex++) {
                ExcelField field = fields.get(columnIndex);
                ExcelCellConverter.toCellValue(row.createCell(columnIndex), field.readFrom(value), dateStyle);
            }
        }
    }

    private void autoSize(Sheet sheet, int columnCount) {
        for (int i = 0; i < columnCount; i++) {
            sheet.autoSizeColumn(i);
        }
    }
}
