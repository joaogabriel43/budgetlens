package com.budgetlens.infrastructure.parser;

import com.budgetlens.application.dto.TransactionDTO;
import com.budgetlens.domain.model.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("NubankCsvParser")
class NubankCsvParserTest {

    private NubankCsvParser parser;

    @BeforeEach
    void setUp() {
        parser = new NubankCsvParser();
    }

    @Test
    @DisplayName("Happy path — parseia CSV válido com 8 transações")
    void parse_validFile_returnsAllTransactions() throws IOException {
        var file = loadFile("nubank_test.csv");

        List<TransactionDTO> result = parser.parse(file);

        assertThat(result).hasSize(8);
        assertThat(parser.getBankName()).isEqualTo("Nubank");
    }

    @Test
    @DisplayName("Valor negativo → tipo DEBIT, amount positivo armazenado")
    void parse_negativeAmount_isDebit() throws IOException {
        var file = loadFile("nubank_test.csv");

        TransactionDTO first = parser.parse(file).get(0);

        assertThat(first.transactionType()).isEqualTo(Transaction.Type.DEBIT);
        assertThat(first.amount()).isEqualByComparingTo(new BigDecimal("45.90"));
        assertThat(first.amount()).isGreaterThan(BigDecimal.ZERO); // sempre positivo
    }

    @Test
    @DisplayName("Valor positivo → tipo CREDIT")
    void parse_positiveAmount_isCredit() throws IOException {
        var file = loadFile("nubank_test.csv");

        List<TransactionDTO> transactions = parser.parse(file);
        TransactionDTO salary = transactions.stream()
                .filter(t -> t.description().contains("Salário"))
                .findFirst()
                .orElseThrow();

        assertThat(salary.transactionType()).isEqualTo(Transaction.Type.CREDIT);
        assertThat(salary.amount()).isEqualByComparingTo(new BigDecimal("5000.00"));
    }

    @Test
    @DisplayName("Linhas inválidas são ignoradas sem lançar exceção")
    void parse_fileWithInvalidLines_skipsInvalidAndReturnsValid() throws IOException {
        var file = loadFile("nubank_invalid_lines.csv");

        List<TransactionDTO> result = parser.parse(file);

        // Das 5 linhas de dados: linha sem data, sem descrição e com valor inválido são ignoradas
        // Restam: 2024-01-10 iFood e 2024-01-13 Uber
        assertThat(result).hasSize(2);
        assertThat(result).allMatch(t -> t.date() != null);
        assertThat(result).allMatch(t -> !t.description().isBlank());
    }

    @Test
    @DisplayName("Arquivo vazio (só cabeçalho) retorna lista vazia")
    void parse_emptyFile_returnsEmptyList() throws IOException {
        var file = loadFile("nubank_empty.csv");

        List<TransactionDTO> result = parser.parse(file);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("supports() retorna true para CSV com cabeçalho Nubank")
    void supports_nubankHeader_returnsTrue() throws IOException {
        var file = loadFile("nubank_test.csv");
        assertThat(parser.supports(file)).isTrue();
    }

    @Test
    @DisplayName("supports() retorna false para CSV com separador ponto-e-vírgula (genérico)")
    void supports_semicolonCsv_returnsFalse() throws IOException {
        var file = loadFile("generic_semicolon_test.csv");
        assertThat(parser.supports(file)).isFalse();
    }

    @Test
    @DisplayName("supports() retorna false para arquivo nulo")
    void supports_nullFile_returnsFalse() {
        assertThat(parser.supports(null)).isFalse();
    }

    @Test
    @DisplayName("Data é parseada corretamente no formato yyyy-MM-dd")
    void parse_dateFormat_isCorrect() throws IOException {
        var file = loadFile("nubank_test.csv");

        TransactionDTO first = parser.parse(file).get(0);

        assertThat(first.date()).isEqualTo(LocalDate.of(2024, 1, 10));
    }

    // ─── Helpers ────────────────────────────────────────────────────────────

    private MockMultipartFile loadFile(String filename) throws IOException {
        Path path = Path.of("src/test/resources/extratos/" + filename);
        byte[] bytes = Files.readAllBytes(path);
        return new MockMultipartFile("file", filename, "text/csv", bytes);
    }
}
