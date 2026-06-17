package com.budgetlens.application.exception;

import java.util.UUID;

public class StatementNotFoundException extends BudgetLensException {

    public StatementNotFoundException(UUID id) {
        super("Extrato não encontrado: " + id);
    }
}
