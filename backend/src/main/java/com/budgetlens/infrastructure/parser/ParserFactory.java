package com.budgetlens.infrastructure.parser;

import com.budgetlens.application.exception.ParserNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Factory que seleciona o StatementParser adequado para um arquivo.
 *
 * Itera pelos parsers registrados como @Component em ordem de prioridade
 * (determinada por @Order) e retorna o primeiro cujo supports() seja true.
 *
 * Ordem atual:
 * 1. NubankCsvParser (mais específico, sem @Order → prioridade default)
 * 2. GenericBankCsvParser (@Order(Integer.MAX_VALUE) → menor prioridade, fallback)
 */
@Component
public class ParserFactory {

    private static final Logger log = LoggerFactory.getLogger(ParserFactory.class);

    private final List<StatementParser> parsers;

    public ParserFactory(List<StatementParser> parsers) {
        this.parsers = parsers;
        log.info("ParserFactory inicializado com {} parsers: {}",
                parsers.size(),
                parsers.stream().map(p -> p.getClass().getSimpleName()).toList());
    }

    /**
     * Retorna o parser compatível com o arquivo.
     *
     * @throws ParserNotFoundException se nenhum parser suportar o arquivo
     */
    public StatementParser getParser(MultipartFile file) {
        return parsers.stream()
                .filter(parser -> {
                    boolean supported = parser.supports(file);
                    log.debug("{} → supports={}", parser.getClass().getSimpleName(), supported);
                    return supported;
                })
                .findFirst()
                .orElseThrow(() -> new ParserNotFoundException(file.getOriginalFilename()));
    }
}
