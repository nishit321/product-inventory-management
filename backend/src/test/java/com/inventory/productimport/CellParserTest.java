package com.inventory.productimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import com.inventory.productimport.config.ImportProperties;
import com.inventory.productimport.excel.CellContent;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CellParserTest {

    private final CellParser parser = new CellParser(
            new ImportProperties(10, List.of("uuuu-MM-dd", "uuuu/MM/dd", "d-MMM-uuuu")),
            Clock.fixed(Instant.parse("2025-06-15T12:00:00Z"), ZoneOffset.UTC));

    private static CellContent text(String value) {
        return new CellContent.Text(value);
    }

    private static CellContent number(String value) {
        return new CellContent.Numeric(new BigDecimal(value), value);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2025-01-05", "2025/01/05", "5-Jan-2025", "05-JAN-2025"})
    void parsesAcceptedDateFormats(String value) {
        assertThat(parser.pastOrPresentDate(text(value))).isEqualTo(LocalDate.of(2025, 1, 5));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2025-02-30", "05/01/2025", "yesterday"})
    void rejectsOtherDates(String value) {
        assertInvalid(() -> parser.pastOrPresentDate(text(value)), "Must be a valid date");
    }

    @Test
    void acceptsTodayButNotTomorrow() {
        assertThat(parser.pastOrPresentDate(text("2025-06-15"))).isEqualTo("2025-06-15");
        assertInvalid(() -> parser.pastOrPresentDate(text("2025-06-16")), "Cannot be in the future");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"$1,234.50 | 1234.50", "10 | 10.00", "0.335 | 0.34"})
    void parsesPrices(String value, String expected) {
        assertThat(parser.price(text(value))).isEqualTo(expected);
    }

    @Test
    void rejectsInvalidPrices() {
        assertInvalid(() -> parser.price(text("abc")), "Must be a number");
        assertInvalid(() -> parser.price(text("1,23")), "Must be a number");
        assertInvalid(() -> parser.price(number("-0.01")), "Cannot be negative");
        assertInvalid(() -> parser.price(number("9999999999999.999")), "Is too large");
        assertInvalid(() -> parser.price(new CellContent.Blank()), "Is required");
    }

    @Test
    void acceptsOnlyWholeQuantities() {
        assertThat(parser.wholeNumber(number("12.0"))).isEqualTo(12);
        assertThat(parser.wholeNumber(number("0"))).isZero();
        assertInvalid(() -> parser.wholeNumber(number("1.5")), "Must be a whole number");
        assertInvalid(() -> parser.wholeNumber(number("2147483648")), "Is too large");
    }

    @Test
    void limitsTextLength() {
        assertThat(parser.text(number("42"), 5)).isEqualTo("42");
        assertInvalid(() -> parser.text(text("abcdef"), 5), "Must be at most 5 characters");
    }

    @Test
    void reportsFormulaFailuresAsFormulaErrors() {
        assertThatThrownBy(() -> parser.price(new CellContent.Failure("broken")))
                .isInstanceOfSatisfying(InvalidCellException.class,
                        ex -> assertThat(ex.type()).isEqualTo(ImportError.Type.FORMULA))
                .hasMessage("broken");
    }

    private static void assertInvalid(ThrowingCallable call, String message) {
        assertThatThrownBy(call).isInstanceOf(InvalidCellException.class).hasMessageContaining(message);
    }
}
