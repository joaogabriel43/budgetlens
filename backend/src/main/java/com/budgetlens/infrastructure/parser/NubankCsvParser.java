package com.budgetlens.infrastructure.parser;

import com.budgetlens.application.dto.TransactionDTO;
import com.budgetlens.domain.model.Transaction;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Parser para extratos CSV do Nubank.
 *
 * Formato esperado (cabeçalho obrigatório):
 * date,title,amount
 * 2024-01-15,iFood,-45.90
 *
 * Regras:
 * - amount negativo = débito
 * - amount positivo = crédito
 * - Separador decimal: ponto (US format)
 */
@Component
public class NubankCsvParser implements StatementParser {

    private static final Logger log = LoggerFactory.getLogger(NubankCsvParser.class);

    private static final String EXPECTED_HEADER = "date,title,amount";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public boolean supports(MultipartFile file) {
        if (file == null || file.isEmpty()) return false;
        try {
            byte[] bytes = file.getBytes();
            String firstLine = extractFirstLine(bytes);
            return firstLine.toLowerCase().startsWith(EXPECTED_HEADER);
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public List<TransactionDTO> parse(MultipartFile file) {
        List<TransactionDTO> transactions = new ArrayList<>();
        Charset charset = detectCharset(file);

        try (var reader = new InputStreamReader(file.getInputStream(), charset);
             var csvParser = CSVFormat.DEFAULT
                     .builder()
                     .setHeader("date", "title", "amount")
                     .setSkipHeaderRecord(true)
                     .setIgnoreEmptyLines(true)
                     .setTrim(true)
                     .build()
                     .parse(reader)) {

            for (CSVRecord record : csvParser) {
                var dto = parseRecord(record, csvParser.getCurrentLineNumber());
                if (dto != null) {
                    transactions.add(dto);
                }
            }
        } catch (Exception e) {
            log.error("Erro ao parsear CSV do Nubank: {}", e.getMessage());
            throw new RuntimeException("Falha ao processar arquivo Nubank CSV", e);
        }

        log.info("NubankCsvParser: {} transações parseadas de '{}'", transactions.size(), file.getOriginalFilename());
        return transactions;
    }

    @Override
    public String getBankName() {
        return "Nubank";
    }

    private TransactionDTO parseRecord(CSVRecord record, long lineNumber) {
        try {
            if (record.size() < 3) {
                log.warn("Linha {} ignorada: colunas insuficientes ({})", lineNumber, record.size());
                return null;
            }

            String dateStr = record.get("date").trim();
            String title = record.get("title").trim();
            String amountStr = record.get("amount").trim();

            if (dateStr.isBlank() || title.isBlank() || amountStr.isBlank()) {
                log.warn("Linha {} ignorada: campos obrigatórios vazios", lineNumber);
                return null;
            }

            LocalDate date = LocalDate.parse(dateStr, DATE_FORMAT);
            BigDecimal amount = new BigDecimal(amountStr);
            Transaction.Type type = amount.compareTo(BigDecimal.ZERO) < 0
                    ? Transaction.Type.DEBIT
                    : Transaction.Type.CREDIT;

            // Nubank representa débitos com valor negativo — armazenar sempre positivo
            BigDecimal absoluteAmount = amount.abs();

            return new TransactionDTO(date, title, absoluteAmount, type, record.toString());

        } catch (DateTimeParseException e) {
            log.warn("Linha {} ignorada: data inválida — {}", lineNumber, e.getMessage());
        } catch (NumberFormatException e) {
            log.warn("Linha {} ignorada: valor monetário inválido — {}", lineNumber, e.getMessage());
        } catch (Exception e) {
            log.warn("Linha {} ignorada: erro inesperado — {}", lineNumber, e.getMessage());
        }
        return null;
    }

    private String extractFirstLine(byte[] bytes) {
        // Tenta UTF-8 primeiro
        String content = tryDecode(bytes, StandardCharsets.UTF_8);
        int newlineIdx = content.indexOf('\n');
        return newlineIdx > 0 ? content.substring(0, newlineIdx).trim() : content.trim();
    }

    private Charset detectCharset(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            String utf8 = new String(bytes, StandardCharsets.UTF_8);
            if (!utf8.contains("\uFFFD")) return StandardCharsets.UTF_8;
        } catch (Exception ignored) {}
        return StandardCharsets.ISO_8859_1;
    }

    private String tryDecode(byte[] bytes, Charset charset) {
        return new String(bytes, charset);
    }
}
