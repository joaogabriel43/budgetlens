package com.budgetlens.presentation.controller;

import com.budgetlens.application.dto.InsightResponse;
import com.budgetlens.application.dto.PageResponse;
import com.budgetlens.application.dto.ProcessJobResponse;
import com.budgetlens.application.dto.StatementListResponse;
import com.budgetlens.application.dto.StatementStatusResponse;
import com.budgetlens.application.dto.StatementSummaryResponse;
import com.budgetlens.application.dto.StatementUploadResponse;
import com.budgetlens.application.dto.TransactionResponse;
import com.budgetlens.application.service.CategorizationService;
import com.budgetlens.application.service.StatementParserService;
import com.budgetlens.application.service.StatementQueryService;
import com.budgetlens.application.service.StatementSummaryService;
import com.budgetlens.infrastructure.security.SecurityContextUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * Controller REST para operações de extrato bancário.
 *
 * POST /api/statements/upload              — faz upload e parsing do extrato
 * POST /api/statements/{id}/process        — dispara o job de categorização via Batch
 * GET  /api/statements/{id}/status         — consulta o status do processamento
 * GET  /api/statements                     — lista extratos do usuário (ordenado por data desc)
 * GET  /api/statements/{id}/summary        — resumo financeiro do extrato (dashboard)
 * GET  /api/statements/{id}/insights       — lista insights gerados pela LLM
 * GET  /api/statements/{id}/transactions   — transações paginadas, filtro opcional por categoria
 */
@RestController
@RequestMapping("/api/statements")
public class StatementController {

    private final StatementParserService statementParserService;
    private final CategorizationService categorizationService;
    private final StatementQueryService statementQueryService;
    private final StatementSummaryService statementSummaryService;

    public StatementController(StatementParserService statementParserService,
                               CategorizationService categorizationService,
                               StatementQueryService statementQueryService,
                               StatementSummaryService statementSummaryService) {
        this.statementParserService = statementParserService;
        this.categorizationService = categorizationService;
        this.statementQueryService = statementQueryService;
        this.statementSummaryService = statementSummaryService;
    }

    /**
     * Recebe o arquivo CSV do extrato, detecta o banco, parseia e persiste as transações.
     * Retorna 202 Accepted — o arquivo foi aceito mas ainda não categorizado.
     */
    @PostMapping("/upload")
    public ResponseEntity<StatementUploadResponse> upload(@RequestParam("file") MultipartFile file) {
        UUID userId = SecurityContextUtils.getCurrentUserId();
        StatementUploadResponse response = statementParserService.upload(file, userId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    /**
     * Dispara o Spring Batch Job de categorização para um extrato específico.
     * Retorna 202 Accepted com o ID da execução do job.
     */
    @PostMapping("/{id}/process")
    public ResponseEntity<ProcessJobResponse> process(@PathVariable UUID id) {
        UUID userId = SecurityContextUtils.getCurrentUserId();
        ProcessJobResponse response = categorizationService.processStatement(id, userId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    /**
     * Retorna o status atual do extrato e progresso da categorização.
     */
    @GetMapping("/{id}/status")
    public ResponseEntity<StatementStatusResponse> status(@PathVariable UUID id) {
        UUID userId = SecurityContextUtils.getCurrentUserId();
        StatementStatusResponse response = categorizationService.getStatus(id, userId);
        return ResponseEntity.ok(response);
    }

    /**
     * Lista todos os extratos do usuário autenticado, ordenados por data de upload decrescente.
     */
    @GetMapping
    public ResponseEntity<List<StatementListResponse>> listStatements() {
        UUID userId = SecurityContextUtils.getCurrentUserId();
        return ResponseEntity.ok(statementQueryService.listStatements(userId));
    }

    /**
     * Retorna o resumo financeiro do extrato para o dashboard:
     * totalReceitas, totalGastos, saldo, breakdown por categoria, top 5 transações.
     */
    @GetMapping("/{id}/summary")
    public ResponseEntity<StatementSummaryResponse> summary(@PathVariable UUID id) {
        UUID userId = SecurityContextUtils.getCurrentUserId();
        return ResponseEntity.ok(statementSummaryService.getSummary(id, userId));
    }

    /**
     * Retorna os insights financeiros gerados pela LLM para o extrato.
     * Disponível apenas quando o status for INSIGHTS_READY.
     */
    @GetMapping("/{id}/insights")
    public ResponseEntity<List<InsightResponse>> insights(@PathVariable UUID id) {
        UUID userId = SecurityContextUtils.getCurrentUserId();
        return ResponseEntity.ok(statementQueryService.getInsights(id, userId));
    }

    /**
     * Retorna as transações do extrato de forma paginada.
     * Parâmetros opcionais: categoryId (filtro por categoria), page (padrão 0), size (padrão 20).
     */
    @GetMapping("/{id}/transactions")
    public ResponseEntity<PageResponse<TransactionResponse>> transactions(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        UUID userId = SecurityContextUtils.getCurrentUserId();
        return ResponseEntity.ok(statementQueryService.getTransactions(id, userId, categoryId, page, size));
    }
}
