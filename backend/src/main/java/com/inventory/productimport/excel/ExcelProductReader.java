package com.inventory.productimport.excel;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import com.inventory.common.error.BadRequestException;
import com.inventory.productimport.config.ImportProperties;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

/** Reads the first sheet of an .xlsx workbook and checks its structure. Cell values are not validated here. */
@Component
public class ExcelProductReader {

    private final int maxRows;

    ExcelProductReader(ImportProperties properties) {
        this.maxRows = properties.maxRows();
    }

    /** @throws BadRequestException if the file is not a workbook with the expected columns and some data */
    public List<SheetRow> read(InputStream input) {
        try (XSSFWorkbook workbook = open(input)) {
            CellReader cellReader = new CellReader(workbook);
            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = findHeaderRow(sheet, cellReader);
            return readRows(sheet, headerRow.getRowNum(), mapColumns(headerRow, cellReader), cellReader);
        } catch (IOException ex) {
            throw unreadable(ex);
        }
    }

    private static XSSFWorkbook open(InputStream input) {
        try {
            return new XSSFWorkbook(input);
        } catch (IOException | RuntimeException ex) {
            // POI reports corrupt, encrypted and non-Excel content with many unrelated exception types.
            throw unreadable(ex);
        }
    }

    private static BadRequestException unreadable(Exception cause) {
        return new BadRequestException(
                "The file could not be read. Make sure it is a valid .xlsx file without a password.", cause);
    }

    private static Row findHeaderRow(Sheet sheet, CellReader cellReader) {
        for (Row row : sheet) {
            for (Cell cell : row) {
                if (!cellReader.read(cell).isBlank()) {
                    return row;
                }
            }
        }
        throw new BadRequestException("The first sheet of the file is empty.");
    }

    private static Map<ProductColumn, Integer> mapColumns(Row headerRow, CellReader cellReader) {
        Map<String, ProductColumn> columnsByHeader = Arrays.stream(ProductColumn.values())
                .collect(Collectors.toMap(column -> normalize(column.header()), column -> column));
        Map<ProductColumn, Integer> indexes = new EnumMap<>(ProductColumn.class);

        for (Cell cell : headerRow) {
            if (cellReader.read(cell) instanceof CellContent.Text(String header)) {
                ProductColumn column = columnsByHeader.get(normalize(header));
                if (column != null && indexes.put(column, cell.getColumnIndex()) != null) {
                    throw new BadRequestException("The column '%s' appears more than once.".formatted(column.header()));
                }
            }
        }

        String missing = Arrays.stream(ProductColumn.values())
                .filter(column -> !indexes.containsKey(column))
                .map(ProductColumn::header)
                .collect(Collectors.joining(", "));
        if (!missing.isEmpty()) {
            throw new BadRequestException("Missing required columns: %s.".formatted(missing));
        }
        return indexes;
    }

    private static String normalize(String header) {
        return header.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private List<SheetRow> readRows(
            Sheet sheet, int headerIndex, Map<ProductColumn, Integer> columnIndexes, CellReader cellReader) {
        List<SheetRow> rows = new ArrayList<>();
        for (Row row : sheet) {
            if (row.getRowNum() <= headerIndex) {
                continue;
            }
            Map<ProductColumn, CellContent> cells = new EnumMap<>(ProductColumn.class);
            columnIndexes.forEach((column, index) -> cells.put(column, cellReader.read(row.getCell(index))));

            SheetRow sheetRow = new SheetRow(row.getRowNum() + 1, cells);
            if (sheetRow.isBlank()) {
                continue;
            }
            if (rows.size() == maxRows) {
                throw new BadRequestException("The file has more than %,d data rows.".formatted(maxRows));
            }
            rows.add(sheetRow);
        }
        if (rows.isEmpty()) {
            throw new BadRequestException("The file has no data rows below the header.");
        }
        return rows;
    }
}
