package com.inventory.productimport;

/** A single cell is unusable. Always turned into an {@link ImportError}. */
class InvalidCellException extends RuntimeException {

    private final ImportError.Type type;

    InvalidCellException(ImportError.Type type, String message) {
        super(message);
        this.type = type;
    }

    ImportError.Type type() {
        return type;
    }
}
