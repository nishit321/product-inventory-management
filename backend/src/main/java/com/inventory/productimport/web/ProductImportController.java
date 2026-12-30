package com.inventory.productimport.web;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

import com.inventory.common.error.BadRequestException;
import com.inventory.productimport.ImportResult;
import com.inventory.productimport.ProductImportService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
class ProductImportController {

    private static final String EXTENSION = ".xlsx";

    private final ProductImportService importService;

    ProductImportController(ProductImportService importService) {
        this.importService = importService;
    }

    @PostMapping(path = "/api/products/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ImportResult importProducts(@RequestParam("file") MultipartFile file) throws IOException {
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase(Locale.ROOT).endsWith(EXTENSION)) {
            throw new BadRequestException("Only Excel files with the .xlsx extension are supported.");
        }
        if (file.isEmpty()) {
            throw new BadRequestException("The file is empty.");
        }
        try (InputStream input = file.getInputStream()) {
            return importService.importFile(input);
        }
    }
}
