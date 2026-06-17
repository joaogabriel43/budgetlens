package com.budgetlens.infrastructure.parser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("GenericBankCsvParser — parseAmount")
class GenericBankCsvParserTest {

    private GenericBankCsvParser parser;

    @BeforeEach
    void setUp() {
        parser = new GenericBankCsvParser();
    }

    @ParameterizedTest(name = "'{0}' → {1}")
    @CsvSource({
        "'1234.56',  '1234.56'",
        "'1234,56',  '1234.56'",
        "'1.234,56', '1234.56'",
        "'-45,90',   '-45.90'",
        "'-45.90',   '-45.90'",
        "'5.000,00', '5000.00'",
        "'R$ 89,70', '89.70'",
    })
    @DisplayName("parseAmount trata corretamente formatos BR e US")
    void parseAmount_variousFormats(String input, String expected) {
        BigDecimal result = parser.parseAmount(input.trim());
        assertThat(result).isEqualByComparingTo(new BigDecimal(expected.trim()));
    }
}
