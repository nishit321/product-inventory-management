package com.inventory.productimport.config;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.import")
public record ImportProperties(@Positive int maxRows, @NotEmpty List<String> dateFormats) {
}
