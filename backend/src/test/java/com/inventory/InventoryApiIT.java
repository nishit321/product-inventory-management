package com.inventory;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import com.inventory.support.TestWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Exercises the whole API against a real PostgreSQL database. */
@SpringBootTest
@AutoConfigureMockMvc
class InventoryApiIT {

    @TestConfiguration(proxyBeanMethods = false)
    static class Config {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:18.7-alpine");
        }

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2025-01-31T10:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void clearProducts() {
        jdbc.execute("TRUNCATE product");
    }

    private ResultActions upload(String filename, byte[] content) throws Exception {
        return mvc.perform(multipart("/api/products/import")
                .file(new MockMultipartFile("file", filename, null, content)));
    }

    private void importThreeProducts() throws Exception {
        upload("products.xlsx", TestWorkbook.withHeaders()
                .row("B-1", "banana", "Food", "2025-01-01", 2.50, 10)
                .row("A-1", "Apple", "Food", "2025-01-21", 1.25, 4)
                .row("C-1", "Cherry", "Food", "2025-01-31", "=10/3", 0)
                .bytes())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.importedRows").value(3))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void listsProductsWithStockAge() throws Exception {
        importThreeProducts();

        mvc.perform(get("/api/products").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[*].productSku", contains("A-1", "B-1")))
                .andExpect(jsonPath("$.content[1].purchaseDate").value("2025-01-01"))
                .andExpect(jsonPath("$.content[1].stockAgeDays").value(30));
    }

    @Test
    void sortsAcrossAllPages() throws Exception {
        importThreeProducts();

        expectOrder("productName,asc", "A-1", "B-1", "C-1");
        expectOrder("stockAgeDays,asc", "C-1", "A-1", "B-1");
        expectOrder("stockAgeDays,desc", "B-1", "A-1", "C-1");
        expectOrder("unitPrice,desc", "C-1", "B-1", "A-1");
        expectOrder("quantity,asc", "C-1", "A-1", "B-1");
        expectOrder("purchaseDate,asc", "B-1", "A-1", "C-1");
        expectOrder("category,asc", "B-1", "A-1", "C-1");

        mvc.perform(get("/api/products").param("sort", "id"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("Cannot sort by 'id'")));
    }

    private void expectOrder(String sort, String... skus) throws Exception {
        mvc.perform(get("/api/products").param("sort", sort))
                .andExpect(jsonPath("$.content[*].productSku", contains(skus)));
    }

    @Test
    void filtersInTheDatabase() throws Exception {
        importThreeProducts();
        upload("more.xlsx", TestWorkbook.withHeaders()
                .row("T_1", "Tape 100%", "Office", "2025-01-10", 5, 1).bytes())
                .andExpect(status().isOk());

        expectMatches("search=BANANA", "B-1");
        expectMatches("search= a-1 ", "A-1");
        expectMatches("search=_", "T_1");
        expectMatches("search=0%", "T_1");
        expectMatches("category=Office", "T_1");
        expectMatches("purchasedFrom=2025-01-10&purchasedTo=2025-01-21", "A-1", "T_1");
        expectMatches("minPrice=2.5&maxPrice=3.33", "B-1", "C-1");
        expectMatches("category=Food&minPrice=2&search=ch", "C-1");
        expectMatches("search=&category=&purchasedFrom=&minPrice=", "A-1", "B-1", "C-1", "T_1");

        mvc.perform(get("/api/products?category=Food&size=2&page=1&sort=productSku,desc"))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[*].productSku", contains("A-1")));
        mvc.perform(get("/api/products?search=nothing"))
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/products/categories"))
                .andExpect(jsonPath("$", contains("Food", "Office")));
    }

    private void expectMatches(String query, String... skus) throws Exception {
        mvc.perform(get("/api/products?" + query))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].productSku", contains(skus)));
    }

    @Test
    void rejectsInvalidFilters() throws Exception {
        expectInvalidFilter("purchasedFrom=2025-02-01&purchasedTo=2025-01-01",
                "The start date cannot be after the end date.");
        expectInvalidFilter("minPrice=2&maxPrice=1", "The minimum price cannot be higher than the maximum price.");
        expectInvalidFilter("minPrice=abc", "Invalid value for 'minPrice'.");
    }

    private void expectInvalidFilter(String query, String detail) throws Exception {
        mvc.perform(get("/api/products?" + query))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(detail));
    }

    @Test
    void summarizesAllProducts() throws Exception {
        mvc.perform(get("/api/products/summary"))
                .andExpect(jsonPath("$.totalProducts").value(0))
                .andExpect(jsonPath("$.totalInventoryValue").value(0))
                .andExpect(jsonPath("$.averageStockAgeDays").value(0));

        importThreeProducts();

        mvc.perform(get("/api/products/summary"))
                .andExpect(jsonPath("$.totalProducts").value(3))
                .andExpect(jsonPath("$.totalInventoryValue").value(30.00))
                .andExpect(jsonPath("$.averageStockAgeDays").value(13.3));
    }

    @Test
    void importsValidRowsAndReportsTheRest() throws Exception {
        importThreeProducts();

        upload("products.XLSX", TestWorkbook.withHeaders()
                .row("A-1", "Apple", "Food", "2025-01-22", 1, 1)
                .row("A-1", "Apple", "Food", "2025-01-21", 1, 1)
                .row("D-1", "Date", "Food", "2025-01-05", 1, 1)
                .row("D-1", "Date again", "Food", "2025-01-05", 1, 1)
                .row("E-1", "Egg", "Food", "2025-01-05", "=1/0", 1)
                .row("F-1", null, "Food", "2025-01-05", 1, 1.5)
                .bytes())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRows").value(6))
                .andExpect(jsonPath("$.importedRows").value(2))
                .andExpect(jsonPath("$.failedRows").value(4))
                .andExpect(jsonPath("$.errors", hasSize(5)))
                .andExpect(jsonPath("$.errors[*].row", contains(3, 5, 6, 7, 7)))
                .andExpect(jsonPath("$.errors[*].type",
                        contains("DUPLICATE", "DUPLICATE", "FORMULA", "VALIDATION", "VALIDATION")))
                .andExpect(jsonPath("$.errors[0].message", containsString("already exists in the inventory")))
                .andExpect(jsonPath("$.errors[1].message", containsString("already used in row 4")));

        mvc.perform(get("/api/products/summary")).andExpect(jsonPath("$.totalProducts").value(5));
    }

    @Test
    void rejectsUnusableUploads() throws Exception {
        expectRejected("products.csv", "a,b".getBytes(), "Only Excel files");
        expectRejected("products.xlsx", new byte[0], "The file is empty");
        expectRejected("products.xlsx", "text".getBytes(), "could not be read");

        mvc.perform(multipart("/api/products/import")).andExpect(status().isBadRequest());
    }

    private void expectRejected(String filename, byte[] content, String detail) throws Exception {
        upload(filename, content)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString(detail)));
    }
}
