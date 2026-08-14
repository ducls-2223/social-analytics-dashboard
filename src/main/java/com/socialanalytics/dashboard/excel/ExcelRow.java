package com.socialanalytics.dashboard.excel;

public record ExcelRow<T>(int rowNumber, T value) {
}
