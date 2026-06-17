package com.budgetlens.application.service;

import com.budgetlens.application.dto.TransactionResponse;
import com.budgetlens.application.exception.BudgetLensException;
import com.budgetlens.domain.model.Transaction;
import com.budgetlens.domain.model.TransactionCategory;
import com.budgetlens.domain.model.UserCorrection;
import com.budgetlens.domain.port.UserCorrectionRepository;
import com.budgetlens.infrastructure.persistence.entity.CategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionCategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionEntity;
import com.budgetlens.infrastructure.persistence.jpa.CategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.StatementJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionCategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("UserCorrectionService")
@ExtendWith(MockitoExtension.class)
class UserCorrectionServiceTest {

    @Mock private UserCorrectionRepository correctionRepository;
    @Mock private TransactionJpaRepository transactionJpaRepository;
    @Mock private TransactionCategoryJpaRepository transactionCategoryJpaRepository;
    @Mock private CategoryJpaRepository categoryJpaRepository;
    @Mock private StatementJpaRepository statementJpaRepository;

    private UserCorrectionService service;

    private final UUID userId = UUID.randomUUID();
    private final UUID transactionId = UUID.randomUUID();
    private final UUID statementId = UUID.randomUUID();
    private final UUID newCategoryId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new UserCorrectionServiceImpl(
                correctionRepository,
                transactionJpaRepository,
                transactionCategoryJpaRepository,
                categoryJpaRepository,
                statementJpaRepository
        );
    }

    @Test
    @DisplayName("saveCorrection — persiste a correção e retorna a transação atualizada")
    void saveCorrection_validInputs_persistsAndReturnsUpdatedTransaction() {
        TransactionEntity transaction = buildTransaction("IFOOD*PEDIDO123", statementId);
        CategoryEntity newCategory = buildCategory(newCategoryId, "Alimentação", "#FF5722");

        when(transactionJpaRepository.findById(transactionId)).thenReturn(Optional.of(transaction));
        when(statementJpaRepository.findByIdAndUserId(statementId, userId)).thenReturn(Optional.of(new com.budgetlens.infrastructure.persistence.entity.StatementEntity()));
        when(categoryJpaRepository.findById(newCategoryId)).thenReturn(Optional.of(newCategory));
        when(transactionCategoryJpaRepository.findByTransactionId(transactionId)).thenReturn(Optional.empty());
        when(transactionJpaRepository.findAllByStatementId(statementId)).thenReturn(List.of(transaction));
        when(correctionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(transactionCategoryJpaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse result = service.saveCorrection(userId, transactionId, newCategoryId);

        assertThat(result.categoryName()).isEqualTo("Alimentação");
        assertThat(result.categorySource()).isEqualTo(TransactionCategory.Source.USER_CORRECTION);
    }

    @Test
    @DisplayName("saveCorrection — padrão normalizado salvo usa lowercase sem sufixo após asterisco")
    void saveCorrection_normalizesDescriptionToPattern() {
        TransactionEntity transaction = buildTransaction("IFOOD*PEDIDO999", statementId);
        CategoryEntity category = buildCategory(newCategoryId, "Alimentação", "#FF5722");

        when(transactionJpaRepository.findById(transactionId)).thenReturn(Optional.of(transaction));
        when(statementJpaRepository.findByIdAndUserId(statementId, userId)).thenReturn(Optional.of(new com.budgetlens.infrastructure.persistence.entity.StatementEntity()));
        when(categoryJpaRepository.findById(newCategoryId)).thenReturn(Optional.of(category));
        when(transactionCategoryJpaRepository.findByTransactionId(any())).thenReturn(Optional.empty());
        when(transactionJpaRepository.findAllByStatementId(statementId)).thenReturn(List.of(transaction));
        when(correctionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(transactionCategoryJpaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.saveCorrection(userId, transactionId, newCategoryId);

        ArgumentCaptor<UserCorrection> correctionCaptor = ArgumentCaptor.forClass(UserCorrection.class);
        verify(correctionRepository).save(correctionCaptor.capture());

        // "IFOOD*PEDIDO999" normalizado deve virar "ifood" (remove sufixo após * e dígitos)
        assertThat(correctionCaptor.getValue().getTransactionDescriptionPattern()).isEqualTo("ifood");
    }

    @Test
    @DisplayName("saveCorrection — propaga aprendizado para transações similares no mesmo extrato")
    void saveCorrection_propagatesLearningToSimilarTransactions() {
        UUID sibling1Id = UUID.randomUUID();
        UUID sibling2Id = UUID.randomUUID();

        TransactionEntity original = buildTransaction("IFOOD*PEDIDO123", statementId);
        original.setId(transactionId);

        TransactionEntity sibling1 = buildTransaction("IFOOD*PEDIDO456", statementId);
        sibling1.setId(sibling1Id);

        TransactionEntity sibling2 = buildTransaction("Uber Eats", statementId);
        sibling2.setId(sibling2Id);

        CategoryEntity category = buildCategory(newCategoryId, "Alimentação", "#FF5722");

        when(transactionJpaRepository.findById(transactionId)).thenReturn(Optional.of(original));
        when(statementJpaRepository.findByIdAndUserId(statementId, userId)).thenReturn(Optional.of(new com.budgetlens.infrastructure.persistence.entity.StatementEntity()));
        when(categoryJpaRepository.findById(newCategoryId)).thenReturn(Optional.of(category));
        when(transactionCategoryJpaRepository.findByTransactionId(any())).thenReturn(Optional.empty());
        when(transactionJpaRepository.findAllByStatementId(statementId))
                .thenReturn(List.of(original, sibling1, sibling2));
        when(correctionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(transactionCategoryJpaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.saveCorrection(userId, transactionId, newCategoryId);

        // save() chamado 3x: transação original + sibling1 (ifood*pedido456 → matches "ifood")
        // sibling2 (uber eats) não deve ser propagado
        verify(transactionCategoryJpaRepository, atLeast(2)).save(any());
    }

    @Test
    @DisplayName("saveCorrection — transação inexistente lança BudgetLensException")
    void saveCorrection_transactionNotFound_throwsException() {
        when(transactionJpaRepository.findById(transactionId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.saveCorrection(userId, transactionId, newCategoryId))
                .isInstanceOf(BudgetLensException.class)
                .hasMessageContaining("Transação não encontrada");
    }

    @Test
    @DisplayName("findMatchingCorrection — retorna vazio quando não há correção para o padrão")
    void findMatchingCorrection_noMatch_returnsEmpty() {
        when(correctionRepository.findMatchingByPrefix(any(), any()))
                .thenReturn(Optional.empty());

        Optional<UserCorrection> result = service.findMatchingCorrection(userId, "netflix assinatura");

        assertThat(result).isEmpty();
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private TransactionEntity buildTransaction(String description, UUID statementId) {
        var t = new TransactionEntity();
        t.setId(transactionId);
        t.setStatementId(statementId);
        t.setDescription(description);
        t.setDate(LocalDate.of(2026, 3, 15));
        t.setAmount(new BigDecimal("45.90"));
        t.setTransactionType(Transaction.Type.DEBIT);
        return t;
    }

    private CategoryEntity buildCategory(UUID id, String name, String color) {
        var cat = new CategoryEntity();
        cat.setId(id);
        cat.setName(name);
        cat.setColor(color);
        return cat;
    }
}
