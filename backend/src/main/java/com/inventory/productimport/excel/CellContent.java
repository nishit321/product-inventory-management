package com.inventory.productimport.excel;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Value of a cell after formula evaluation, independent of Apache POI. */
public sealed interface CellContent {

    record Blank() implements CellContent {
    }

    record Text(String value) implements CellContent {
    }

    /** @param displayText the number as text, for columns that expect text (such as a numeric SKU) */
    record Numeric(BigDecimal value, String displayText) implements CellContent {
    }

    record Date(LocalDate value, String displayText) implements CellContent {
    }

    /** The cell holds an Excel error, or its formula could not be evaluated. */
    record Failure(String message) implements CellContent {
    }

    default boolean isBlank() {
        return this instanceof Blank;
    }
}
