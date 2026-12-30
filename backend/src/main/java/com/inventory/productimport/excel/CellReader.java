package com.inventory.productimport.excel;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.Locale;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.CellValue;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FormulaError;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Converts the cells of one workbook, evaluating formulas. Not thread-safe. */
class CellReader {

    private static final Logger log = LoggerFactory.getLogger(CellReader.class);

    /** Excel keeps 15 significant digits; rounding to that removes binary floating-point noise. */
    private static final MathContext EXCEL_PRECISION = new MathContext(15);

    private final FormulaEvaluator evaluator;
    private final boolean date1904;
    private final DataFormatter formatter = new DataFormatter(Locale.US);

    CellReader(XSSFWorkbook workbook) {
        this.evaluator = workbook.getCreationHelper().createFormulaEvaluator();
        this.date1904 = workbook.isDate1904();
    }

    CellContent read(Cell cell) {
        if (cell == null) {
            return new CellContent.Blank();
        }
        return cell.getCellType() == CellType.FORMULA ? evaluate(cell) : readConstant(cell);
    }

    private CellContent readConstant(Cell cell) {
        return switch (cell.getCellType()) {
            case STRING -> text(cell.getStringCellValue());
            case NUMERIC -> number(cell, cell.getNumericCellValue());
            case BOOLEAN -> text(String.valueOf(cell.getBooleanCellValue()));
            case ERROR -> excelError(cell.getErrorCellValue());
            default -> new CellContent.Blank();
        };
    }

    private CellContent evaluate(Cell cell) {
        CellValue result;
        try {
            result = evaluator.evaluate(cell);
        } catch (RuntimeException ex) {
            // For example an unsupported function or a link to another workbook.
            log.debug("Formula in {} could not be evaluated", cell.getAddress(), ex);
            return new CellContent.Failure("Formula could not be evaluated: =" + cell.getCellFormula());
        }
        return switch (result.getCellType()) {
            case STRING -> text(result.getStringValue());
            case NUMERIC -> number(cell, result.getNumberValue());
            case BOOLEAN -> text(String.valueOf(result.getBooleanValue()));
            case ERROR -> excelError(result.getErrorValue());
            default -> new CellContent.Blank();
        };
    }

    private static CellContent text(String value) {
        String stripped = value.strip();
        return stripped.isEmpty() ? new CellContent.Blank() : new CellContent.Text(stripped);
    }

    private CellContent number(Cell cell, double value) {
        CellStyle style = cell.getCellStyle();
        int formatIndex = style.getDataFormat();
        String format = style.getDataFormatString();

        if (DateUtil.isValidExcelDate(value) && DateUtil.isADateFormat(formatIndex, format)) {
            LocalDate date = DateUtil.getLocalDateTime(value, date1904).toLocalDate();
            return new CellContent.Date(date, formatter.formatRawCellContents(value, formatIndex, format, date1904));
        }
        BigDecimal number = BigDecimal.valueOf(value).round(EXCEL_PRECISION);
        // "General" would show long numbers in scientific notation, which would corrupt numeric SKUs.
        String displayText = format == null || format.equalsIgnoreCase("General")
                ? number.stripTrailingZeros().toPlainString()
                : formatter.formatRawCellContents(value, formatIndex, format, date1904).strip();
        return new CellContent.Numeric(number, displayText);
    }

    private static CellContent excelError(byte code) {
        FormulaError error = FormulaError.forInt(code);
        return new CellContent.Failure(error == FormulaError.CIRCULAR_REF
                ? "Formula refers to itself (circular reference)"
                : "Cell contains the Excel error " + error.getString());
    }
}
