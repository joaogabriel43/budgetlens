package com.budgetlens.infrastructure.parser;

import com.budgetlens.application.dto.TransactionDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Contrato do padrão Strategy para parsing de extratos bancários.
 *
 * Cada banco tem sua implementação concreta registrada como @Component.
 * O ParserFactory itera pelos parsers e delega ao primeiro cujo supports() retorne true.
 */
public interface StatementParser {

    /**
     * Retorna true se este parser consegue processar o arquivo.
     * A detecção deve ser feita por conteúdo (cabeçalho), não por nome de arquivo.
     */
    boolean supports(MultipartFile file);

    /**
     * Parseia o arquivo e retorna a lista de transações encontradas.
     * Linhas inválidas devem ser ignoradas (log de warning), não causar exceção.
     */
    List<TransactionDTO> parse(MultipartFile file);

    /**
     * Nome do banco que este parser processa — usado para preencher Statement.bankName.
     */
    String getBankName();
}
