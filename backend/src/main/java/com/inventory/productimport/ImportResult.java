package com.inventory.productimport;

import java.util.List;

public record ImportResult(int totalRows, int importedRows, int failedRows, List<ImportError> errors) {
}
