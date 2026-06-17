package com.budgetlens.application.service;

import com.budgetlens.application.dto.StatementUploadResponse;
import com.budgetlens.application.dto.TransactionDTO;
import com.budgetlens.application.exception.InvalidFileException;
import com.budgetlens.domain.model.Statement;
import com.budgetlens.domain.port.StatementRepository;
import com.budgetlens.infrastructure.parser.ParserFactory;
import com.budgetlens.infrastructure.parser.StatementParser;
import com.budgetlens.infrastructure.persistence.entity.TransactionEntity;
import com.budgetlens.infrastructure.persistence.jpa.TransactionJpaRepository;
import com.budgetlens.infrastructure.persistence.mapper.TransactionMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável por receber um arquivo de extrato, detectar o parser correto,
 * salvar o Statement e as Transactions brutas no banco.
 *
 * Fluxo:
 * 1. Validar arquivo (não vazio, extensão .csv, máx 500 linhas)
 * 2. Detectar parser via ParserFactory
 * 3. Parsear → List<TransactionDTO>
 * 4. Persistir Statement (status PENDING)
 * 5. Persistir Transactions
 * 6. Retornar StatementUploadResponse
 */
@Service
public class StatementParserService {

    private static final Logger log = LoggerFactory.getLogger(StatementParserService.class);
    private static final int MAX_TRANSACTIONS = 500;

    private final ParserFactory parserFactory;
    private final StatementRepository statementRepository;
    private final TransactionJpaRepository transactionJpaRepository;

    public StatementParserService(ParserFactory parserFactory,
                                  StatementRepository statementRepository,
                                  TransactionJpaRepository transactionJpaRepository) {
        this.parserFactory = parserFactory;
        this.statementRepository = statementRepository;
        this.transactionJpaRepository = transactionJpaRepository;
    }

    @Transactional
    public StatementUploadResponse upload(MultipartFile file, UUID userId) {
        validateFile(file);

        StatementParser parser = parserFactory.getParser(file);
        List<TransactionDTO> transactions = parser.parse(file);

        if (transactions.size() > MAX_TRANSACTIONS) {
            throw new InvalidFileException(
                    "O arquivo contém " + transactions.size() + " transações, mas o limite é " + MAX_TRANSACTIONS + ".");
        }

        if (transactions.isEmpty()) {
            throw new InvalidFileException("O arquivo não contém transações válidas.");
        }

        // Determina o período do extrato a partir das datas das transações
        LocalDate periodStart = transactions.stream()
                .map(TransactionDTO::date)
                .min(Comparator.naturalOrder())
                .orElse(null);

        LocalDate periodEnd = transactions.stream()
                .map(TransactionDTO::date)
                .max(Comparator.naturalOrder())
                .orElse(null);

        // Salva o Statement
        var statement = new Statement();
        statement.setUserId(userId);
        statement.setBankName(parser.getBankName());
        statement.setPeriodStart(periodStart);
        statement.setPeriodEnd(periodEnd);
        statement.setFileName(file.getOriginalFilename());
        statement.setStatus(Statement.Status.PENDING);

        Statement saved = statementRepository.save(statement);
        UUID statementId = saved.getId();

        // Salva as Transactions
        List<TransactionEntity> entities = transactions.stream()
                .map(dto -> TransactionMapper.fromDTO(dto, statementId))
                .toList();
        transactionJpaRepository.saveAll(entities);

        log.info("Upload concluído: statementId={}, banco={}, transações={}",
                statementId, parser.getBankName(), transactions.size());

        return StatementUploadResponse.of(statementId, parser.getBankName(),
                saved.getStatus(), transactions.size());
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("O arquivo não pode estar vazio.");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".csv")) {
            throw new InvalidFileException("Apenas arquivos .csv são suportados. Recebido: " + filename);
        }
        // Validação de linhas feita após o parse (contagem real de transações)
    }
}
