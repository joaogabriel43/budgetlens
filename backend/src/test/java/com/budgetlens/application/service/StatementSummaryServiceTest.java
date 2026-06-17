package com.budgetlens.application.service;

import com.budgetlens.application.dto.CategoryBreakdownDTO;
import com.budgetlens.application.dto.StatementSummaryResponse;
import com.budgetlens.application.dto.TopTransactionDTO;
import com.budgetlens.application.exception.StatementNotFoundException;
import com.budgetlens.domain.model.Transaction;
import com.budgetlens.infrastructure.persistence.entity.CategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.StatementEntity;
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
import static org.mockito.Mockito.when;

import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@DisplayName("StatementSummaryService")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StatementSummaryServiceTest {

    @Mock private StatementJpaRepository statementJpaRepository;
    @Mock private TransactionJpaRepository transactionJpaRepository;
    @Mock private TransactionCategoryJpaRepository transactionCategoryJpaRepository;
    @Mock private CategoryJpaRepository categoryJpaRepository;

    private StatementSummaryService service;

    private final UUID statementId  = UUID.randomUUID();
    private final UUID userId       = UUID.randomUUID();
    private final UUID foodCatId    = UUID.randomUUID();
    private final UUID transCatId   = UUID.randomUUID();

    // Fixed transaction IDs so we can correlate them in stubs
    private final UUID foodTxId     = UUID.randomUUID();
    private final UUID transTxId    = UUID.randomUUID();
    private final UUID creditTxId   = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new StatementSummaryService(
                statementJpaRepository,
                transactionJpaRepository,
                transactionCategoryJpaRepository,
                categoryJpaRepository
        );
        stubOwnership();
    }

    @Test
    @DisplayName("getSummary — calcula totalIncome, totalExpenses e balance corretamente")
    void getSummary_calculatesFinancialTotals() {
        stubThreeTransactions();

        StatementSummaryResponse result = service.getSummary(statementId, userId);

        assertThat(result.totalIncome()).isEqualByComparingTo("3000.00");
        assertThat(result.totalExpenses()).isEqualByComparingTo("230.00");
        assertThat(result.balance()).isEqualByComparingTo("2770.00");
    }

    @Test
    @DisplayName("getSummary — breakdown ordenado por total decrescente")
    void getSummary_breakdownSortedByTotalDescending() {
        stubThreeTransactions();

        List<CategoryBreakdownDTO> breakdown = service.getSummary(statementId, userId).categoryBreakdown();

        assertThat(breakdown.get(0).categoryName()).isEqualTo("Alimentação"); // 150 > 80
        assertThat(breakdown.get(1).categoryName()).isEqualTo("Transporte");
    }

    @Test
    @DisplayName("getSummary — percentuais somam aproximadamente 100%")
    void getSummary_percentagesSumToHundred() {
        stubOwnership();
        stubThreeTransactions();

        double totalPct = service.getSummary(statementId, userId).categoryBreakdown().stream()
                .mapToDouble(CategoryBreakdownDTO::percentage)
                .sum();

        assertThat(totalPct).isCloseTo(100.0, org.assertj.core.data.Offset.offset(0.1));
    }

    @Test
    @DisplayName("getSummary — top5 contém somente débitos, ordenados por valor desc")
    void getSummary_top5ContainsOnlyDebitsOrderedByAmountDesc() {
        UUID aluguelId = UUID.randomUUID();
        UUID netflixId = UUID.randomUUID();

        TransactionEntity aluguel = debit(aluguelId, "Aluguel", "1500.00");
        TransactionEntity ifood   = debit(foodTxId, "IFOOD", "150.00");
        TransactionEntity netflix = debit(netflixId, "Netflix", "39.90");
        TransactionEntity salario = credit(creditTxId, "Salário", "5000.00");

        when(transactionJpaRepository.findAllByStatementId(statementId))
                .thenReturn(List.of(aluguel, ifood, netflix, salario));

        when(transactionCategoryJpaRepository.findAllByStatementId(statementId))
                .thenReturn(List.of(
                        tc(aluguelId, foodCatId),
                        tc(foodTxId, foodCatId),
                        tc(netflixId, transCatId)
                ));

        when(categoryJpaRepository.findAllById(any()))
                .thenReturn(List.of(cat(foodCatId, "Alimentação"), cat(transCatId, "Lazer")));

        List<TopTransactionDTO> top5 = service.getSummary(statementId, userId).topTransactions();

        assertThat(top5).hasSize(3);
        assertThat(top5.get(0).description()).isEqualTo("Aluguel");
        assertThat(top5.get(0).amount()).isEqualByComparingTo("1500.00");
    }

    @Test
    @DisplayName("getSummary — extrato de outro usuário lança NotFound")
    void getSummary_wrongOwner_throwsNotFoundException() {
        when(statementJpaRepository.findByIdAndUserId(any(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getSummary(statementId, userId))
                .isInstanceOf(StatementNotFoundException.class);
    }

    @Test
    @DisplayName("getSummary — transação sem categoria mapeada usa 'Outros' como fallback")
    void getSummary_transactionWithoutCategory_usesOthersFallback() {
        TransactionEntity uncategorized = debit(foodTxId, "Transação misteriosa", "77.00");
        when(transactionJpaRepository.findAllByStatementId(statementId))
                .thenReturn(List.of(uncategorized));
        when(transactionCategoryJpaRepository.findAllByStatementId(statementId))
                .thenReturn(List.of());
        when(categoryJpaRepository.findAllById(any())).thenReturn(List.of());

        StatementSummaryResponse result = service.getSummary(statementId, userId);

        assertThat(result.categoryBreakdown()).hasSize(1);
        assertThat(result.categoryBreakdown().get(0).categoryName()).isEqualTo("Outros");
    }

    // ─── Stub helpers ─────────────────────────────────────────────────────────

    private void stubOwnership() {
        var stmt = new StatementEntity();
        stmt.setId(statementId);
        when(statementJpaRepository.findByIdAndUserId(statementId, userId))
                .thenReturn(Optional.of(stmt));
    }

    /**
     * Three transactions: 150 DEBIT (Alimentação), 80 DEBIT (Transporte), 3000 CREDIT.
     */
    private void stubThreeTransactions() {
        TransactionEntity foodTx   = debit(foodTxId,   "IFOOD",   "150.00");
        TransactionEntity transTx  = debit(transTxId,  "Uber",    "80.00");
        TransactionEntity creditTx = credit(creditTxId, "Salário", "3000.00");

        when(transactionJpaRepository.findAllByStatementId(statementId))
                .thenReturn(List.of(foodTx, transTx, creditTx));

        when(transactionCategoryJpaRepository.findAllByStatementId(statementId))
                .thenReturn(List.of(tc(foodTxId, foodCatId), tc(transTxId, transCatId)));

        when(categoryJpaRepository.findAllById(any()))
                .thenReturn(List.of(cat(foodCatId, "Alimentação"), cat(transCatId, "Transporte")));
    }

    private TransactionEntity debit(UUID id, String description, String amount) {
        var t = new TransactionEntity();
        t.setId(id);
        t.setStatementId(statementId);
        t.setDescription(description);
        t.setDate(LocalDate.of(2026, 3, 15));
        t.setAmount(new BigDecimal(amount));
        t.setTransactionType(Transaction.Type.DEBIT);
        return t;
    }

    private TransactionEntity credit(UUID id, String description, String amount) {
        var t = new TransactionEntity();
        t.setId(id);
        t.setStatementId(statementId);
        t.setDescription(description);
        t.setDate(LocalDate.of(2026, 3, 1));
        t.setAmount(new BigDecimal(amount));
        t.setTransactionType(Transaction.Type.CREDIT);
        return t;
    }

    private TransactionCategoryEntity tc(UUID transactionId, UUID categoryId) {
        var tc = new TransactionCategoryEntity();
        tc.setTransactionId(transactionId);
        tc.setCategoryId(categoryId);
        return tc;
    }

    private CategoryEntity cat(UUID id, String name) {
        var cat = new CategoryEntity();
        cat.setId(id);
        cat.setName(name);
        cat.setColor("#B0BEC5");
        return cat;
    }
}
