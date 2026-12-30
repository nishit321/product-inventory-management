package com.inventory.productimport.excel;

import java.util.Map;

/** @param number row number as shown in Excel (starts at 1) */
public record SheetRow(int number, Map<ProductColumn, CellContent> cells) {

    public CellContent cell(ProductColumn column) {
        return cells.get(column);
    }

    boolean isBlank() {
        return cells.values().stream().allMatch(CellContent::isBlank);
    }
}
