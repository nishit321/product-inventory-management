package com.inventory.productimport;

/**
 * Why a row was not imported.
 *
 * @param row    row number as shown in Excel
 * @param column header of the affected column or columns
 */
public record ImportError(int row, String column, Type type, String message) {

    public enum Type { VALIDATION, FORMULA, DUPLICATE }
}
