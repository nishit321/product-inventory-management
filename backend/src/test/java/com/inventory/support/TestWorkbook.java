package com.inventory.support;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Builds .xlsx files. Strings starting with "=" become formulas; null leaves the cell empty. */
public final class TestWorkbook {

    private final XSSFWorkbook workbook = new XSSFWorkbook();
    private final XSSFSheet sheet = workbook.createSheet();
    private int nextRow;

    public static TestWorkbook withHeaders() {
        return new TestWorkbook()
                .row("Product SKU", "Product Name", "Category", "Purchase Date", "Unit Price", "Quantity");
    }

    public TestWorkbook row(Object... values) {
        Row row = sheet.createRow(nextRow++);
        for (int i = 0; i < values.length; i++) {
            if (values[i] != null) {
                write(row.createCell(i), values[i]);
            }
        }
        return this;
    }

    private void write(Cell cell, Object value) {
        switch (value) {
            case String text when text.startsWith("=") -> cell.setCellFormula(text.substring(1));
            case String text -> cell.setCellValue(text);
            case Number number -> cell.setCellValue(number.doubleValue());
            case LocalDate date -> {
                cell.setCellValue(date);
                format(cell, "yyyy-mm-dd");
            }
            default -> throw new IllegalArgumentException("Unsupported value: " + value);
        }
    }

    /** Applies a number format to a cell of the last row. */
    public TestWorkbook format(int column, String format) {
        format(sheet.getRow(nextRow - 1).getCell(column), format);
        return this;
    }

    private void format(Cell cell, String format) {
        CellStyle style = workbook.createCellStyle();
        style.setDataFormat(workbook.createDataFormat().getFormat(format));
        cell.setCellStyle(style);
    }

    public byte[] bytes() {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    public InputStream stream() {
        return new ByteArrayInputStream(bytes());
    }
}
