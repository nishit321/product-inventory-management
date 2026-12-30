package com.inventory.productimport.excel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.inventory.common.error.BadRequestException;
import com.inventory.productimport.config.ImportProperties;
import com.inventory.support.TestWorkbook;
import org.junit.jupiter.api.Test;

class ExcelProductReaderTest {

    private final ExcelProductReader reader = new ExcelProductReader(new ImportProperties(3, List.of("uuuu-MM-dd")));

    private CellContent readCell(Object value, ProductColumn column) {
        Object[] values = {"S", "N", "C", "D", 1, 1};
        values[column.ordinal()] = value;
        return reader.read(TestWorkbook.withHeaders().row(values).stream()).getFirst().cell(column);
    }

    @Test
    void readsTypedCells() {
        assertThat(readCell("  Desk ", ProductColumn.PRODUCT_NAME)).isEqualTo(new CellContent.Text("Desk"));
        assertThat(readCell(null, ProductColumn.CATEGORY)).isEqualTo(new CellContent.Blank());
        assertThat(readCell(LocalDate.of(2025, 1, 31), ProductColumn.PURCHASE_DATE))
                .isEqualTo(new CellContent.Date(LocalDate.of(2025, 1, 31), "2025-01-31"));
    }

    @Test
    void keepsNumericSkusReadable() {
        assertThat(readCell(1234567890123L, ProductColumn.PRODUCT_SKU))
                .isInstanceOfSatisfying(CellContent.Numeric.class,
                        cell -> assertThat(cell.displayText()).isEqualTo("1234567890123"));

        TestWorkbook padded = TestWorkbook.withHeaders().row(42, "N", "C", "D", 1, 1).format(0, "00000");
        assertThat(reader.read(padded.stream()).getFirst().cell(ProductColumn.PRODUCT_SKU))
                .isInstanceOfSatisfying(CellContent.Numeric.class,
                        cell -> assertThat(cell.displayText()).isEqualTo("00042"));
    }

    @Test
    void evaluatesFormulas() {
        assertThat(readCell("=0.1+0.2", ProductColumn.UNIT_PRICE))
                .isInstanceOfSatisfying(CellContent.Numeric.class,
                        cell -> assertThat(cell.value()).isEqualByComparingTo(new BigDecimal("0.3")));
        assertThat(readCell("=\"SKU-\"&F2", ProductColumn.PRODUCT_SKU)).isEqualTo(new CellContent.Text("SKU-1"));
    }

    @Test
    void reportsBrokenFormulas() {
        assertThat(readCell("=1/0", ProductColumn.UNIT_PRICE))
                .isEqualTo(new CellContent.Failure("Cell contains the Excel error #DIV/0!"));
        assertThat(readCell("=E2+1", ProductColumn.UNIT_PRICE))
                .isEqualTo(new CellContent.Failure("Formula refers to itself (circular reference)"));
        assertThat(readCell("=NOSUCHFUNCTION(1)", ProductColumn.UNIT_PRICE)).isInstanceOf(CellContent.Failure.class);
    }

    @Test
    void acceptsReorderedHeadersWithDifferentCaseSpacingAndExtraColumns() {
        List<SheetRow> rows = reader.read(new TestWorkbook()
                .row()
                .row("Notes", "QUANTITY", " unit  price", "Purchase Date", "Category", "Product Name", "Product SKU")
                .row("x", 5, 2.5, "2025-01-01", "C", "N", "S")
                .stream());

        assertThat(rows).singleElement().satisfies(row -> {
            assertThat(row.number()).isEqualTo(3);
            assertThat(row.cell(ProductColumn.PRODUCT_SKU)).isEqualTo(new CellContent.Text("S"));
        });
    }

    @Test
    void skipsBlankRowsAndKeepsExcelRowNumbers() {
        List<SheetRow> rows = reader.read(TestWorkbook.withHeaders()
                .row("A", "N", "C", "D", 1, 1).row(" ").row("B", "N", "C", "D", 1, 1).stream());

        assertThat(rows).extracting(SheetRow::number).containsExactly(2, 4);
    }

    @Test
    void rejectsFilesWithTheWrongStructure() {
        assertRejected(new ByteArrayInputStream("not excel".getBytes()), "could not be read");
        assertRejected(new TestWorkbook().stream(), "is empty");
        assertRejected(TestWorkbook.withHeaders().stream(), "no data rows");
        assertRejected(new TestWorkbook().row("Product SKU", "Category").stream(),
                "Missing required columns: Product Name, Purchase Date, Unit Price, Quantity.");
        assertRejected(new TestWorkbook().row("Category", "category").stream(), "'Category' appears more than once");
        assertRejected(TestWorkbook.withHeaders().row("1").row("2").row("3").row("4").stream(), "more than 3 data rows");
    }

    private void assertRejected(java.io.InputStream input, String message) {
        assertThatThrownBy(() -> reader.read(input))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining(message);
    }
}
