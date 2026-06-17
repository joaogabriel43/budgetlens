package com.budgetlens.infrastructure.parser;

import com.budgetlens.application.exception.ParserNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ParserFactory")
class ParserFactoryTest {

    private ParserFactory factory;

    @BeforeEach
    void setUp() {
        // Ordem correta: específico primeiro, genérico por último
        factory = new ParserFactory(List.of(
                new NubankCsvParser(),
                new GenericBankCsvParser()
        ));
    }

    @Test
    @DisplayName("Arquivo Nubank → seleciona NubankCsvParser")
    void getParser_nubankFile_returnsNubankParser() throws IOException {
        var file = loadFile("nubank_test.csv");

        StatementParser parser = factory.getParser(file);

        assertThat(parser).isInstanceOf(NubankCsvParser.class);
        assertThat(parser.getBankName()).isEqualTo("Nubank");
    }

    @Test
    @DisplayName("CSV genérico (ponto-e-vírgula) → seleciona GenericBankCsvParser")
    void getParser_genericCsvFile_returnsGenericParser() throws IOException {
        var file = loadFile("generic_semicolon_test.csv");

        StatementParser parser = factory.getParser(file);

        assertThat(parser).isInstanceOf(GenericBankCsvParser.class);
    }

    @Test
    @DisplayName("Arquivo .txt → lança ParserNotFoundException")
    void getParser_txtFile_throwsParserNotFoundException() {
        var file = new MockMultipartFile("file", "extrato.txt", "text/plain",
                "algum conteudo".getBytes());

        assertThatThrownBy(() -> factory.getParser(file))
                .isInstanceOf(ParserNotFoundException.class)
                .hasMessageContaining("extrato.txt");
    }

    @Test
    @DisplayName("Arquivo vazio → lança ParserNotFoundException")
    void getParser_emptyFile_throwsParserNotFoundException() {
        var file = new MockMultipartFile("file", "vazio.csv", "text/csv", new byte[0]);

        assertThatThrownBy(() -> factory.getParser(file))
                .isInstanceOf(ParserNotFoundException.class);
    }

    // ─── Helpers ────────────────────────────────────────────────────────────

    private MockMultipartFile loadFile(String filename) throws IOException {
        Path path = Path.of("src/test/resources/extratos/" + filename);
        byte[] bytes = Files.readAllBytes(path);
        return new MockMultipartFile("file", filename, "text/csv", bytes);
    }
}
