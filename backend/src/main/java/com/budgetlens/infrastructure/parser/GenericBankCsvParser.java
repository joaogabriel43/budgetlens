package com.budgetlens.infrastructure.parser;

import com.budgetlens.application.dto.TransactionDTO;
import com.budgetlens.domain.model.Transaction;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Parser genérico de CSV — fallback para arquivos que não são reconhecidos por parsers específicos.
 *
 * Detecta automaticamente:
 * - Separador: vírgula (,) ou ponto-e-vírgula (;)
 * - Colunas: mapeamento por nome de cabeçalho (data/date, descrição/description/title, valor/amount)
 * - Charset: UTF-8 ou ISO-8859-1
 *
 * @Order mais alto = menor prioridade (sempre o último na cadeia)
 */
@Component
@Order(Integer.MAX_VALUE)
public class GenericBankCsvParser implements StatementParser {

    private static final Logger log = LoggerFactory.getLogger(GenericBankCsvParser.class);

    private static final Set<String> DATE_COLUMN_NAMES = Set.of("data", "date", "dt", "data lançamento", "data transação");
    private static final Set<String> DESC_COLUMN_NAMES = Set.of("descrição", "descricao", "description", "title", "histórico", "historico", "lançamento");
    private static final Set<String> AMOUNT_COLUMN_NAMES = Set.of("valor", "amount", "value", "quantia", "vlr");

    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy")
    );

    @Override
    public boolean supports(MultipartFile file) {
        if (file == null || file.isEmpty()) return false;
        String name = file.getOriginalFilename();
        // Aceita qualquer CSV como fallback
        return name != null && name.toLowerCase().endsWith(".csv");
    }

    @Override
    public List<TransactionDTO> parse(MultipartFile file) {
        List<TransactionDTO> transactions = new ArrayList<>();
        Charset charset = detectCharset(file);
        char separator = detectSeparator(file, charset);

        try (var reader = new InputStreamReader(file.getInputStream(), charset);
             var csvParser = CSVFormat.DEFAULT
                     .builder()
                     .setDelimiter(separator)
                     .setHeader()
                     .setSkipHeaderRecord(true)
                     .setIgnoreEmptyLines(true)
                     .setIgnoreHeaderCase(true)
                     .setTrim(true)
                     .build()
                     .parse(reader)) {

            String dateCol = findColumn(csvParser, DATE_COLUMN_NAMES);
            String descCol = findColumn(csvParser, DESC_COLUMN_NAMES);
            String amountCol = findColumn(csvParser, AMOUNT_COLUMN_NAMES);

            if (dateCol == null || descCol == null || amountCol == null) {
                log.warn("GenericBankCsvParser: não foi possível identificar colunas obrigatórias. Colunas encontradas: {}",
                        csvParser.getHeaderNames());
                return transactions;
            }

            for (CSVRecord record : csvParser) {
                var dto = parseRecord(record, dateCol, descCol, amountCol, csvParser.getCurrentLineNumber());
                if (dto != null) {
                    transactions.add(dto);
                }
            }
        } catch (Exception e) {
            log.error("GenericBankCsvParser: erro ao processar '{}': {}", file.getOriginalFilename(), e.getMessage());
            throw new RuntimeException("Falha ao processar arquivo CSV genérico", e);
        }

        log.info("GenericBankCsvParser: {} transações parseadas de '{}'", transactions.size(), file.getOriginalFilename());
        return transactions;
    }

    @Override
    public String getBankName() {
        return "Banco Genérico";
    }

    private TransactionDTO parseRecord(CSVRecord record, String dateCol, String descCol,
                                       String amountCol, long lineNumber) {
        try {
            String dateStr = record.get(dateCol).trim();
            String description = record.get(descCol).trim();
            String amountStr = record.get(amountCol).trim();

            if (dateStr.isBlank() || description.isBlank() || amountStr.isBlank()) {
                log.warn("Linha {} ignorada: campos obrigatórios vazios", lineNumber);
                return null;
            }

            LocalDate date = parseDate(dateStr);
            if (date == null) {
                log.warn("Linha {} ignorada: formato de data não reconhecido — '{}'", lineNumber, dateStr);
                return null;
            }

            BigDecimal amount = parseAmount(amountStr);
            Transaction.Type type = amount.compareTo(BigDecimal.ZERO) < 0
                    ? Transaction.Type.DEBIT
                    : Transaction.Type.CREDIT;

            return new TransactionDTO(date, description, amount.abs(), type, record.toString());

        } catch (Exception e) {
            log.warn("Linha {} ignorada: {}", lineNumber, e.getMessage());
            return null;
        }
    }

    /**
     * Trata formatos monetários brasileiros e americanos.
     * Exemplos: "1.234,56" → 1234.56 | "1234.56" → 1234.56 | "-45,90" → -45.90
     */
    BigDecimal parseAmount(String raw) {
        String cleaned = raw.trim()
                .replace("R$", "")
                .replace(" ", "");

        boolean hasComma = cleaned.contains(",");
        boolean hasDot = cleaned.contains(".");

        if (hasComma && hasDot) {
            // Formato BR: 1.234,56 — ponto é separador de milhar, vírgula é decimal
            cleaned = cleaned.replace(".", "").replace(",", ".");
        } else if (hasComma) {
            // Substituir vírgula por ponto (decimal BR)
            cleaned = cleaned.replace(",", ".");
        }
        // Se só tem ponto, já está no formato correto (US)

        return new BigDecimal(cleaned);
    }

    private LocalDate parseDate(String dateStr) {
        for (DateTimeFormatter fmt : DATE_FORMATTERS) {
            try {
                return LocalDate.parse(dateStr, fmt);
            } catch (Exception ignored) {}
        }
        return null;
    }

    private String findColumn(CSVParser parser, Set<String> candidates) {
        return parser.getHeaderNames().stream()
                .filter(h -> candidates.contains(h.toLowerCase().trim()))
                .findFirst()
                .orElse(null);
    }

    private char detectSeparator(MultipartFile file, Charset charset) {
        try {
            byte[] bytes = file.getBytes();
            String firstLine = new String(bytes, charset).lines().findFirst().orElse("");
            long commas = firstLine.chars().filter(c -> c == ',').count();
            long semicolons = firstLine.chars().filter(c -> c == ';').count();
            return semicolons > commas ? ';' : ',';
        } catch (Exception e) {
            return ',';
        }
    }

    private Charset detectCharset(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            String utf8 = new String(bytes, StandardCharsets.UTF_8);
            if (!utf8.contains("\uFFFD")) return StandardCharsets.UTF_8;
        } catch (Exception ignored) {}
        return StandardCharsets.ISO_8859_1;
    }
}
