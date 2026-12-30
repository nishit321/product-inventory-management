package com.inventory.productimport;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import com.inventory.product.Product;
import com.inventory.productimport.config.ImportProperties;
import com.inventory.productimport.excel.CellContent;
import org.springframework.stereotype.Component;

/** Converts cell contents to typed values and applies the validation rule of each type. */
@Component
class CellParser {

    /** Plain or comma-grouped number with an optional dollar sign, such as 1234.5 or $1,234.50. */
    private static final Pattern NUMBER_TEXT = Pattern.compile("-?\\$?(\\d+|\\d{1,3}(,\\d{3})+)(\\.\\d+)?");

    private static final BigDecimal PRICE_LIMIT = BigDecimal.TEN.pow(Product.PRICE_PRECISION - Product.PRICE_SCALE);

    private final List<DateTimeFormatter> dateFormatters;
    private final String dateFormatHint;
    private final Clock clock;

    CellParser(ImportProperties properties, Clock clock) {
        this.dateFormatters = properties.dateFormats().stream().map(CellParser::strictFormatter).toList();
        this.dateFormatHint = String.join(", ", properties.dateFormats()).replace('u', 'y');
        this.clock = clock;
    }

    String text(CellContent content, int maxLength) {
        String value = switch (content) {
            case CellContent.Text(String text) -> text;
            case CellContent.Numeric(_, String displayText) -> displayText;
            case CellContent.Date(_, String displayText) -> displayText;
            case CellContent.Blank _, CellContent.Failure _ -> throw unusable(content);
        };
        if (value.length() > maxLength) {
            throw invalid("Must be at most %d characters".formatted(maxLength));
        }
        return value;
    }

    LocalDate pastOrPresentDate(CellContent content) {
        LocalDate date = switch (content) {
            case CellContent.Date(LocalDate value, _) -> value;
            case CellContent.Text(String text) -> parseDate(text).orElseThrow(this::invalidDate);
            case CellContent.Numeric _ -> throw invalidDate();
            case CellContent.Blank _, CellContent.Failure _ -> throw unusable(content);
        };
        if (date.isAfter(LocalDate.now(clock))) {
            throw invalid("Cannot be in the future");
        }
        return date;
    }

    /** Rounds to cents, because a formula can return more decimals than a currency has. */
    BigDecimal price(CellContent content) {
        BigDecimal price = nonNegativeNumber(content).setScale(Product.PRICE_SCALE, RoundingMode.HALF_UP);
        if (price.compareTo(PRICE_LIMIT) >= 0) {
            throw invalid("Is too large");
        }
        return price;
    }

    int wholeNumber(CellContent content) {
        BigDecimal number = nonNegativeNumber(content);
        if (number.stripTrailingZeros().scale() > 0) {
            throw invalid("Must be a whole number");
        }
        if (number.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0) {
            throw invalid("Is too large");
        }
        return number.intValueExact();
    }

    private static BigDecimal nonNegativeNumber(CellContent content) {
        BigDecimal number = switch (content) {
            case CellContent.Numeric(BigDecimal value, _) -> value;
            case CellContent.Text(String text) when NUMBER_TEXT.matcher(text).matches() ->
                    new BigDecimal(text.replaceAll("[$,]", ""));
            case CellContent.Text _, CellContent.Date _ -> throw invalid("Must be a number");
            case CellContent.Blank _, CellContent.Failure _ -> throw unusable(content);
        };
        if (number.signum() < 0) {
            throw invalid("Cannot be negative");
        }
        return number;
    }

    private Optional<LocalDate> parseDate(String text) {
        for (DateTimeFormatter formatter : dateFormatters) {
            try {
                return Optional.of(LocalDate.parse(text, formatter));
            } catch (DateTimeParseException _) {
                // Try the next accepted format.
            }
        }
        return Optional.empty();
    }

    /** Strict resolution rejects impossible dates such as 2025-02-30. */
    private static DateTimeFormatter strictFormatter(String pattern) {
        return new DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern(pattern.strip())
                .toFormatter(Locale.ENGLISH)
                .withResolverStyle(ResolverStyle.STRICT);
    }

    private InvalidCellException invalidDate() {
        return invalid("Must be a valid date. Accepted formats: " + dateFormatHint);
    }

    private static InvalidCellException unusable(CellContent content) {
        return content instanceof CellContent.Failure(String message)
                ? new InvalidCellException(ImportError.Type.FORMULA, message)
                : invalid("Is required");
    }

    private static InvalidCellException invalid(String message) {
        return new InvalidCellException(ImportError.Type.VALIDATION, message);
    }
}
