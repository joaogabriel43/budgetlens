package com.budgetlens.infrastructure.persistence.mapper;

import com.budgetlens.application.dto.TransactionDTO;
import com.budgetlens.domain.model.Transaction;
import com.budgetlens.infrastructure.persistence.entity.TransactionEntity;

import java.util.UUID;

public final class TransactionMapper {

    private TransactionMapper() {}

    public static Transaction toDomain(TransactionEntity e) {
        return new Transaction(
                e.getId(),
                e.getStatementId(),
                e.getDate(),
                e.getDescription(),
                e.getAmount(),
                e.getTransactionType(),
                e.getRawText()
        );
    }

    public static TransactionEntity toEntity(Transaction t) {
        var entity = new TransactionEntity();
        entity.setId(t.getId());
        entity.setStatementId(t.getStatementId());
        entity.setDate(t.getDate());
        entity.setDescription(t.getDescription());
        entity.setAmount(t.getAmount());
        entity.setTransactionType(t.getTransactionType());
        entity.setRawText(t.getRawText());
        return entity;
    }

    public static TransactionEntity fromDTO(TransactionDTO dto, UUID statementId) {
        var entity = new TransactionEntity();
        entity.setStatementId(statementId);
        entity.setDate(dto.date());
        entity.setDescription(dto.description());
        entity.setAmount(dto.amount());
        entity.setTransactionType(dto.transactionType());
        entity.setRawText(dto.rawText());
        return entity;
    }
}
